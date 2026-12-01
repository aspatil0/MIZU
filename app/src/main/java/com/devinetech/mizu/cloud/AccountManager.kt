package com.devinetech.mizu.cloud

import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.PendingSignUp
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.afterLogOut
import com.devinetech.mizu.data.asGuest
import com.devinetech.mizu.data.canHaveAccount
import com.devinetech.mizu.data.needsSync
import com.devinetech.mizu.data.withAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Everything to do with the account. Signing up saves things in an order that never leaves an
 * account without a profile:
 *
 *  1. Save the details on this phone as a [PendingSignUp]. The password is never saved.
 *  2. Create the account, and note its uid.
 *  3. Save the profile in the cloud, and wait for the server to confirm it. If a guest is
 *     signing up, upload all their progress too.
 *  4. Only then open the app in account mode.
 *
 * If the app closes partway through, [resumeSignUp] carries on the next time it opens. Every
 * function returns null if it worked, or what went wrong.
 */
class AccountManager(
    private val repo: MizuRepository,
    private val cloud: Cloud,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val sync = SyncEngine(repo, cloud, now)

    /** Only one thing at a time, so a double tap can't create two accounts. */
    private val lock = Mutex()

    private suspend fun pending(): PendingSignUp? = repo.data.first().pendingSignUp

    private suspend fun clearPending() {
        repo.update { it.copy(pendingSignUp = null) }
    }

    private suspend fun attempt(block: suspend () -> Unit): CloudError? = try {
        block()
        null
    } catch (e: CloudException) {
        e.error
    }

    suspend fun signUp(email: String, password: String, profile: Profile): CloudError? = lock.withLock {
        // Checked before anything else, so nothing about a minor ever reaches the cloud.
        if (!profile.canHaveAccount) return@withLock CloudError.UNDER_AGE
        if (!cloud.isConfigured) return@withLock CloudError.NOT_CONFIGURED

        val address = email.trim()
        val before = pending()
        attempt { clearOldLogin(before, address) }?.let { return@withLock it }
        repo.update { it.copy(pendingSignUp = PendingSignUp(address, profile, now())) }

        val error = attempt {
            val user = unfinishedUser(before, address)?.also { cloud.setPassword(password) }
                ?: cloud.signUp(address, password)
            repo.update { it.copy(pendingSignUp = it.pendingSignUp?.copy(uid = user.uid)) }
        }
        if (error != null) {
            // After a lost connection, the account might still have been created. Keep the
            // details, so resumeSignUp can check.
            if (error != CloudError.NO_INTERNET && error != CloudError.UNKNOWN) clearPending()
            return@withLock error
        }
        saveProfile()
    }

    /**
     * A new sign-up starts signed out, so it can never reuse an older login. If the last try
     * used a different email and did create that account, the account is removed.
     */
    private suspend fun clearOldLogin(before: PendingSignUp?, email: String) {
        if (before == null) {
            cloud.signOut()
        } else if (!before.email.equals(email, ignoreCase = true)) {
            val old = cloud.currentUser()?.takeIf { it.email.equals(before.email, ignoreCase = true) }
            if (old != null) cloud.cancelSignUp(old.uid)
        }
    }

    /**
     * An earlier try may have created the account after its connection timed out. If so, this
     * phone is signed in to it. Reuse it with the latest password, so nobody is told that
     * their own new email is already taken.
     */
    private suspend fun unfinishedUser(before: PendingSignUp?, email: String): CloudUser? {
        if (before == null || !before.email.equals(email, ignoreCase = true)) return null
        return cloud.currentUser()?.takeIf { it.email.equals(email, ignoreCase = true) }
    }

    /** Call when the app opens. Does nothing, and never uses the cloud, unless a sign-up is unfinished. */
    suspend fun resumeSignUp(): CloudError? = lock.withLock {
        val pending = pending() ?: return@withLock null
        if (pending.uid == null) {
            var user: CloudUser? = null
            attempt { user = cloud.currentUser() }?.let { return@withLock it }
            val found = user?.takeIf { it.email.equals(pending.email, ignoreCase = true) }
            if (found == null) {
                clearPending() // the account was never created
                return@withLock null
            }
            repo.update { it.copy(pendingSignUp = it.pendingSignUp?.copy(uid = found.uid)) }
        }
        saveProfile()
    }

    /** "Try again", after the profile couldn't be saved. */
    suspend fun retryProfile(): CloudError? = lock.withLock { saveProfile() }

    private suspend fun saveProfile(): CloudError? {
        val pending = pending() ?: return null
        val uid = pending.uid ?: return CloudError.SIGNED_OUT
        attempt {
            val user = cloud.currentUser()?.takeIf { it.uid == uid } ?: throw CloudException(CloudError.SIGNED_OUT)
            cloud.createProfile(user, pending.profile, pending.createdAt)
            uploadAndSwitch(Account(uid, pending.email, pending.createdAt), pending.profile)
        }?.let { return it }
        // Nice to have: it doesn't matter if this fails, and login doesn't need it.
        try {
            cloud.sendVerificationEmail()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        return null
    }

    /**
     * Uploads everything a guest has, then switches to account mode. A drink can be logged
     * during the upload, for example from a reminder. So the switch only happens if what's on
     * the phone is exactly what was uploaded. Otherwise, the changed days are uploaded first.
     */
    private suspend fun uploadAndSwitch(account: Account, profile: Profile) {
        var uploaded = emptyMap<String, DayLog>()
        while (true) {
            val local = repo.data.first()
            if (local.profile != null) {
                val changed = local.days.filter { (date, day) -> uploaded[date] != day }
                cloud.saveProgress(account.uid, changed.mapValues { it.value.toCloud() }, local.toCloudState(now()))
            }
            uploaded = local.days
            var switched = false
            repo.update { d ->
                switched = d.days == local.days
                if (!switched) return@update d
                val next = d.withAccount(account, profile, now())
                next.copy(
                    showBackedUp = d.profile != null,
                    // Switching can change today, for example if it's just gone midnight.
                    dirtyDays = next.days.filter { (date, day) -> d.days[date] != day }.keys,
                    dirtyState = true
                )
            }
            if (switched) return
        }
    }

    /**
     * Gives up on an unfinished sign-up. A guest's data stays on the phone. Its details stay until the account has been deleted,
     * unless the login no longer works. Nothing more can be done from here then, so nobody gets
     * stuck: logging in later asks for the missing profile.
     */
    suspend fun cancelSignUp(): CloudError? = lock.withLock {
        val uid = pending()?.uid
        if (uid != null) {
            val error = attempt { cloud.cancelSignUp(uid) }
            if (error != null && error != CloudError.SIGNED_OUT && error != CloudError.NO_ACCOUNT) return@withLock error
        }
        clearPending()
        null
    }

    // ---------- Logging in ----------

    /**
     * Downloads everything, then opens the app. If anything fails, the login is undone and
     * nothing on the phone changes, so nobody is left half logged in. An account without a
     * profile has to finish it first.
     *
     * @param onRestoring how many days have been downloaded so far.
     */
    suspend fun logIn(
        email: String, password: String, onRestoring: (days: Int) -> Unit = {}
    ): CloudError? = lock.withLock {
        if (!cloud.isConfigured) return@withLock CloudError.NOT_CONFIGURED
        // Their progress would be added to an account, and those are 18+.
        if (repo.data.first().profile?.canHaveAccount == false) return@withLock CloudError.UNDER_AGE

        var signedIn: CloudUser? = null
        var doc: Map<String, Any?>? = null
        val days = mutableMapOf<String, DayLog>()
        attempt {
            val user = cloud.signIn(email.trim(), password)
            try {
                doc = cloud.loadUser(user.uid)
                doc?.let {
                    checkSchema(it)
                    // A profile that's there but can't be read must never be treated as missing.
                    if (profileFromCloud(it) == null) throw CloudException(CloudError.UNKNOWN)
                    loadAllDays(user.uid, days, onRestoring)
                }
            } catch (e: CloudException) {
                cloud.signOut()
                throw e
            }
            signedIn = user
        }?.let { return@withLock it }

        val user = signedIn ?: return@withLock CloudError.UNKNOWN
        val found = doc
        if (found != null) {
            val account = Account(user.uid, user.email, profileFromCloud(found)?.createdAt ?: 0L)
            // All at once, so the app can't open with only some of it. This uses whatever is on
            // the phone right now, in case a drink was logged during the download.
            repo.update { it.restored(account, found, days, now()) }
            return@withLock null
        }
        // A guest's own profile can finish it too. Their age has already been checked.
        val kept = pending()?.takeIf { it.email.equals(user.email, ignoreCase = true) }
            ?: repo.data.first().profile?.let { PendingSignUp(user.email, it, now()) }
        if (kept != null) {
            repo.update { it.copy(pendingSignUp = kept.copy(uid = user.uid)) }
            saveProfile()
        } else {
            repo.update {
                it.copy(pendingSignUp = null, unfinishedAccount = Account(user.uid, user.email, now()))
            }
            null
        }
    }

    /** Downloads every day, a page at a time, from oldest to newest. */
    private suspend fun loadAllDays(
        uid: String, into: MutableMap<String, DayLog>, onRestoring: (days: Int) -> Unit
    ) {
        onRestoring(0)
        var last: String? = null
        while (true) {
            val page = cloud.loadDays(uid, after = last)
            if (page.isEmpty()) return
            page.forEach { (date, doc) ->
                // One that can't be read stays safe in the cloud: mergeDay never replaces it.
                dayFromCloud(date, doc)?.let { into[date] = it }
            }
            last = page.last().first
            onRestoring(into.size)
        }
    }

    /** Fills in the profile of an account that doesn't have one. */
    suspend fun completeProfile(profile: Profile): CloudError? = lock.withLock {
        if (!profile.canHaveAccount) return@withLock CloudError.UNDER_AGE
        val account = repo.data.first().unfinishedAccount ?: return@withLock CloudError.SIGNED_OUT
        repo.update {
            it.copy(
                pendingSignUp = PendingSignUp(account.email, profile, account.createdAt, account.uid),
                unfinishedAccount = null
            )
        }
        saveProfile()
    }

    /** Leaves an account that has no profile. It can be finished by logging in again. */
    suspend fun leaveUnfinished(): CloudError? = lock.withLock {
        attempt { cloud.signOut() }?.let { return@withLock it }
        repo.update { it.copy(unfinishedAccount = null) }
        null
    }

    /** For someone under 18: deletes the account that has no profile, then starts guest mode. */
    suspend fun deleteUnfinished(): CloudError? = lock.withLock {
        val account = repo.data.first().unfinishedAccount ?: return@withLock null
        attempt { cloud.cancelSignUp(account.uid) }?.let { return@withLock it }
        repo.update { it.copy(unfinishedAccount = null).asGuest() }
        null
    }

    // ---------- Managing the account ----------

    suspend fun resetPassword(email: String): CloudError? = lock.withLock {
        if (!cloud.isConfigured) return@withLock CloudError.NOT_CONFIGURED
        attempt { cloud.sendPasswordReset(email.trim()) }
    }

    /** The email is already known here, so it can only be the password that's wrong. */
    private fun CloudError?.forKnownEmail(): CloudError? =
        if (this == CloudError.WRONG_LOGIN) CloudError.WRONG_PASSWORD else this

    /** If the login has stopped working, the password is enough to log in again first. */
    private suspend fun confirm(password: String): CloudError? {
        val error = attempt { cloud.confirmPassword(password) }
        return if (error == CloudError.SIGNED_OUT) signInAgain(password) else error.forKnownEmail()
    }

    /** Never continues with a different account, even if it now has the same email. */
    private suspend fun signInAgain(password: String): CloudError? {
        val account = repo.data.first().account ?: return CloudError.SIGNED_OUT
        return attempt {
            if (cloud.signIn(account.email, password).uid != account.uid) {
                cloud.signOut()
                throw CloudException(CloudError.SIGNED_OUT)
            }
        }.forKnownEmail()
    }

    /** "Log in again". Nothing on the phone changes, and uploads can continue. */
    suspend fun reconnect(password: String): CloudError? = lock.withLock { signInAgain(password) }

    suspend fun changePassword(current: String, new: String): CloudError? = lock.withLock {
        confirm(current) ?: attempt { cloud.setPassword(new) }
    }

    /**
     * Clears this phone. The cloud copy stays. Anything that's waiting is uploaded first. If it
     * can't be, this stops with [CloudError.UNSAVED], unless the user chose to lose it with [force].
     */
    suspend fun logOut(force: Boolean = false): CloudError? = lock.withLock {
        if (!force) sync.sync()
        SyncEngine.exclusive {
            when {
                // Checked again here, because something could have changed since the upload.
                !force && repo.data.first().needsSync -> CloudError.UNSAVED
                else -> attempt { cloud.signOut() } ?: run {
                    repo.update { it.afterLogOut() }
                    null
                }
            }
        }
    }

    /**
     * Deletes everything in the cloud, then on this phone. If it fails partway,
     * [com.devinetech.mizu.data.AppData.deletingAccount] stays on, so nothing is uploaded again
     * and the user can finish it later.
     */
    suspend fun deleteAccount(password: String): CloudError? = lock.withLock {
        val uid = repo.data.first().account?.uid ?: return@withLock CloudError.SIGNED_OUT
        confirm(password)?.let { return@withLock it }
        repo.update { it.copy(deletingAccount = true) }
        // Waits for any upload to finish. No new one can start, so nothing is brought back.
        SyncEngine.exclusive {
            attempt { cloud.deleteEverything(uid) } ?: run {
                repo.update { it.afterLogOut() }
                null
            }
        }
    }
}
