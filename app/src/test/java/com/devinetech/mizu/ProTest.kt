package com.devinetech.mizu

import android.app.Activity
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.billing.LocalEntitlementRepository
import com.devinetech.mizu.billing.ProPlan
import com.devinetech.mizu.billing.PurchaseResult
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.FREE_BUDDIES
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.canCollect
import com.devinetech.mizu.data.hasNewDailyBuddy
import com.devinetech.mizu.data.intervalFor
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.nextCharacterId
import com.devinetech.mizu.data.shouldRemindWater
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withPro
import com.devinetech.mizu.data.withToday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class ProTest {

    private val free = AppData(profile = sampleProfile).withToday()

    private fun AppData.fullDays(days: Int): AppData {
        var d = this
        repeat(days) { i ->
            d = d.logWater(DRINKS.first(), d.todayLog()!!.waterGoalMl)
                .logMeal(MealType.LUNCH, "Dal", 180, 9)
                .logMeal(MealType.DINNER, "Roti", 120, 3)
            if (i < days - 1) d = d.copy(dayOffset = d.dayOffset + 1).withToday()
        }
        return d
    }

    @Test
    fun `the free buddies are the first 20, and none is Legendary`() {
        assertEquals(20, FREE_BUDDIES.size)
        assertEquals("snowpuff", FREE_BUDDIES.last().id)
        assertTrue(FREE_BUDDIES.all { it.streakDays == null })
        assertTrue(free.canCollect(Buddies.byId("snowpuff")))
        assertFalse(free.canCollect(Buddies.byId("chai")))
    }

    @Test
    fun `free users collect all 20 free buddies, then their crew takes turns`() {
        val d = free.fullDays(25)
        assertEquals(FREE_BUDDIES.map { it.id }, d.collected)
        assertFalse(d.hasNewDailyBuddy())
        assertTrue(d.nextCharacterId() in d.collected)
    }

    @Test
    fun `upgrading brings earned Legendary buddies and new daily ones`() {
        val d = free.fullDays(25).withPro(true)
        assertTrue(listOf("blaze", "nebula", "mecha_kenji").all { it in d.collected })
        assertFalse("tsuru" in d.collected)
        assertTrue(d.pendingReveals.takeLast(3) == listOf("blaze", "nebula", "mecha_kenji"))
        assertEquals("chai", d.nextCharacterId())
    }

    @Test
    fun `losing Pro keeps every buddy and saved choice`() {
        val pro = free.withPro(true).fullDays(30).copy(
            fillTheme = FillTheme.TREE, reminders = ReminderSettings(enabled = true, intervalMin = 45)
        )
        val lapsed = pro.withPro(false)
        assertEquals(pro.collected, lapsed.collected)
        assertEquals(FillTheme.BUDDY, lapsed.activeTheme)
        assertEquals(FillTheme.TREE, lapsed.withPro(true).activeTheme)
        assertEquals(60, lapsed.reminders.intervalFor(lapsed.proUnlocked))
        assertEquals(45, lapsed.reminders.intervalMin)
    }

    @Test
    fun `without Pro a custom interval moves up to a standard one`() {
        fun used(minutes: Int) = ReminderSettings(intervalMin = minutes).intervalFor(pro = false)
        assertEquals(listOf(30, 30, 90, 180), listOf(20, 30, 75, 500).map(::used))
        assertEquals(20, ReminderSettings(intervalMin = 20).intervalFor(pro = true))
    }

    @Test
    fun `reminders use the allowed interval`() {
        val noon = LocalDateTime.of(2026, 3, 2, 12, 0)
        val start = 1_800_000_000_000L
        val d = free.copy(reminders = ReminderSettings(enabled = true, intervalMin = 45))
            .logWater(DRINKS.first(), 250, now = start)
        assertFalse(d.shouldRemindWater(noon, start + 50 * 60_000L))
        assertTrue(d.copy(proUnlocked = true).shouldRemindWater(noon, start + 50 * 60_000L))
    }

    @Test
    fun `debug builds can unlock Pro, and release builds can't`() = runBlocking {
        val repo = MizuRepository(ApplicationProvider.getApplicationContext())
        repo.update { free }
        val activity = Robolectric.buildActivity(Activity::class.java).get()

        val release = LocalEntitlementRepository(repo, testingAllowed = false)
        assertEquals(PurchaseResult.UNAVAILABLE, release.purchase(activity, ProPlan.YEARLY))
        assertFalse(release.setForTesting(true))
        assertFalse(release.isPro.first())

        val debug = LocalEntitlementRepository(repo, testingAllowed = true)
        assertEquals(PurchaseResult.SUCCESS, debug.purchase(activity, ProPlan.LIFETIME))
        assertTrue(debug.isPro.first())
        assertTrue("prices must come from the store", debug.offers.first().all { it.price == null })
    }
}
