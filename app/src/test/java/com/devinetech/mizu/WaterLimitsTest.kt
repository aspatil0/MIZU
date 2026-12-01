package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.WaterCheck
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.drunkMl
import com.devinetech.mizu.data.extraMl
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.isOverWarning
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.shownMl
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.tryLogWater
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.undosLeft
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterLimitsTest {

    private val water = DRINKS.first()
    private val t0 = 1_800_000_000_000L
    private val minute = 60_000L
    private val fresh = AppData(profile = sampleProfile).withToday()
    private val goal = fresh.todayLog()!!.waterGoalMl // 2,950 ml

    private fun AppData.log() = todayLog()!!

    /** Adds drinks an hour apart, so only the daily limits apply. */
    private fun AppData.slowly(vararg amounts: Int): AppData {
        var d = this
        amounts.forEachIndexed { i, ml -> d = d.logWater(water, ml, t0 + i * 60 * minute) }
        return d
    }

    @Test
    fun `fifteen fast taps on +500 can't reach 30 litres`() {
        var d = fresh
        val checks = (0 until 15).map { i ->
            val result = d.tryLogWater(water, 500, t0 + i * 150L) // about 7 taps a second
            d = result.data
            result.check
        }
        assertEquals("taps 0, 5 and 10 are 750 ms apart", 1500, d.log().drunkMl)
        assertEquals(12, checks.count { it == WaterCheck.TOO_FAST })
        // The next tap that isn't too fast has to be confirmed.
        assertEquals(WaterCheck.CONFIRM_BURST, d.tryLogWater(water, 500, t0 + 3000).check)
    }

    @Test
    fun `a second add within 700 ms is ignored`() {
        val one = fresh.tryLogWater(water, 250, t0).data
        assertEquals(WaterCheck.TOO_FAST, one.tryLogWater(water, 250, t0 + 699).check)
        assertEquals(one, one.tryLogWater(water, 250, t0 + 699).data)
        assertEquals(WaterCheck.OK, one.tryLogWater(water, 250, t0 + 700).check)
    }

    @Test
    fun `moving the clock back doesn't block logging`() {
        val one = fresh.tryLogWater(water, 250, t0).data
        assertEquals(WaterCheck.OK, one.tryLogWater(water, 250, t0 - 60 * minute).check)
    }

    @Test
    fun `more than 1,500 ml in 10 minutes has to be confirmed first`() {
        val exactly = fresh.tryLogWater(water, 1000, t0).data.tryLogWater(water, 500, t0 + minute)
        assertEquals("exactly 1,500 ml is fine", WaterCheck.OK, exactly.check)

        val more = exactly.data.tryLogWater(water, 150, t0 + 2 * minute)
        assertEquals(WaterCheck.CONFIRM_BURST, more.check)
        assertEquals("nothing is saved until the user says Yes", 1500, more.data.log().drunkMl)

        val later = exactly.data.tryLogWater(water, 150, t0 + 11 * minute)
        assertEquals("the first 1,000 ml is now outside the window", WaterCheck.OK, later.check)
    }

    @Test
    fun `saying Yes saves the drink and doesn't ask again straight away`() {
        val burst = fresh.tryLogWater(water, 1000, t0).data.tryLogWater(water, 500, t0 + minute).data
        val yes = burst.tryLogWater(water, 500, t0 + 2 * minute, confirmed = true)
        assertEquals(WaterCheck.OK, yes.check)
        assertEquals(2000, yes.data.log().drunkMl)
        assertEquals(WaterCheck.OK, yes.data.tryLogWater(water, 250, t0 + 3 * minute).check)
        assertEquals(WaterCheck.CONFIRM_BURST, yes.data.tryLogWater(water, 1600, t0 + 3 * minute).check)
    }

    @Test
    fun `the warning appears once, at twice the goal`() {
        val almost = fresh.slowly(goal, goal - 100)
        assertFalse(almost.log().isOverWarning)
        val crossing = almost.tryLogWater(water, 100, t0 + 300 * minute)
        assertTrue(crossing.crossedWarning)
        assertTrue(crossing.data.log().isOverWarning)
        val small = fresh.copy(days = fresh.days.mapValues { it.value.copy(waterGoalMl = 1000) }).slowly(1000, 1000)
        assertFalse(small.tryLogWater(water, 100, t0 + 300 * minute).crossedWarning)
    }

    @Test
    fun `nothing goes past 6,000 ml, even when confirmed`() {
        val full = fresh.slowly(2000, 2000, 1900)
        assertEquals(WaterCheck.OK, full.tryLogWater(water, 100, t0 + 300 * minute).check)
        assertEquals(WaterCheck.DAILY_CAP, full.tryLogWater(water, 150, t0 + 300 * minute).check)
        assertEquals(WaterCheck.DAILY_CAP, full.tryLogWater(water, 150, t0 + 300 * minute, confirmed = true).check)
    }

    @Test
    fun `the cap counts what was drunk, not its hydration value`() {
        val coffee = DRINKS.first { it.id == "coffee" }
        val d = fresh.logWater(coffee, 5900, t0)
        assertEquals(4720, d.log().hydrationMl)
        assertEquals(WaterCheck.DAILY_CAP, d.tryLogWater(coffee, 150, t0 + 60 * minute).check)
    }

    @Test
    fun `the main number stops at the goal and the rest is extra`() {
        val d = fresh.slowly(goal, 500)
        assertEquals(goal, d.log().shownMl)
        assertEquals(500, d.log().extraMl)
        assertEquals(goal + 500, d.log().hydrationMl)
        assertEquals(1f, d.log().waterProgress, 0f)
    }

    @Test
    fun `even an old 30 litre day looks right`() {
        val d = fresh.slowly(30_000)
        assertEquals(goal, d.log().shownMl)
        assertEquals(1f, d.log().waterProgress, 0f)
    }

    @Test
    fun `the last five drinks can be undone one by one`() {
        var d = fresh.slowly(100, 200, 300, 400, 500, 600, 700)
        val left = mutableListOf<Int>()
        repeat(7) {
            left += d.log().undosLeft()
            d = d.undoWater()
        }
        assertEquals(listOf(5, 4, 3, 2, 1, 0, 0), left)
        assertEquals(listOf(100, 200), d.log().water.map { it.ml })
        assertEquals("a new drink starts the count again", 3, d.logWater(water, 250, t0).log().undosLeft())
    }

    @Test
    fun `undoing below the goal reopens the day, and the buddy stays without a second party`() {
        val done = fresh.slowly(goal - 100, 100)
        assertTrue(done.log().isDone)
        assertEquals(listOf("mizu"), done.pendingReveals)

        val undone = done.undoWater()
        assertFalse(undone.log().isDone)
        assertEquals(listOf("mizu"), undone.collected)

        val again = undone.logWater(water, 100, t0 + 600 * minute)
        assertTrue(again.log().isDone)
        assertEquals(listOf("mizu"), again.pendingReveals)
    }

    @Test
    fun `undoing only the extra keeps the day done`() {
        assertTrue(fresh.slowly(goal, 500).undoWater().log().isDone)
    }

    @Test
    fun `the limits match the agreed values`() {
        assertEquals(700L, WaterLimits.DEBOUNCE_MS)
        assertEquals(10 * minute, WaterLimits.BURST_WINDOW_MS)
        assertEquals(1500, WaterLimits.BURST_ML)
        assertEquals(200, WaterLimits.WARN_PERCENT)
        assertEquals(6000, WaterLimits.DAILY_CAP_ML)
        assertEquals(5, WaterLimits.UNDO_STEPS)
    }
}
