package com.devinetech.mizu.icons

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppIcon
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.iconFor
import com.devinetech.mizu.data.livingOn
import com.devinetech.mizu.data.nextLivingChange
import com.devinetech.mizu.data.progressOn
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Switches the launcher icon by turning activity-aliases on and off (see AndroidManifest.xml).
 *
 * - The new icon is turned on before the old one is turned off, so there's never a moment with
 *   no icon and the app can't disappear from the launcher.
 * - It never switches while the app is on screen: Android may close the app when the alias that
 *   opened it is turned off. MizuActivity switches when it goes to the background, and
 *   [IconWorker] checks every hour.
 * - Android remembers which alias is on through updates and restarts.
 */
object AppIconSwitcher {

    /** The alias for each icon. The classic one keeps the old launcher name, so home-screen icons survive the update. */
    fun aliasName(icon: AppIcon): String = "com.devinetech.mizu." + when (icon) {
        AppIcon.CLASSIC -> "MainActivity"
        AppIcon.SPARKLE -> "IconSparkle"
        AppIcon.GOLDEN -> "IconGolden"
        AppIcon.WORRIED -> "IconWorried"
        AppIcon.LIVING_WAKEUP -> "LivingWakeup"
        AppIcon.LIVING_TIRED -> "LivingTired"
        AppIcon.LIVING_JOYFUL -> "LivingJoyful"
        AppIcon.LIVING_WILT -> "LivingWilt"
        AppIcon.LIVING_BLOOM -> "LivingBloom"
        AppIcon.LIVING_CELEBRATE -> "LivingCelebrate"
        AppIcon.MIZU -> "IconMizu"
        AppIcon.PROGRESS_0 -> "IconProgress0"
        AppIcon.PROGRESS_25 -> "IconProgress25"
        AppIcon.PROGRESS_50 -> "IconProgress50"
        AppIcon.PROGRESS_75 -> "IconProgress75"
        AppIcon.PROGRESS_100 -> "IconProgress100"
    }

    private fun component(context: Context, icon: AppIcon) = ComponentName(context.packageName, aliasName(icon))

    private fun isOn(context: Context, icon: AppIcon): Boolean =
        when (context.packageManager.getComponentEnabledSetting(component(context, icon))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon == AppIcon.CLASSIC // as in the manifest
            else -> false
        }

    /** The icons whose aliases are on. Normally exactly one. */
    fun shown(context: Context): List<AppIcon> = AppIcon.entries.filter { isOn(context, it) }

    /** Shows [icon]: turns it on first, then the others off. Does nothing if it's already the only one. */
    fun switchTo(context: Context, icon: AppIcon) {
        if (shown(context) == listOf(icon)) return
        val pm = context.packageManager
        pm.setComponentEnabledSetting(
            component(context, icon), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP
        )
        AppIcon.entries.filter { it != icon && isOn(context, it) }.forEach {
            pm.setComponentEnabledSetting(
                component(context, it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP
            )
        }
    }

    /** Whether the app is on screen now. */
    fun isForeground(): Boolean {
        val me = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(me)
        return me.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
    }

    /**
     * Brings the launcher icon in line with the settings and the time. Skipped while the app is on
     * screen, unless [leaving] (the app is going to the background right now).
     */
    fun sync(context: Context, data: AppData, now: ZonedDateTime = ZonedDateTime.now(), leaving: Boolean = false) {
        if (!leaving && isForeground()) return
        runCatching { switchTo(context, data.iconFor(now)) }
    }
}

/**
 * The Living icon's clock: wakes at the next 05:00, 12:00 or 17:00 (or when a badge's day of
 * celebration ends), announces a new badge, switches the icon if the app isn't on screen, and
 * books the next run. If the app is on screen, it switches when the app goes to the background.
 */
class LivingIconWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        val data = MizuRepository(app).data.first()
        if (!data.livingOn) return Result.success()
        LivingIcons.announceBadge(app)
        AppIconSwitcher.sync(app, data)
        schedule(app, data)
        return Result.success()
    }

    companion object {
        private const val NAME = "living_icon"

        /** Books the next run, replacing any earlier one. Cancels it if the Living icon is off. */
        fun schedule(context: Context, data: AppData) {
            val work = WorkManager.getInstance(context)
            if (!data.livingOn) {
                work.cancelUniqueWork(NAME)
                return
            }
            val now = ZonedDateTime.now()
            val wait = Duration.between(now, nextLivingChange(data, now)).toMillis().coerceAtLeast(60_000L)
            work.enqueueUniqueWork(
                NAME, ExistingWorkPolicy.REPLACE,
                OneTimeWorkRequestBuilder<LivingIconWorker>().setInitialDelay(wait, TimeUnit.MILLISECONDS).build()
            )
        }
    }
}

/**
 * Checks the icon every hour while the mood or progress icon is on, so it can turn worried and
 * back, or catch up with drinks logged from a notification or the widget.
 */
class IconWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val data = MizuRepository(applicationContext).data.first()
        AppIconSwitcher.sync(applicationContext, data)
        if (!data.moodIcon && !data.progressOn) cancel(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "app_icon"

        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NAME, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<IconWorker>(1, TimeUnit.HOURS).build()
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(NAME)
        }
    }
}
