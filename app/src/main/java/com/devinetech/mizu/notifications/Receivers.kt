package com.devinetech.mizu.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.withToday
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
        runAsync { addWater(app) }
    }

    companion object {
        const val ACTION = "com.devinetech.mizu.ADD_WATER"
        const val AMOUNT_ML = 250

        internal suspend fun addWater(app: Context) {
            val repo = MizuRepository(app)
            val data = repo.update { it.logWater(DRINKS.first(), AMOUNT_ML) }
            if (data.profile == null) return // everything was reset while the notification was showing
            ReminderScheduler.restartWaterTimer(app, data)
            Notifier(app, repo).showLogged(data)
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
