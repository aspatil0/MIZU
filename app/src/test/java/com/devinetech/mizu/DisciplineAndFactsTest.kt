package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Facts
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.disciplineOn
import com.devinetech.mizu.data.disciplineTrend
import com.devinetech.mizu.data.today
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class DisciplineAndFactsTest {

    private val zone = ZoneOffset.UTC
    private val today: LocalDate = AppData().today()
    private val lateEvening: LocalTime = LocalTime.of(23, 30)
    private val earlyMorning: LocalTime = LocalTime.of(6, 0)

    private fun at(date: LocalDate, h: Int, m: Int = 0) =
        date.atTime(h, m).toInstant(zone).toEpochMilli()

    /** A complete day: the full water goal, and three meals, each [lateBy] hours after its time. */
    private fun fullDay(date: LocalDate, lateBy: Int = 0): DayLog {
        fun meal(type: MealType, h: Int, m: Int) =
            MealEntry(type.ordinal.toLong(), at(date, h + lateBy, m), type, "Dal", 180, 9)
        return DayLog(
            date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
            water = listOf(WaterEntry(1, at(date, 10), "water", 2000, 2000)),
            meals = listOf(
                meal(MealType.BREAKFAST, 8, 30), meal(MealType.LUNCH, 13, 0), meal(MealType.DINNER, 19, 30)
            )
        )
    }

    private fun dataOf(vararg logs: DayLog) =
        AppData(profile = sampleProfile, days = logs.associateBy { it.date })

    private fun week(lateBy: Int = 0) =
        dataOf(*(0L..6L).map { fullDay(today.minusDays(it), lateBy) }.toTypedArray())

    @Test
    fun `no logs means no score`() {
        assertNull(AppData().disciplineOn(today, lateEvening, zone))
        assertTrue(AppData().disciplineTrend(lateEvening, zone).isEmpty())
    }

    @Test
    fun `a perfect week scores 100`() {
        assertEquals(100, week().disciplineOn(today, lateEvening, zone)!!.score)
    }

    @Test
    fun `late meals lose only the meal points`() {
        val d = week(lateBy = 3).disciplineOn(today, lateEvening, zone)!!
        assertEquals(0f, d.mealsOnTime!!, 0.001f)
        assertEquals(1f, d.consistency, 0.001f)
        assertEquals(70, d.score)
    }

    @Test
    fun `a meal up to 90 minutes away is on time`() {
        val meal = MealEntry(1, at(today, 14, 30), MealType.LUNCH, "Dal", 180, 9)
        val log = fullDay(today)
        val edge = dataOf(log.copy(meals = listOf(meal)))
        assertEquals(1 / 3f, edge.disciplineOn(today, lateEvening, zone)!!.mealsOnTime!!, 0.001f)
        val after = dataOf(log.copy(meals = listOf(meal.copy(time = at(today, 14, 31)))))
        assertEquals(0f, after.disciplineOn(today, lateEvening, zone)!!.mealsOnTime!!, 0.001f)
    }

    @Test
    fun `an empty early morning does not lower the score`() {
        val lastWeek = dataOf(*(1L..7L).map { fullDay(today.minusDays(it)) }.toTypedArray())
        assertEquals(100, lastWeek.disciplineOn(today, earlyMorning, zone)!!.score)
    }

    @Test
    fun `a brand new user is judged only on what could have happened`() {
        val log = fullDay(today).copy(meals = emptyList())
        val d = dataOf(log).disciplineOn(today, earlyMorning, zone)!!
        assertEquals(1f, d.consistency, 0.001f)
        assertNull(d.mealsOnTime)
        assertTrue(d.score in 1..100)
    }

    @Test
    fun `a skipped day lowers the score`() {
        val gap = dataOf(*listOf(0L, 1L, 3L, 4L, 5L, 6L).map { fullDay(today.minusDays(it)) }.toTypedArray())
        val d = gap.disciplineOn(today, lateEvening, zone)!!
        assertTrue(d.consistency < 1f)
        assertEquals(2 / 7f, d.streak, 0.001f)
        assertTrue(d.score in 1..99)
    }

    @Test
    fun `the trend ends on today's score and skips days before the first log`() {
        val data = dataOf(*(0L..2L).map { fullDay(today.minusDays(it)) }.toTypedArray())
        val trend = data.disciplineTrend(lateEvening, zone)
        assertEquals(3, trend.size)
        assertEquals(today, trend.last().date)
        assertEquals(data.disciplineOn(today, lateEvening, zone), trend.last())
        assertTrue(trend.all { it.score in 0..100 })
        assertNotNull(trend.first())
    }

    // ---- Facts ----

    @Test
    fun `there are 60 unique facts of each kind`() {
        assertEquals(60, Facts.water.size)
        assertEquals(60, Facts.eating.size)
        assertEquals(120, Facts.all.toSet().size)
    }

    @Test
    fun `facts are short and never mention weight, calories, diets or cures`() {
        val banned = Regex("\\b(calorie|kcal|diet|fat loss|slim|lose weight|obes|cure|disease|detox|toxin)", RegexOption.IGNORE_CASE)
        Facts.all.forEach {
            assertTrue("too long: $it", it.length <= 130)
            assertFalse("off-limits: $it", banned.containsMatchIn(it))
        }
    }

    @Test
    fun `every fact gets its day before any repeats`() {
        val start = today.toEpochDay()
        val seen = (0 until Facts.all.size).map { Facts.indexForDay(start + it) }
        assertEquals(Facts.all.size, seen.toSet().size)
    }
}
