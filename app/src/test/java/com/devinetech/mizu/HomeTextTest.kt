package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.Streak
import com.devinetech.mizu.data.UpdateKind
import com.devinetech.mizu.data.amountText
import com.devinetech.mizu.data.encouragement
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.message
import com.devinetech.mizu.data.speech
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.updates
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTextTest {

    private val start = AppData(profile = sampleProfile).withToday()
    private val goal = start.todayLog()!!.waterGoalMl // 2,950 ml

    private fun after(ml: Int): DayLog =
        (if (ml == 0) start else start.logWater(DRINKS.first(), ml)).todayLog()!!

    @Test
    fun `the buddy says something different as the day goes on`() {
        val lines = listOf(0, 300, 1000, 1650, 2500, goal).map { after(it).speech() }
        assertEquals("every stage has its own line", lines.size, lines.toSet().size)
        assertEquals("Every drop counts! 💙", lines[1])
        assertEquals("Halfway there!", lines[3])
        assertEquals("Goal achieved! 🎉", lines[5])
        assertEquals("extra water doesn't change it", lines[5], after(goal + 500).speech())
    }

    @Test
    fun `halfway is only said from halfway`() {
        assertFalse(after(goal / 2 - 10).speech() == "Halfway there!")
        assertEquals("Halfway there!", after(goal / 2).speech())
    }

    @Test
    fun `the amount never goes past the goal, and extra is separate`() {
        assertEquals("1,650 / 2,950 ml", after(1650).amountText())
        assertEquals("2,950 / 2,950 ml", after(goal).amountText())
        assertEquals("2,950 / 2,950 ml · +500 extra", after(goal + 500).amountText())
    }

    @Test
    fun `any progress at all earns a Great job`() {
        assertEquals("Let's go!", after(0).encouragement().title)
        listOf(250, 1500, goal).forEach { assertEquals("Great job!", after(it).encouragement().title) }
    }

    @Test
    fun `the streak message handles zero, one and many days`() {
        assertEquals("Reach today's goal to start a streak!", Streak(0, false).message())
        assertEquals("Keep it up! You've logged 1 day in a row", Streak(1, true).message())
        assertEquals("Keep it up! You've logged 7 days in a row", Streak(7, true).message())
    }

    @Test
    fun `the bell has a red dot until the goal is reached`() {
        fun kinds(d: AppData) = d.updates().filter { it.needsAction }.map { it.kind }
        assertEquals(listOf(UpdateKind.GOAL), kinds(start))

        val yesterday = after(0).copy(date = java.time.LocalDate.now().minusDays(1).toString(), goalReachedAt = 1L)
        val withStreak = start.copy(days = start.days + (yesterday.date to yesterday))
        assertEquals(listOf(UpdateKind.STREAK, UpdateKind.GOAL), kinds(withStreak))

        assertTrue(kinds(withStreak.logWater(DRINKS.first(), goal)).isEmpty())
    }

    @Test
    fun `the bell mentions reminders only when they're off`() {
        assertTrue(start.updates().any { it.kind == UpdateKind.REMINDERS })
        val on = start.copy(reminders = ReminderSettings(enabled = true))
        assertTrue(on.updates().none { it.kind == UpdateKind.REMINDERS })
    }
}
