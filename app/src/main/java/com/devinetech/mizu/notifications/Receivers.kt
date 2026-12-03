package com.devinetech.mizu.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.devinetech.mizu.cloud.SyncScheduler
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.WaterCheck
import com.devinetech.mizu.data.WaterResult
import com.devinetech.mizu.data.tryLogWater
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.icons.LivingIcons
import com.devinetech.mizu.widget.MizuWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Runs [work] off the main thread. `goAsync` keeps the app alive until it has finished. */
private fun BroadcastReceiver.runAsync(work: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.Default).launch {
        try {
            work()
        } finally {
            pending.finish()
        }
    }
}

/** The "+250 ml" button: logs water without opening the app. */
class AddWaterReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val app = context.applicationContext
        val confirmed = intent.getBooleanExtra(EXTRA_CONFIRMED, false)
        runAsync { addWater(app, confirmed) }
    }

    companion object {
        const val ACTION = "com.devinetech.mizu.ADD_WATER"
        const val EXTRA_CONFIRMED = "com.devinetech.mizu.CONFIRMED"
        const val AMOUNT_ML = 250

        /** The same limits as in the app. [confirmed] is set by the "Yes, I drank it" button. */
        internal suspend fun addWater(app: Context, confirmed: Boolean = false) {
            val repo = MizuRepository(app)
            var result: WaterResult? = null
            val data = repo.update { d ->
                d.tryLogWater(DRINKS.first(), AMOUNT_ML, confirmed = confirmed).also { result = it }.data
            }
            if (data.profile == null) return // everything was reset while the notification was showing
            SyncScheduler.schedule(app, data) // the app may be closed, and this does nothing for guests
            val notifier = Notifier(app, repo)
            when (result?.check) {
                WaterCheck.OK -> {
                    ReminderScheduler.restartWaterTimer(app, data)
                    notifier.showLogged(data, tooMuch = result?.crossedWarning == true)
                }
                WaterCheck.CONFIRM_BURST -> notifier.askIfReallyDrunk(data)
                WaterCheck.DAILY_CAP -> notifier.showDailyCap(data)
                WaterCheck.TOO_FAST, null -> Unit // an accidental double tap
            }
            MizuWidget.refresh(app)
            LivingIcons.announceBadge(app)
            IslandNotices.check(app) // a buddy may have sailed home, or the island grown
        }
    }
}

/**
 * WorkManager restores its own jobs after a restart. This receiver also works out the meal and
 * streak times again, because a restart, app update or clock change can make them wrong.
 */
class RescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val app = context.applicationContext
        runAsync {
            val data = MizuRepository(app).update { it.withToday() }
            ReminderScheduler.sync(app, data, restartWater = false)
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED
        )
    }
}
