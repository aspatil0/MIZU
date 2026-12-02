package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MizuMood
import com.devinetech.mizu.data.MizuMood.DRYING
import com.devinetech.mizu.data.MizuMood.EVAPORATED
import com.devinetech.mizu.data.MizuMood.FADED
import com.devinetech.mizu.data.MizuMood.FINE
import com.devinetech.mizu.data.MizuMood.GRUMPY
import com.devinetech.mizu.data.MizuMood.HAPPY
import com.devinetech.mizu.data.MizuMood.OVERJOYED
import com.devinetech.mizu.data.MizuMood.THIRSTY
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.moodFor
import com.devinetech.mizu.data.tryLogWater
import com.devinetech.mizu.data.withComeback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class MoodTest {

    private val india = ZoneId.of("Asia/Kolkata")
    private val london = ZoneId.of("Europe/London")

    /** Wednesday. */
    private val today: LocalDate = LocalDate.of(2026, 3, 11)

    private fun at(h: Int, m: Int = 0, date: LocalDate = today, zone: ZoneId = india) =
        ZonedDateTime.of(date, LocalTime.of(h, m), zone)

    private fun millis(date: LocalDate, h: Int, m: Int = 0, zone: ZoneId = india) =
        at(h, m, date, zone).toInstant().toEpochMilli()

    /** [ml] of water on [date], drunk at [hour]:00. The goal is 2000 ml. */
    private fun day(date: LocalDate, ml: Int, hour: Int = 9, zone: ZoneId = india) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
        water = if (ml > 0) listOf(WaterEntry(date.toEpochDay(), millis(date, hour, zone = zone), "water", ml, ml))
        else emptyList()
    )

    private fun data(vararg logs: DayLog) = AppData(profile = sampleProfile, days = logs.associateBy { it.date })

    private fun AppData.mood(time: ZonedDateTime) = moodFor(this, time)

    // ---- Each mood ----

    @Test
    fun `reaching the goal makes Mizu happy, and overjoyed after a week`() {
        assertEquals(HAPPY, data(day(today, 2000)).mood(at(10)))
        val week = (0L..6L).map { day(today.minusDays(it), 2000) }.toTypedArray()
        assertEquals(OVERJOYED, data(*week).mood(at(10)))
        assertEquals("6 days isn't a week", HAPPY, data(*week.take(6).toTypedArray()).mood(at(10)))
    }

    @Test
    fun `a normal morning is fine`() {
        assertEquals(FINE, data(day(today.minusDays(1), 2000), day(today, 1000, hour = 10)).mood(at(11)))
    }

    @Test
    fun `three hours without a drink makes Mizu grumpy`() {
        val d = data(day(today.minusDays(1), 2000), day(today, 900, hour = 9))
        assertEquals(FINE, d.mood(at(11, 59)))
        assertEquals(GRUMPY, d.mood(at(12, 0)))
    }

    @Test
    fun `the wait counts from the start of the reminder hours, not from last night`() {
        // Yesterday's last drink was at 21:00, and the reminder hours start at 8:00.
        val d = data(day(today.minusDays(1), 2000, hour = 21))
        assertEquals(FINE, d.mood(at(10, 59)))
        assertEquals(GRUMPY, d.mood(at(11, 0)))
    }

    @Test
    fun `Mizu isn't grumpy outside the reminder hours`() {
        val d = data(day(today.minusDays(1), 0), day(today, 1000, hour = 9)).copy(
            days = mapOf(today.toString() to day(today, 1000, hour = 9)) // no streak, so not drying
        )
        assertEquals(FINE, d.mood(at(23, 0)))
    }

    @Test
    fun `under 40 percent in the afternoon is thirsty`() {
        val d = data(day(today.minusDays(1), 2000), day(today, 600, hour = 14))
        assertEquals(FINE, d.mood(at(13, 59)))
        assertEquals(THIRSTY, d.mood(at(14, 30)))
        assertEquals("40 % is enough", FINE, data(day(today.minusDays(1), 2000), day(today, 800, hour = 14)).mood(at(14, 30)))
    }

    @Test
    fun `a streak at risk in the evening is drying`() {
        val d = data(day(today.minusDays(1), 2000), day(today, 1000, hour = 20))
        assertEquals(DRYING, d.mood(at(20, 30)))
        assertEquals("no streak, nothing to lose", FINE, data(day(today, 1000, hour = 20)).mood(at(20, 30)))
    }

    @Test
    fun `missing yesterday and barely starting today is faded`() {
        assertEquals(FADED, data(day(today.minusDays(1), 500), day(today, 0)).mood(at(9)))
        assertEquals(FADED, data(day(today.minusDays(1), 500)).mood(at(9)))
        assertEquals("a quarter is enough", FINE, data(day(today.minusDays(1), 500), day(today, 500, hour = 9)).mood(at(9, 30)))
    }

    @Test
    fun `three days with no drinks is evaporated`() {
        assertEquals(EVAPORATED, data(day(today.minusDays(3), 2000)).mood(at(10)))
        assertEquals("two days is only faded", FADED, data(day(today.minusDays(2), 2000)).mood(at(10)))
        // Opening the app without drinking doesn't count as a log.
        assertEquals(EVAPORATED, data(day(today.minusDays(4), 0), day(today.minusDays(1), 0)).mood(at(10)))
    }

    @Test
    fun `a brand-new user is never faded or evaporated`() {
        assertEquals(FINE, data(day(today, 0)).mood(at(9)))
        assertEquals(THIRSTY, data(day(today, 0)).mood(at(15)))
        assertEquals(FINE, AppData(profile = sampleProfile).mood(at(9)))
    }

    @Test
    fun `with sad moods off Mizu never goes below thirsty`() {
        fun AppData.calm() = copy(showSadMoods = false)
        assertEquals(THIRSTY, data(day(today.minusDays(3), 2000)).calm().mood(at(10)))
        assertEquals(THIRSTY, data(day(today.minusDays(1), 500)).calm().mood(at(9)))
        assertEquals(THIRSTY, data(day(today.minusDays(1), 2000), day(today, 1000, hour = 20)).calm().mood(at(20, 30)))
        assertEquals("grumpy isn't a sad mood", GRUMPY,
            data(day(today.minusDays(1), 2000), day(today, 900, hour = 9)).calm().mood(at(12)))
    }

    @Test
    fun `sad moods are only the three saddest`() {
        assertEquals(listOf(DRYING, FADED, EVAPORATED), MizuMood.entries.filter { it.isSad })
    }

    // ---- Midnight and time zones ----

    @Test
    fun `at midnight a reached goal stops counting and yesterday decides`() {
        val yesterday = today.minusDays(1)
        val done = data(day(yesterday.minusDays(1), 2000), day(yesterday, 2000))
        assertEquals(HAPPY, done.mood(at(23, 59, date = yesterday)))
        assertEquals(FINE, done.mood(at(0, 0)))

        val missed = data(day(yesterday.minusDays(1), 2000), day(yesterday, 500, hour = 19))
        assertEquals(DRYING, missed.mood(at(23, 59, date = yesterday)))
        assertEquals(FADED, missed.mood(at(0, 1)))
    }

    @Test
    fun `the 3-hour wait is real time in every time zone`() {
        val always = ReminderSettings(startMin = 0, endMin = 24 * 60)
        // A drink at 06:00 UTC: 11:30 in India, 06:00 in London. Both still on 11 March.
        val drank = ZonedDateTime.of(today, LocalTime.of(6, 0), ZoneId.of("UTC"))
        val log = DayLog(
            date = today.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
            water = listOf(WaterEntry(1, drank.toInstant().toEpochMilli(), "water", 900, 900))
        )
        val d = data(day(today.minusDays(1), 2000), log).copy(reminders = always)
        for (zone in listOf(india, london)) {
            assertEquals(zone.id, FINE, d.mood(drank.plusMinutes(179).withZoneSameInstant(zone)))
            assertEquals(zone.id, GRUMPY, d.mood(drank.plusMinutes(180).withZoneSameInstant(zone)))
        }
    }

    @Test
    fun `the day follows the phone's time zone`() {
        // 19:00 UTC is still 11 March in London but already 12 March in India.
        val moment = ZonedDateTime.of(today, LocalTime.of(19, 0), ZoneId.of("UTC"))
        val d = data(day(today.minusDays(1), 2000), day(today, 2000, hour = 18, zone = ZoneId.of("UTC")))
            .copy(reminders = ReminderSettings(startMin = 0, endMin = 24 * 60))
        assertEquals(HAPPY, d.mood(moment.withZoneSameInstant(london)))
        assertEquals("a new day in India, after a good one", FINE, d.mood(moment.withZoneSameInstant(india)))
    }

    // ---- The comeback ----

    @Test
    fun `a drink in a grey mood is a comeback, once a day`() {
        val now = at(10)
        val back = AppData().withComeback(FADED, now)
        assertTrue(back.pendingComeback)
        assertEquals(today.toString(), back.comebackDay)
        val again = back.copy(pendingComeback = false).withComeback(EVAPORATED, now.plusHours(2))
        assertFalse("only once a day", again.pendingComeback)
        assertFalse(AppData().withComeback(THIRSTY, now).pendingComeback)
        assertTrue("a new day can have another", again.withComeback(FADED, now.plusDays(1)).pendingComeback)
    }

    @Test
    fun `logging any drink after days away triggers the comeback`() {
        val zone = ZoneId.systemDefault()
        val realToday = LocalDate.now(zone)
        val away = data(day(realToday.minusDays(4), 2000, zone = zone))
        val now = System.currentTimeMillis()
        val milk = DRINKS.first { it.id == "milk" }
        val first = away.tryLogWater(milk, 200, now, zone = zone).data
        assertTrue(first.pendingComeback)
        val second = first.copy(pendingComeback = false)
            .tryLogWater(milk, 200, now + WaterLimits.DEBOUNCE_MS + 1, zone = zone).data
        assertFalse("celebrated once today", second.pendingComeback)
        assertEquals("back in colour for the rest of the day", THIRSTY, moodFor(first, ZonedDateTime.now(zone)))
    }
}
