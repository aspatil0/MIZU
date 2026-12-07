package com.devinetech.mizu.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.IslandNoticeKind
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.isFocus
import com.devinetech.mizu.data.ReminderVoice
import com.devinetech.mizu.data.islandNotice
import com.devinetech.mizu.data.IslandNotice
import com.devinetech.mizu.data.withIslandNoticeSent
import com.devinetech.mizu.icons.AppIconSwitcher
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/*
 * The island's notifications: the crew is scared (about 10:00 the day after a miss), the crew
 * sailed off (once), a buddy came home, and the island grew. Each is sent once, in the reminder
 * voice, and never while the app is open (the island shows it there). Guests get them too: they
 * come from the phone, not the cloud.
 */
object IslandNotices {

    /** Sends whatever the island has to say now, if anything, and remembers it was sent. */
    suspend fun check(context: Context) {
        val app = context.applicationContext
        val repo = MizuRepository(app)
        val now = ZonedDateTime.now()
        val current = repo.data.first()
        val notice = current.islandNotice(now) ?: return
        // Focus hides the island, so its news isn't sent there either (and isn't saved up for later).
        if (AppIconSwitcher.isForeground() || current.isFocus) {
            // The island tells it on screen; just don't send it later.
            repo.update { it.withIslandNoticeSent(notice) }
            return
        }
        val data = repo.update { it.withIslandNoticeSent(notice) }
        Notifier(app, repo).showIsland(data, notice, text(app, data, notice))
    }

    private fun text(context: Context, data: AppData, notice: IslandNotice): String {
        val voice = data.reminders.voice
        val res = when (notice.kind) {
            IslandNoticeKind.SCARED -> pick(voice, R.string.island_n_scared, R.string.island_n_scared_hinglish, R.string.island_n_scared_hindi, R.string.island_n_scared_marathi)
            IslandNoticeKind.DEPARTED -> pick(voice, R.string.island_n_departed, R.string.island_n_departed_hinglish, R.string.island_n_departed_hindi, R.string.island_n_departed_marathi)
            IslandNoticeKind.RETURN -> pick(voice, R.string.island_n_return, R.string.island_n_return_hinglish, R.string.island_n_return_hindi, R.string.island_n_return_marathi)
            IslandNoticeKind.GREW -> pick(voice, R.string.island_n_grew, R.string.island_n_grew_hinglish, R.string.island_n_grew_hindi, R.string.island_n_grew_marathi)
        }
        return when (notice.kind) {
            IslandNoticeKind.RETURN -> context.getString(res, Buddies.byId(notice.buddy.orEmpty()).name)
            IslandNoticeKind.GREW -> context.getString(res, context.getString(itemNameRes(notice.item!!)))
            else -> context.getString(res)
        }
    }

    private fun pick(voice: ReminderVoice, en: Int, hinglish: Int, hindi: Int, marathi: Int) = when (voice) {
        // The island is Playful's, so Coach (Focus's voice) uses the English lines if it ever shows.
        ReminderVoice.ENGLISH, ReminderVoice.COACH -> en
        ReminderVoice.HINGLISH -> hinglish
        ReminderVoice.HINDI -> hindi
        ReminderVoice.MARATHI -> marathi
    }

    private fun itemNameRes(item: com.devinetech.mizu.data.IslandItem) = com.devinetech.mizu.ui.island.itemName(item)
}

/** Checks the island every day at 10:00 (the "scared" and "sailed off" notifications), then books the next day. */
class IslandWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        IslandNotices.check(applicationContext)
        schedule(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "island"
        private const val HOUR = 10

        fun schedule(context: Context) {
            val now = ZonedDateTime.now()
            var next = now.toLocalDate().atStartOfDay(now.zone).plusHours(HOUR.toLong())
            if (!next.isAfter(now)) next = next.plusDays(1)
            WorkManager.getInstance(context).enqueueUniqueWork(
                NAME, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<IslandWorker>()
                    .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                    .build()
            )
        }
    }
}
