package com.devinetech.mizu.cloud

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Board
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.boardEntry
import com.devinetech.mizu.data.canSync
import com.devinetech.mizu.data.isBoardFresh
import com.devinetech.mizu.data.needsSync
import com.devinetech.mizu.data.stateParts
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.weekId
import com.devinetech.mizu.data.withBoardRank
import com.devinetech.mizu.data.withSyncedDays
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface SyncState {
    data object Idle : SyncState
    data object Running : SyncState
    data class Failed(val error: CloudError) : SyncState
}

/** What the user sees. */
enum class SyncStatus(val label: String) {
    SAVED("All progress saved ✓"),
    SAVING("Saving…"),
    OFFLINE("Offline – will sync"),
    SIGNED_OUT("Not saving. Please log in again."),
    UPDATE("Not saving. Please update Mizu."),
    FAILED("Not saved yet. Mizu will try again.")
}

/** Null if there's no account to save to. "Saved" always means nothing is waiting. */
fun syncStatus(data: AppData, state: SyncState): SyncStatus? = when {
    !data.canSync -> null
    !data.needsSync -> SyncStatus.SAVED
    state is SyncState.Failed -> when (state.error) {
        CloudError.NO_INTERNET -> SyncStatus.OFFLINE
        CloudError.SIGNED_OUT, CloudError.NO_ACCOUNT, CloudError.DISABLED -> SyncStatus.SIGNED_OUT
        CloudError.UPDATE_NEEDED -> SyncStatus.UPDATE
        else -> SyncStatus.FAILED
    }
    else -> SyncStatus.SAVING
}

/**
 * Uploads whatever has changed. Each upload reads the cloud copy, joins it with the phone's and
 * saves the result in one transaction, so it never overwrites another phone's entries. Nothing
 * stops being marked as changed until the server has confirmed it.
 *
 * Firestore's own offline queue isn't used for this. It replaces whole documents later on, and
 * only runs while the app does. SyncWorker uploads waiting changes even if the app is closed.
 */
class SyncEngine(
    private val repo: MizuRepository,
    private val cloud: Cloud,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val _state = MutableStateFlow<SyncState>(SyncState.Idle)
    val state: StateFlow<SyncState> = _state

    /** Uploads everything that's waiting. Returns null if it worked, or if there was nothing to do. */
    suspend fun sync(): CloudError? = exclusive {
        if (!repo.data.first().needsSync) {
            _state.value = SyncState.Idle
            return@exclusive null
        }
        _state.value = SyncState.Running
        var result: SyncState = SyncState.Idle // also if it's cancelled
        try {
            upload()
            null
        } catch (e: CloudException) {
            result = SyncState.Failed(e.error)
            e.error
        } finally {
            _state.value = result
        }
    }

    /** Updates this user's leaderboard entry, if it's different from the one in the cloud. */
    private suspend fun publish(uid: String) {
        val before = repo.data.first()
        if (!before.canSync || before.account?.uid != uid) return
        val wanted = before.boardEntry()
        if (wanted == before.publishedEntry && !before.removeEntry) return
        val published = cloud.publishEntry(uid, wanted)
        repo.updateSynced { current ->
            if (current.account?.uid != uid) current
            else current.copy(
                publishedEntry = published,
                // Still needed if they hid while this was being published.
                removeEntry = current.removeEntry && current.hideFromBoard && wanted != null,
                // They were hidden on another phone.
                hideFromBoard = current.hideFromBoard || (wanted != null && published == null)
            )
        }
    }

    /**
     * Downloads the leaderboard if the last one is more than an hour old, after bringing this
     * user's own entry up to date. Guests never download it.
     */
    suspend fun refreshBoard(): CloudError? {
        if (!repo.data.first().canSync || repo.data.first().isBoardFresh(now())) return null
        sync()?.let { return it }
        return exclusive {
            val start = repo.data.first()
            val uid = start.account?.uid
            if (!start.canSync || uid == null || start.isBoardFresh(now())) return@exclusive null
            try {
                checkLogin(uid)
                publish(uid)
                val week = weekId(start.today())
                val entries = cloud.loadBoard(week)
                repo.updateSynced { current ->
                    if (current.account?.uid != uid) current
                    else current.copy(board = Board(week, now(), entries)).withBoardRank()
                }
                null
            } catch (e: CloudException) {
                e.error
            }
        }
    }

    private suspend fun checkLogin(uid: String) {
        if (!cloud.isOnline) throw CloudException(CloudError.NO_INTERNET)
        if (cloud.currentUser()?.uid != uid) throw CloudException(CloudError.SIGNED_OUT)
    }

    private suspend fun upload() {
        val uid = repo.data.first().account?.uid ?: return
        checkLogin(uid)

        // Something can change during an upload. The limit stops constant changes from keeping
        // this running. Anything left is still marked, so it goes next time.
        repeat(MAX_ROUNDS) {
            val waiting = repo.data.first()
            if (!waiting.needsSync || waiting.account?.uid != uid) return
            waiting.dirtyDays.sorted().chunked(DAYS_AT_ONCE).forEach { dates ->
                val local = repo.data.first().days
                val sent = dates.mapNotNull { date -> local[date]?.let { date to it } }.toMap()
                val merged = if (sent.isEmpty()) emptyMap() else cloud.syncDays(uid, sent)
                repo.updateSynced { it.withSyncedDays(uid, dates, sent, merged, now()) }
            }
            val sent = repo.data.first()
            if (sent.dirtyState && sent.account?.uid == uid) {
                val saved = cloud.syncState(uid, sent, now())
                var unchanged = false
                val merged = repo.updateSynced { current ->
                    if (current.account?.uid != uid) return@updateSynced current
                    unchanged = current.stateParts() == sent.stateParts()
                    current.mergedWithCloud(saved, preferCloud = false)
                }
                // After the settings, because it checks them. They're still marked as changed
                // until this works too, so hiding someone is never forgotten.
                publish(uid)
                repo.updateSynced { current ->
                    if (current.account?.uid != uid) current
                    else current.copy(
                        dirtyState = !unchanged || current.stateParts() != merged.stateParts(),
                        lastSyncAt = now()
                    )
                }
            }
        }
    }

    companion object {
        private const val MAX_ROUNDS = 3
        private const val DAYS_AT_ONCE = 20

        private val lock = Mutex()

        /**
         * Runs [block] while nothing is uploading anywhere in the app. Deleting an account and
         * logging out use it too, so an upload can't bring back deleted data. It can't be
         * nested: never call [sync] inside it.
         */
        suspend fun <T> exclusive(block: suspend () -> T): T = lock.withLock { block() }
    }
}
