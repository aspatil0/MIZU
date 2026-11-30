package com.devinetech.mizu.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.FixedReminder
import com.devinetech.mizu.data.MIN_REMINDER_INTERVAL
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.intervalFor
import com.devinetech.mizu.data.minuteOf
import com.devinetech.mizu.data.nextOccurrence
import com.devinetech.mizu.data.shouldRemindWater
import com.devinetech.mizu.data.shouldShow
import com.devinetech.mizu.data.withToday
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules reminders with WorkManager, which keeps them across restarts.
 *
 * - Water repeats at the user's interval. Every drink restarts the timer, so the next nudge
 *   comes a full interval after the last drink.
 * - Meals and the streak saver are one-off jobs. Each one schedules itself for the next day.
 *
 * Workers check the rules again when they run, so an out-of-date job never shows anything wrong.
 */
object ReminderScheduler {

    internal const val WATER = "water_reminder"
    internal const val FIXED_TAG = "fixed_reminder"
    internal const val KEY_REMINDER = "reminder"
    internal const val KEY_DUE = "due"

    private fun isOn(data: AppData) = data.reminders.enabled && data.profile != null

    /**
     * Makes the schedule match the settings. Call it when settings change, when the app opens,
     * and after a restart or clock change.
     *
     * @param restartWater starts the water timer again. Needed when the interval changes.
     */
    fun sync(context: Context, data: AppData, restartWater: Boolean) {
        val work = WorkManager.getInstance(context)
        work.cancelAllWorkByTag(FIXED_TAG)
        if (!isOn(data)) {
            work.cancelUniqueWork(WATER)
            return
        }
        enqueueWater(work, data, restartWater)
        val now = LocalDateTime.now()
        FixedReminder.entries.forEach { enqueueFixed(work, data, it, now) }
    }

    /** Counts the interval from now. Call it after each drink. */
    fun restartWaterTimer(context: Context, data: AppData) {
        if (isOn(data)) enqueueWater(WorkManager.getInstance(context), data, restart = true)
    }

    internal fun scheduleNext(context: Context, data: AppData, reminder: FixedReminder) {
        if (isOn(data)) enqueueFixed(WorkManager.getInstance(context), data, reminder, LocalDateTime.now())
    }

    private fun enqueueWater(work: WorkManager, data: AppData, restart: Boolean) {
        val minutes = data.reminders.intervalFor(data.proUnlocked).coerceAtLeast(MIN_REMINDER_INTERVAL).toLong()
        work.enqueueUniquePeriodicWork(
            WATER,
            if (restart) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WaterReminderWorker>(minutes, TimeUnit.MINUTES)
                .setInitialDelay(minutes, TimeUnit.MINUTES)
                .build()
        )
    }

    private fun enqueueFixed(work: WorkManager, data: AppData, reminder: FixedReminder, now: LocalDateTime) {
        val minute = data.reminders.minuteOf(reminder) ?: return
        val due = nextOccurrence(minute, now)
        work.enqueueUniqueWork(
            // The date in the name lets a running job queue tomorrow's without replacing itself.
            "${reminder.name}_${due.toLocalDate()}",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<FixedReminderWorker>()
                .setInitialDelay(Duration.between(now, due).toMillis(), TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_REMINDER to reminder.name, KEY_DUE to due.toString()))
                .addTag(FIXED_TAG)
                .build()
        )
    }
}

class WaterReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repo = MizuRepository(applicationContext)
        val data = repo.update { it.withToday() }
        if (data.shouldRemindWater(LocalDateTime.now(), System.currentTimeMillis())) {
            Notifier(applicationContext, repo).showWater(data)
        }
        return Result.success()
    }
}

class FixedReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val reminder = inputData.getString(ReminderScheduler.KEY_REMINDER)
            ?.let { name -> FixedReminder.entries.firstOrNull { it.name == name } }
        val due = inputData.getString(ReminderScheduler.KEY_DUE)
            ?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
        if (reminder == null || due == null) return Result.failure()

        val repo = MizuRepository(applicationContext)
        val data = repo.update { it.withToday() }
        // Queue tomorrow's first, so nothing after this can break the daily chain.
        ReminderScheduler.scheduleNext(applicationContext, data, reminder)
        if (data.shouldShow(reminder, due, LocalDateTime.now())) {
            Notifier(applicationContext, repo).showFixed(data, reminder)
        }
        return Result.success()
    }
}
