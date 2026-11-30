package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.FixedReminder
import com.devinetech.mizu.data.LineValues
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.Tone
import com.devinetech.mizu.data.formatInterval
import com.devinetech.mizu.data.isActiveAt
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.minuteOf
import com.devinetech.mizu.data.nextOccurrence
import com.devinetech.mizu.data.pickLine
import com.devinetech.mizu.data.reminderTone
import com.devinetech.mizu.data.shouldRemindWater
import com.devinetech.mizu.data.shouldShow
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import kotlin.random.Random

class ReminderRulesTest {

    private val on = ReminderSettings(enabled = true)
    private val data = AppData(profile = sampleProfile, reminders = on).withToday()

    /** 2 March 2026 was a Monday. */
    private fun monday(h: Int, m: Int = 0): LocalDateTime = LocalDateTime.of(2026, 3, 2, h, m)
    private val minute = 60_000L
    private val t0 = 1_800_000_000_000L

    // ---- Active hours and quiet days ----

    @Test
    fun `active hours include the start but not the end`() {
        assertFalse(on.isActiveAt(monday(7, 59)))
        assertTrue(on.isActiveAt(monday(8)))
        assertTrue(on.isActiveAt(monday(21, 59)))
        assertFalse(on.isActiveAt(monday(22)))
    }

    @Test
    fun `quiet days are silent`() {
        val quiet = on.copy(quietDays = listOf(1))
        assertFalse(quiet.isActiveAt(monday(12)))
        assertTrue(quiet.isActiveAt(monday(12).plusDays(1)))
    }

    @Test
    fun `overnight hours wrap past midnight and belong to the evening before`() {
        val night = on.copy(startMin = 18 * 60, endMin = 2 * 60, quietDays = listOf(1))
        assertFalse(night.isActiveAt(monday(12)))
        assertFalse("Monday evening is quiet", night.isActiveAt(monday(20)))
        assertTrue("01:00 on Monday belongs to Sunday", night.isActiveAt(monday(1)))
        assertFalse("01:00 on Tuesday belongs to Monday", night.isActiveAt(monday(1).plusDays(1)))
    }

    @Test
    fun `equal start and end times mean all day`() {
        val always = on.copy(startMin = 480, endMin = 480)
        assertTrue(always.isActiveAt(monday(3)))
    }

    // ---- Water ----

    @Test
    fun `water reminders respect the switch, the profile and active hours`() {
        assertTrue(data.shouldRemindWater(monday(12), t0))
        assertFalse(data.copy(reminders = ReminderSettings()).shouldRemindWater(monday(12), t0))
        assertFalse(AppData(reminders = on).shouldRemindWater(monday(12), t0))
        assertFalse(data.shouldRemindWater(monday(23), t0))
    }

    @Test
    fun `no water reminder within one interval of a drink`() {
        val drank = data.logWater(DRINKS.first(), 250, now = t0)
        assertFalse(drank.shouldRemindWater(monday(12), t0 + 59 * minute))
        assertTrue(drank.shouldRemindWater(monday(12), t0 + 60 * minute))
    }

    @Test
    fun `no water reminder once the goal is done`() {
        val done = data.logWater(DRINKS.first(), data.todayLog()!!.waterGoalMl, now = t0)
        assertFalse(done.shouldRemindWater(monday(12), t0 + 600 * minute))
    }

    // ---- Fixed reminders ----

    @Test
    fun `a meal reminder is skipped once that meal is logged`() {
        val due = monday(13)
        assertTrue(data.shouldShow(FixedReminder.LUNCH, due, due))
        val ate = data.logMeal(MealType.LUNCH, "Dal", 180, 9)
        assertFalse(ate.shouldShow(FixedReminder.LUNCH, due, due))
        assertTrue(ate.shouldShow(FixedReminder.DINNER, due, due))
    }

    @Test
    fun `a very late reminder is dropped`() {
        val due = monday(13)
        assertTrue(data.shouldShow(FixedReminder.LUNCH, due, due.plusMinutes(90)))
        assertFalse(data.shouldShow(FixedReminder.LUNCH, due, due.plusHours(3)))
        assertFalse(data.shouldShow(FixedReminder.LUNCH, due, due.plusDays(1)))
    }

    @Test
    fun `the streak saver stops only when the whole day is complete`() {
        val due = monday(20)
        val water = data.logWater(DRINKS.first(), data.todayLog()!!.waterGoalMl)
        assertTrue("meals are still missing", water.shouldShow(FixedReminder.STREAK_SAVER, due, due))
        val complete = water.logMeal(MealType.LUNCH, "Dal", 180, 9).logMeal(MealType.DINNER, "Roti", 120, 3)
        assertFalse(complete.shouldShow(FixedReminder.STREAK_SAVER, due, due))
    }

    @Test
    fun `switched-off reminders have no time`() {
        assertEquals(20 * 60, on.minuteOf(FixedReminder.STREAK_SAVER))
        assertNull(on.copy(streakSaver = false).minuteOf(FixedReminder.STREAK_SAVER))
        assertNull(on.copy(mealsEnabled = false).minuteOf(FixedReminder.LUNCH))
    }

    @Test
    fun `the next occurrence is always later than now`() {
        assertEquals(monday(13), nextOccurrence(13 * 60, monday(12, 59)))
        assertEquals(monday(13).plusDays(1), nextOccurrence(13 * 60, monday(13)))
    }

    // ---- Wording ----

    @Test
    fun `the tone builds up through the day`() {
        assertEquals(Tone.CHEERFUL, data.reminderTone(monday(9)))
        assertEquals(Tone.PLEADING, data.reminderTone(monday(15)))
        assertEquals(Tone.DRAMATIC, data.reminderTone(monday(21)))
    }

    @Test
    fun `someone who is on track is not guilt-tripped`() {
        val goal = data.todayLog()!!.waterGoalMl
        val ahead = data.logWater(DRINKS.first(), goal * 95 / 100)
        assertEquals(Tone.CHEERFUL, ahead.reminderTone(monday(20)))
        val nearly = data.logWater(DRINKS.first(), goal * 80 / 100)
        assertEquals(Tone.PLEADING, nearly.reminderTone(monday(21)))
    }

    @Test
    fun `the same line never appears twice in a row`() {
        val lines = listOf("a", "b", "c")
        val random = Random(5)
        var last: String? = null
        repeat(300) {
            val line = pickLine(lines, last, streak = 1, random = random)
            assertNotEquals(last, line)
            last = line
        }
    }

    @Test
    fun `streak lines are used only when there is a streak`() {
        val lines = listOf("Keep your {streak}-day streak", "Sip?")
        repeat(50) { assertEquals("Sip?", pickLine(lines, null, streak = 0, random = Random(it))) }
    }

    @Test
    fun `placeholders are filled in`() {
        val text = LineValues("Asha", "Mizu", 450, 6).fill("{name}, {buddy}: {left} ml, {streak} days")
        assertEquals("Asha, Mizu: 450 ml, 6 days", text)
    }

    @Test
    fun `intervals read naturally`() {
        assertEquals(
            listOf("15 min", "1 h", "1.5 h", "3 h", "1 h 10 min"),
            listOf(15, 60, 90, 180, 70).map(::formatInterval)
        )
    }
}
