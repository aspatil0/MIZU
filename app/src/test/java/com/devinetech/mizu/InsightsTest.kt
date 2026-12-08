package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Pace
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.averageChange
import com.devinetech.mizu.data.bestDay
import com.devinetech.mizu.data.dailyTotals
import com.devinetech.mizu.data.mealTrend
import com.devinetech.mizu.data.monthlyTotals
import com.devinetech.mizu.data.recentDates
import com.devinetech.mizu.data.totalMl
import com.devinetech.mizu.data.heatLevel
import com.devinetech.mizu.data.heatmap
import com.devinetech.mizu.data.hourLabel
import com.devinetech.mizu.data.hourlyMl
import com.devinetech.mizu.data.insight
import com.devinetech.mizu.data.pace
import com.devinetech.mizu.data.summary
import com.devinetech.mizu.data.today
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class InsightsTest {

    private val zone = ZoneId.systemDefault()
    private val today = AppData().today()
    private var nextId = 1L

    private fun at(date: LocalDate, hour: Int, minute: Int = 0) =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    /** A day with drinks of (hour, ml). */
    private fun day(date: LocalDate, vararg drinks: Pair<Int, Int>, goal: Int = 2000) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = goal, kcalGoal = 2000,
        water = drinks.map { (h, ml) -> WaterEntry(nextId++, at(date, h), "water", ml, ml) }
    )

    private fun data(vararg logs: DayLog) = AppData(profile = sampleProfile, days = logs.associateBy { it.date })
    private fun now(hour: Int, minute: Int = 0) = ZonedDateTime.of(today, LocalTime.of(hour, minute), zone)

    @Test
    fun `water is counted by the hour it was drunk`() {
        val hours = day(today, 8 to 250, 8 to 250, 13 to 500).hourlyMl(zone)
        assertEquals(500, hours[8])
        assertEquals(500, hours[13])
        assertEquals(1000, hours.sum())
    }

    @Test
    fun `the pace says when the goal will be reached`() {
        assertEquals(Pace.NotStarted, day(today).pace(now(9)))
        assertEquals(Pace.Done, day(today, 9 to 2000).pace(now(10)))

        // 1,000 ml between 7 AM and noon: another 1,000 ml at that pace takes until 5 PM.
        assertEquals(Pace.OnTrack(1000, LocalTime.of(17, 0)), day(today, 8 to 500, 11 to 500).pace(now(12)))
        // Rounded up to the half hour.
        assertEquals(Pace.OnTrack(1000, LocalTime.of(17, 30)), day(today, 8 to 500, 11 to 500).pace(now(12, 10)))
        // Too slow to finish by evening.
        assertEquals(Pace.Behind(1700), day(today, 19 to 300).pace(now(20)))
    }

    @Test
    fun `heatmap squares show how much of the goal was reached`() {
        val d = data(
            day(today.minusDays(5), 9 to 2000), day(today.minusDays(4), 9 to 500),
            day(today.minusDays(3), 9 to 1000), day(today.minusDays(2), 9 to 1500), day(today.minusDays(1))
        )
        assertNull("before the first log", d.heatLevel(today.minusDays(6)))
        assertEquals(4, d.heatLevel(today.minusDays(5)))
        assertEquals(1, d.heatLevel(today.minusDays(4)))
        assertEquals(2, d.heatLevel(today.minusDays(3)))
        assertEquals(3, d.heatLevel(today.minusDays(2)))
        assertEquals(0, d.heatLevel(today.minusDays(1)))
        assertEquals("no log yet today", 0, d.heatLevel(today))
        assertNull("the future", d.heatLevel(today.plusDays(1)))

        val map = d.heatmap(weeks = 4)
        assertEquals(4, map.size)
        assertTrue(map.all { it.size == 7 && it.first().first.dayOfWeek == DayOfWeek.MONDAY })
        assertTrue("ends with this week", map.last().any { it.first == today })
    }

    @Test
    fun `daily totals include days without a log`() {
        val totals = data(day(today.minusDays(2), 9 to 700), day(today, 9 to 300)).dailyTotals(3)
        assertEquals(listOf(700, 0, 300), totals.map { it.second })
        assertEquals(today, totals.last().first)
    }

    @Test
    fun `an unfinished today doesn't lower the hit rate or the average`() {
        val d = data(
            day(today.minusDays(3), 8 to 1000, 9 to 1000), day(today.minusDays(2), 9 to 2000),
            day(today.minusDays(1), 9 to 1000), day(today, 9 to 300)
        )
        val s = d.summary(7, zone)
        assertEquals(4, s.tracked)
        assertEquals(2, s.goalDays)
        assertEquals(67, s.hitRate) // 2 of the 3 finished days
        assertEquals((2000 + 2000 + 1000) / 3, s.averageMl)
        assertEquals(9, s.bestHour)
        assertEquals(LocalTime.of(8, 45), s.firstDrink) // 8:00, 9:00, 9:00 and 9:00
    }

    @Test
    fun `Stats totals, the best day and months`() {
        val d = data(day(today.minusDays(2), 9 to 700), day(today.minusDays(1), 9 to 1800), day(today, 9 to 300))
        assertEquals(2800, d.totalMl(d.recentDates(7)))
        assertEquals(today.minusDays(1) to 1800, d.bestDay(7))
        assertNull(data().bestDay(7))
        val months = d.monthlyTotals(12)
        assertEquals("only months since the first log", java.time.YearMonth.from(today), months.last().first)
        assertEquals(2800, months.sumOf { it.second })
    }

    @Test
    fun `the daily average is compared with the 30 days before`() {
        val recent = (1L..10L).map { day(today.minusDays(it), 9 to 2200) }
        val before = (31L..40L).map { day(today.minusDays(it), 9 to 2000) }
        assertEquals(10, data(*(recent + before).toTypedArray()).averageChange())
        assertNull("needs a week in each", data(*recent.toTypedArray()).averageChange())
    }

    @Test
    fun `meal trends count only days with meals`() {
        val meal = { id: Long, kcal: Int -> com.devinetech.mizu.data.MealEntry(id, 1, com.devinetech.mizu.data.MealType.LUNCH, "Dal", kcal, 10) }
        val d = data(
            day(today.minusDays(1)).copy(meals = listOf(meal(1, 500), meal(2, 300))),
            day(today.minusDays(2)).copy(meals = listOf(meal(3, 400))),
            day(today.minusDays(3), 9 to 500)
        )
        assertEquals(com.devinetech.mizu.data.MealTrend(2, 600, 15), d.mealTrend(7))
    }

    @Test
    fun `insights need a few days first`() {
        val d = data(day(today.minusDays(1), 9 to 2000), day(today.minusDays(2), 9 to 2000))
        assertEquals("Log water for a few days and your patterns will show up here.", d.insight(now(12)).en())
    }

    @Test
    fun `an afternoon dip is noticed`() {
        val past = (1L..5L).map { day(today.minusDays(it), 9 to 1500, 18 to 500) }
        val text = data(*past.toTypedArray()).insight(now(8)).en()
        assertEquals("You drink 67 % less after 3 PM than before it. An afternoon glass would even it out.", text)
    }

    @Test
    fun `today is compared with the usual pace`() {
        val past = (1L..5L).map { day(today.minusDays(it), 9 to 500, 18 to 1500) }
        val text = data(*past.toTypedArray(), day(today, 9 to 600, 11 to 400)).insight(now(12)).en()
        assertEquals("You're 100 % ahead of your usual pace for this time of day.", text)
    }

    @Test
    fun `otherwise the strongest hour is named`() {
        val past = (1L..5L).map { day(today.minusDays(it), 9 to 1000, 16 to 1000) }
        assertEquals("Your strongest hour is 9 AM: 50 % of your water.", data(*past.toTypedArray()).insight(now(8)).en())
        assertEquals(listOf("12 AM", "9 AM", "12 PM", "8 PM"), listOf(0, 9, 12, 20).map(::hourLabel))
    }
}
