package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.CalendarMode
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.DayState
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.calendarDays
import com.devinetech.mizu.data.calendarMonth
import com.devinetech.mizu.data.calendarWeek
import com.devinetech.mizu.data.leadingBlanks
import com.devinetech.mizu.data.monthSummary
import com.devinetech.mizu.data.quoteIndex
import com.devinetech.mizu.data.today
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StreakCalendarTest {

    private val today = AppData().today()
    private var id = 1L

    /** A day with [ml] of a 2,000 ml goal and these meals. */
    private fun day(date: LocalDate, ml: Int, vararg meals: MealType) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
        water = if (ml > 0) listOf(WaterEntry(id++, 1, "water", ml, ml)) else emptyList(),
        meals = meals.map { MealEntry(id++, 1, it, "Dal", 200, 8) }
    )

    private fun data(vararg logs: DayLog) = AppData(profile = sampleProfile, days = logs.associateBy { it.date })
    private fun back(n: Long) = today.minusDays(n)

    @Test
    fun `each day is complete, partial, missed or still to come, and today is marked`() {
        val d = data(day(back(3), 2000), day(back(2), 1200), day(back(1), 300), day(today, 0))
        val days = d.calendarDays((3L downTo -1L).map { back(it) }, CalendarMode.WATER)
        assertEquals(
            listOf(DayState.COMPLETE, DayState.PARTIAL, DayState.MISSED, DayState.MISSED, DayState.FUTURE),
            days.map { it.state }
        )
        assertEquals(0.6f, days[1].level, 0.001f)
        assertEquals(listOf(false, false, false, true, false), days.map { it.isToday })
    }

    @Test
    fun `complete days in a row make a chain, and a missed day breaks it`() {
        val d = data(
            day(back(6), 2000), day(back(5), 2000), day(back(4), 2000),
            day(back(3), 100), day(back(2), 2000), day(back(1), 2000)
        )
        val days = d.calendarDays((6L downTo 1L).map { back(it) }, CalendarMode.WATER)
        assertEquals(listOf(3, 3, 3, 0, 2, 2), days.map { it.run })
        assertEquals(listOf(0, 1, 2, 0, 0, 1), days.map { it.runIndex })
    }

    @Test
    fun `a meal day needs breakfast, lunch and dinner, and Both needs water too`() {
        val bld = arrayOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
        val d = data(day(back(2), 2000, *bld), day(back(1), 500, *bld, MealType.SNACKS), day(today, 2000, MealType.LUNCH))
        fun states(mode: CalendarMode) = d.calendarDays(listOf(back(2), back(1), today), mode).map { it.state }
        assertEquals(listOf(DayState.COMPLETE, DayState.MISSED, DayState.COMPLETE), states(CalendarMode.WATER))
        assertEquals(listOf(DayState.COMPLETE, DayState.COMPLETE, DayState.MISSED), states(CalendarMode.MEALS))
        assertEquals(listOf(DayState.COMPLETE, DayState.MISSED, DayState.MISSED), states(CalendarMode.BOTH))
    }

    @Test
    fun `the month grid starts on a Monday, and a week runs Monday to Sunday`() {
        assertEquals(0, YearMonth.of(2026, 6).leadingBlanks()) // 1 June 2026 is a Monday
        assertEquals(6, YearMonth.of(2026, 11).leadingBlanks()) // 1 November 2026 is a Sunday
        val week = data().calendarWeek(today, CalendarMode.WATER)
        assertEquals(7, week.size)
        assertEquals(DayOfWeek.MONDAY, week.first().date.dayOfWeek)
        assertTrue(week.any { it.isToday })
        assertEquals(YearMonth.from(today).lengthOfMonth(), data().calendarMonth(YearMonth.from(today), CalendarMode.WATER).size)
    }

    @Test
    fun `the month's completion counts days from the first log up to today`() {
        val month = YearMonth.from(today)
        assertNull(data().monthSummary(month, CalendarMode.WATER).percent)
        val start = month.atDay(1)
        val logged = (0L..minOf(3L, today.dayOfMonth - 1L)).map { start.plusDays(it) }
        val d = data(*logged.mapIndexed { i, date -> day(date, if (i % 2 == 0) 2000 else 100) }.toTypedArray())
        val s = d.monthSummary(month, CalendarMode.WATER)
        assertEquals(today.dayOfMonth, s.counted)
        assertEquals((logged.size + 1) / 2, s.complete)
    }

    @Test
    fun `the quote changes each day and goes round the list`() {
        val quotes = ApplicationProvider.getApplicationContext<Application>().resources.getStringArray(R.array.discipline_quotes)
        assertEquals(30, quotes.size)
        assertEquals("no repeats", 30, quotes.toSet().size)
        val jan1 = LocalDate.of(2027, 1, 1)
        assertEquals(0, quoteIndex(jan1, quotes.size))
        assertEquals(1, quoteIndex(jan1.plusDays(1), quotes.size))
        assertEquals(0, quoteIndex(jan1.plusDays(30), quotes.size))
        assertFalse("never a famous person's line", quotes.any { "—" in it || " - " in it })
    }

    @Test
    fun `the quotes setting is on by default and backed up with the other settings`() {
        assertTrue(AppData().showQuotes)
        val off = AppData(profile = sampleProfile, showQuotes = false)
        val settings = off.toCloudState(0)["settings"] as Map<*, *>
        assertEquals(false, settings["showQuotes"])
        val restored = AppData(profile = sampleProfile).mergedWithCloud(mapOf("settings" to settings, "settingsAt" to 5L), preferCloud = true)
        assertFalse(restored.showQuotes)
    }
}
