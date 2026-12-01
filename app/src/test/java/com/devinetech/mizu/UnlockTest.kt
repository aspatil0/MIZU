package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.nextCharacterId
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.data.withUnlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockTest {

    private val water = DRINKS.first()
    private val fresh = AppData(profile = sampleProfile, premium = Premium.PRO).withToday()

    private fun AppData.drinkGoal() = logWater(water, todayLog()!!.waterGoalMl)
    private fun AppData.twoMeals() =
        logMeal(MealType.LUNCH, "Dal", 180, 9).logMeal(MealType.DINNER, "Roti", 120, 3)
    private fun AppData.nextDay() = copy(dayOffset = dayOffset + 1).withToday()

    /** Finishes [days] full days in a row and stops on the last one. */
    private fun AppData.fullDays(days: Int): AppData {
        var d = this
        repeat(days) { i ->
            d = d.drinkGoal().twoMeals()
            if (i < days - 1) d = d.nextDay()
        }
        return d
    }

    @Test
    fun `there are 60 buddies with unique ids, art and stories`() {
        assertEquals(60, Buddies.all.size)
        assertEquals(60, Buddies.all.map { it.id }.toSet().size)
        assertEquals(60, Buddies.all.map { it.art }.toSet().size)
        assertEquals(60, Buddies.all.map { it.story }.toSet().size)
    }

    @Test
    fun `the first seven buddies keep their original ids and order`() {
        assertEquals(
            listOf("mizu", "botto", "pipko", "rexi", "hootini", "mochi", "kenji"),
            Buddies.daily.take(7).map { it.id }
        )
    }

    @Test
    fun `Legendary buddies are exactly the streak rewards`() {
        assertEquals(listOf(7, 14, 21, 30, 45, 60), Buddies.legendary.map { it.streakDays })
        assertTrue(Buddies.all.all { (it.rarity == Rarity.LEGENDARY) == (it.streakDays != null) })
    }

    @Test
    fun `reaching the goal collects the buddy and queues one celebration`() {
        val before = fresh.logWater(water, 250)
        assertTrue(before.collected.isEmpty())
        val after = before.drinkGoal()
        assertEquals(listOf("mizu"), after.collected)
        assertEquals(listOf("mizu"), after.pendingReveals)
        assertEquals(after.pendingReveals, after.logWater(water, 250).pendingReveals)
    }

    @Test
    fun `the next buddy appears the next day, not the same day`() {
        val done = fresh.drinkGoal()
        assertEquals("mizu", done.todayLog()!!.characterId)
        assertEquals("botto", done.nextDay().todayLog()!!.characterId)
    }

    @Test
    fun `an unfinished buddy comes back the next day`() {
        assertEquals("mizu", fresh.logWater(water, 250).nextDay().todayLog()!!.characterId)
    }

    @Test
    fun `undoing a drink never removes a buddy`() {
        val d = fresh.drinkGoal().undoWater()
        assertEquals(listOf("mizu"), d.collected)
    }

    @Test
    fun `a 7-day streak unlocks Blaze the moment the seventh goal is reached`() {
        val sixDays = fresh.fullDays(6).nextDay()
        val almost = sixDays.twoMeals().logWater(water, sixDays.todayLog()!!.waterGoalMl - 100)
        assertFalse("blaze" in almost.collected)
        val done = almost.logWater(water, 100)
        assertTrue("blaze" in done.collected)
        assertEquals("blaze", done.pendingReveals.last())
    }

    @Test
    fun `breaking a streak keeps everything and never gives a reward twice`() {
        val week = fresh.fullDays(7)
        val broken = week.nextDay().nextDay().nextDay()
        assertEquals(0, broken.streak().days)
        assertEquals(week.collected, broken.collected)
        val again = broken.fullDays(7)
        assertEquals(1, again.collected.count { it == "blaze" })
        assertEquals(1, again.pendingReveals.count { it == "blaze" })
    }

    @Test
    fun `sixty days collect every buddy, and no daily buddy is Legendary`() {
        val d = fresh.fullDays(60)
        assertEquals(60, d.collected.size)
        assertTrue(Buddies.legendary.all { it.id in d.collected })
        val legendaryIds = Buddies.legendary.map { it.id }
        val firstDays = d.days.values.sortedBy { it.date }.take(Buddies.daily.size)
        assertTrue(firstDays.none { it.characterId in legendaryIds })
    }

    @Test
    fun `once every daily buddy is collected the crew takes turns`() {
        val d = fresh.copy(collected = Buddies.daily.map { it.id })
        assertTrue(d.nextCharacterId() in d.collected)
    }

    @Test
    fun `people who update with a long streak get their rewards`() {
        val streak = fresh.fullDays(14)
        val old = streak.copy(
            collected = streak.collected - listOf("blaze", "nebula").toSet(),
            pendingReveals = emptyList()
        )
        assertEquals(listOf("blaze", "nebula"), old.withUnlocks().pendingReveals)
    }

    @Test
    fun `logging works even if the day has not been created yet`() {
        val d = AppData(profile = sampleProfile).logWater(water, 250)
        assertEquals(1, d.todayLog()!!.water.size)
    }

    @Test
    fun `nothing is logged before setup`() {
        assertNull(AppData().logWater(water, 250).todayLog())
    }
}
