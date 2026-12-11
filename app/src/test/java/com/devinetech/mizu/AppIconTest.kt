package com.devinetech.mizu

import android.app.Application
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppIcon
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.iconFor
import com.devinetech.mizu.data.iconUnlocked
import com.devinetech.mizu.icons.AppIconSwitcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppIconTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    // The phone's own zone, like AppData.today().
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now(zone)

    private fun at(h: Int, m: Int = 0, date: LocalDate = today) = ZonedDateTime.of(date, LocalTime.of(h, m), zone)

    private fun day(date: LocalDate, ml: Int) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
        water = if (ml > 0) listOf(WaterEntry(date.toEpochDay(), 1, "water", ml, ml)) else emptyList()
    )

    /** Reached the goal on each of the [days] days before today. The Living icon is off here: it has its own tests. */
    /** A Premium user (icon packs are Premium) with a [days]-day streak. */
    private fun streakOf(days: Int, todayMl: Int = 0, premium: Premium = Premium.LEGEND) = AppData(
        profile = sampleProfile,
        livingIcon = false,
        premium = premium,
        days = ((1..days).map { day(today.minusDays(it.toLong()), 2000) } + day(today, todayMl)).associateBy { it.date }
    )

    // ---- The rules ----

    @Test
    fun `Classic is always there, Sparkle needs a week and Golden needs Legend`() {
        val new = AppData(profile = sampleProfile)
        assertTrue(new.iconUnlocked(AppIcon.CLASSIC))
        assertFalse(new.iconUnlocked(AppIcon.SPARKLE))
        assertTrue(streakOf(7).iconUnlocked(AppIcon.SPARKLE))
        assertFalse(streakOf(6).iconUnlocked(AppIcon.SPARKLE))
        assertFalse(new.copy(premium = Premium.PRO).iconUnlocked(AppIcon.GOLDEN))
        assertTrue(new.copy(premium = Premium.LEGEND).iconUnlocked(AppIcon.GOLDEN))
        assertFalse("nobody chooses the worried one", streakOf(30).iconUnlocked(AppIcon.WORRIED))
    }

    @Test
    fun `the Mizu character is a choice, and the progress icon follows today a quarter at a time`() {
        assertFalse("icon packs are Premium", AppData().iconUnlocked(AppIcon.MIZU))
        assertTrue(AppData(premium = Premium.LEGEND).iconUnlocked(AppIcon.MIZU))
        assertFalse("Sparkle too, even with a week's streak", streakOf(7, premium = Premium.NONE).iconUnlocked(AppIcon.SPARKLE))
        assertEquals("the progress icon too", AppIcon.CLASSIC,
            streakOf(0, todayMl = 1000, premium = Premium.NONE).copy(progressIcon = true).iconFor(at(12)))
        assertEquals(AppIcon.MIZU, streakOf(0).copy(appIcon = AppIcon.MIZU).iconFor(at(12)))

        fun progress(ml: Int) = streakOf(0, todayMl = ml).copy(progressIcon = true).iconFor(at(12))
        assertEquals(AppIcon.PROGRESS_0, progress(0))
        assertEquals(AppIcon.PROGRESS_0, progress(499))
        assertEquals(AppIcon.PROGRESS_25, progress(500))
        assertEquals(AppIcon.PROGRESS_50, progress(1000))
        assertEquals(AppIcon.PROGRESS_75, progress(1999))
        assertEquals(AppIcon.PROGRESS_100, progress(2600))
        assertEquals("off by default", AppIcon.CLASSIC, streakOf(0, todayMl = 1000).iconFor(at(12)))
        assertEquals("another icon wins", AppIcon.MIZU,
            streakOf(0, todayMl = 1000).copy(progressIcon = true, appIcon = AppIcon.MIZU).iconFor(at(12)))
    }

    @Test
    fun `a locked choice shows Classic, but stays saved`() {
        val d = AppData(profile = sampleProfile, appIcon = AppIcon.GOLDEN)
        assertEquals(AppIcon.CLASSIC, d.iconFor(at(12)))
        assertEquals(AppIcon.GOLDEN, d.copy(premium = Premium.LEGEND).iconFor(at(12)))
    }

    @Test
    fun `the mood icon turns worried after 20 00 while the streak is at risk, then back`() {
        val atRisk = streakOf(3).copy(moodIcon = true, appIcon = AppIcon.CLASSIC)
        assertEquals(AppIcon.CLASSIC, atRisk.iconFor(at(19, 59)))
        assertEquals(AppIcon.WORRIED, atRisk.iconFor(at(20, 0)))
        assertEquals("the goal is reached", AppIcon.CLASSIC, streakOf(3, todayMl = 2000).copy(moodIcon = true).iconFor(at(21)))
        assertEquals("a new day", AppIcon.CLASSIC, atRisk.iconFor(at(0, 5, today.plusDays(1))))
        assertEquals("off by default", AppIcon.CLASSIC, streakOf(3).iconFor(at(21)))
        assertEquals("no streak, nothing at risk", AppIcon.CLASSIC, streakOf(0).copy(moodIcon = true).iconFor(at(21)))
        assertEquals("back to the chosen icon", AppIcon.SPARKLE,
            streakOf(8, todayMl = 2000).copy(moodIcon = true, appIcon = AppIcon.SPARKLE).iconFor(at(21)))
    }

    // ---- The launcher aliases ----

    @Test
    fun `a fresh install shows exactly the classic icon, under the old launcher name`() {
        assertEquals(listOf(AppIcon.CLASSIC), AppIconSwitcher.shown(app))
        assertEquals("com.devinetech.mizu.MainActivity", AppIconSwitcher.aliasName(AppIcon.CLASSIC))
        AppIcon.entries.forEach { icon ->
            // Every alias is in the manifest and opens the app.
            val info = app.packageManager.getActivityInfo(
                ComponentName(app, AppIconSwitcher.aliasName(icon)), PackageManager.MATCH_DISABLED_COMPONENTS
            )
            assertEquals(MizuActivity::class.java.name, info.targetActivity)
        }
    }

    @Test
    fun `switching always leaves exactly one icon`() {
        for (icon in listOf(
            AppIcon.SPARKLE, AppIcon.GOLDEN, AppIcon.WORRIED, AppIcon.WORRIED, AppIcon.MIZU, AppIcon.PROGRESS_50,
            AppIcon.PROGRESS_75, AppIcon.CLASSIC, AppIcon.GOLDEN
        )) {
            AppIconSwitcher.switchTo(app, icon)
            assertEquals(listOf(icon), AppIconSwitcher.shown(app))
        }
        AppIconSwitcher.switchTo(app, AppIcon.CLASSIC)
        assertEquals(listOf(AppIcon.CLASSIC), AppIconSwitcher.shown(app))
    }

    @Test
    fun `leaving the app applies the chosen icon`() {
        val d = streakOf(8, todayMl = 2000).copy(appIcon = AppIcon.SPARKLE)
        AppIconSwitcher.sync(app, d, at(12), leaving = true)
        assertEquals(listOf(AppIcon.SPARKLE), AppIconSwitcher.shown(app))
        AppIconSwitcher.sync(app, AppData(profile = sampleProfile, livingIcon = false), at(12), leaving = true)
        assertEquals(listOf(AppIcon.CLASSIC), AppIconSwitcher.shown(app))
    }

    @Test
    fun `the Living icon switches to the state's alias, and back to Classic when it's turned off`() {
        val living = AppData(profile = sampleProfile, livingIcon = true, livingTest = com.devinetech.mizu.data.LivingState.JOYFUL)
        AppIconSwitcher.sync(app, living, at(13), leaving = true)
        assertEquals(listOf(AppIcon.LIVING_JOYFUL), AppIconSwitcher.shown(app))
        AppIconSwitcher.sync(app, living.copy(livingTest = com.devinetech.mizu.data.LivingState.CELEBRATE), at(13), leaving = true)
        assertEquals(listOf(AppIcon.LIVING_CELEBRATE), AppIconSwitcher.shown(app))
        AppIconSwitcher.sync(app, living.copy(livingIcon = false), at(13), leaving = true)
        assertEquals(listOf(AppIcon.CLASSIC), AppIconSwitcher.shown(app))
    }
}
