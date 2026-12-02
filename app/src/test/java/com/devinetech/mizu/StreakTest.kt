package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.Streak
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.disciplineOn
import com.devinetech.mizu.data.isDayDone
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.points
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.week
import com.devinetech.mizu.data.withProfile
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StreakTest {

    private val water = DRINKS.first()

    /** Wednesday. */
    private val today: LocalDate = LocalDate.of(2026, 3, 11)

    private fun day(date: LocalDate, ml: Int, meals: Int = 0, goal: Int = 2000) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = goal, kcalGoal = 2000,
        water = if (ml > 0) listOf(WaterEntry(1, 1, "water", ml, ml)) else emptyList(),
        meals = List(meals) { MealEntry(it.toLong(), 1, MealType.LUNCH, "Dal", 180, 9) }
    )

    private fun data(vararg logs: DayLog) =
        AppData(profile = sampleProfile, days = logs.associateBy { it.date })

    /** Reached the goal on each of these days, counted back from [from]. */
    private fun doneDaysAgo(vararg ago: Long, from: LocalDate = today) =
        data(*ago.map { day(from.minusDays(it), 2000) }.toTypedArray())

    // ---- The reported bug ----

    @Test
    fun `two days of reaching the water goal with no meals is a 2-day streak`() {
        val d = data(day(today.minusDays(1), 2000, meals = 0), day(today, 2000, meals = 0))
        assertEquals(Streak(2, doneToday = true), d.streak(today))
    }

    @Test
    fun `meals alone don't make a streak day`() {
        assertEquals(0, data(day(today, 500, meals = 4)).streak(today).days)
    }

    // ---- Counting ----

    @Test
    fun `consecutive days add up`() {
        assertEquals(1, doneDaysAgo(0).streak(today).days)
        assertEquals(3, doneDaysAgo(0, 1, 2).streak(today).days)
        assertEquals(10, doneDaysAgo(*LongArray(10) { it.toLong() }).streak(today).days)
    }

    @Test
    fun `a missed day starts again, whether it's empty or below the goal`() {
        assertEquals(2, doneDaysAgo(0, 1, 3, 4, 5).streak(today).days)
        val below = data(day(today, 2000), day(today.minusDays(1), 1999), day(today.minusDays(2), 2000))
        assertEquals(1, below.streak(today).days)
    }

    @Test
    fun `while today is in progress, yesterday's streak shows with a hint`() {
        val notStarted = doneDaysAgo(1, 2).streak(today)
        assertEquals(Streak(2, doneToday = false), notStarted)
        assertTrue(notStarted.needsToday)
        assertTrue(notStarted.hint.en().startsWith("Keep it alive today"))

        val partWay = data(day(today, 900), day(today.minusDays(1), 2000), day(today.minusDays(2), 2000))
        assertEquals(Streak(2, doneToday = false), partWay.streak(today))
    }

    @Test
    fun `it resets to 0 only after a whole day is missed`() {
        val d = doneDaysAgo(0, 1, 2)
        assertEquals("that evening", 3, d.streak(today).days)
        assertEquals("all of the next day", 3, d.streak(today.plusDays(1)).days)
        assertEquals("the day after that", 0, d.streak(today.plusDays(2)).days)
        assertFalse(d.streak(today.plusDays(2)).needsToday)
    }

    @Test
    fun `a new user has no streak`() {
        assertEquals(Streak(0, doneToday = false), AppData().streak(today))
        assertEquals(0, AppData().bestStreak(today))
    }

    // ---- Dates ----

    @Test
    fun `streaks cross months, years and leap days`() {
        assertEquals(4, doneDaysAgo(0, 1, 2, 3, from = LocalDate.of(2026, 3, 2)).streak(LocalDate.of(2026, 3, 2)).days)
        assertEquals(3, doneDaysAgo(0, 1, 2, from = LocalDate.of(2027, 1, 1)).streak(LocalDate.of(2027, 1, 1)).days)
        val afterLeapDay = LocalDate.of(2028, 3, 1)
        assertEquals(3, doneDaysAgo(0, 1, 2, from = afterLeapDay).streak(afterLeapDay).days)
        // 29 February 2028 exists, so skipping it breaks the streak.
        assertEquals(1, doneDaysAgo(0, 2, 3, from = afterLeapDay).streak(afterLeapDay).days)
    }

    @Test
    fun `the best streak survives a break and ignores days in the future`() {
        val d = doneDaysAgo(0, 1, 5, 6, 7, 8)
        assertEquals(2, d.streak(today).days)
        assertEquals(4, d.bestStreak(today))
        val jumped = doneDaysAgo(0, 1, 2, 3, 4, from = today.plusDays(4))
        assertEquals(1, jumped.bestStreak(today))
    }

    // ---- During the day, using the real actions ----

    private val start = AppData(profile = sampleProfile).withToday()
    private val goal = start.todayLog()!!.waterGoalMl

    /** Adds [n] finished days right before the real today. */
    private fun AppData.afterDoneDays(n: Long) =
        copy(days = days + (1..n).map { day(this.today().minusDays(it), 2000) }.associateBy { it.date })

    @Test
    fun `the streak goes up the moment today's goal is reached`() {
        val morning = start.afterDoneDays(2).logWater(water, goal - 250)
        assertEquals(Streak(2, doneToday = false), morning.streak())
        val evening = morning.logWater(water, 250)
        assertEquals(Streak(3, doneToday = true), evening.streak())
        assertEquals("extra water doesn't add another day", 3, evening.logWater(water, 500).streak().days)
        assertEquals("and it's still there after saving", evening.streak(),
            MizuJson.decodeOrNull(MizuJson.encode(evening))!!.streak())
    }

    @Test
    fun `undoing below the goal takes today back out of the streak`() {
        val done = start.afterDoneDays(2).logWater(water, goal - 250).logWater(water, 250)
        assertEquals(Streak(2, doneToday = false), done.undoWater().streak())
    }

    private val heavier = sampleProfile.copy(weightKg = 90f)
    private val lighter = sampleProfile.copy(weightKg = 40f)

    @Test
    fun `raising the goal after reaching it can't undo today`() {
        assertTrue(Targets.waterMl(heavier) > goal)
        val d = start.afterDoneDays(2).logWater(water, goal).withProfile(heavier)
        assertEquals(Streak(3, doneToday = true), d.streak())
        assertEquals("today keeps its goal", goal, d.todayLog()!!.waterGoalMl)
        val tomorrow = d.copy(dayOffset = 1).withToday()
        assertEquals("the new goal starts tomorrow", Targets.waterMl(heavier), tomorrow.todayLog()!!.waterGoalMl)
    }

    @Test
    fun `raising the goal before reaching it means drinking more`() {
        val d = start.logWater(water, goal - 100).withProfile(heavier).logWater(water, 100)
        assertFalse(d.streak().doneToday)
    }

    @Test
    fun `lowering the goal below what was drunk finishes today straight away`() {
        val lower = Targets.waterMl(lighter)
        assertTrue(lower < goal)
        val d = start.afterDoneDays(1).logWater(water, lower).withProfile(lighter)
        assertEquals(Streak(2, doneToday = true), d.streak())
        assertTrue("the buddy joins too", "mizu" in d.collected)
    }

    @Test
    fun `an older save whose goal was raised later keeps its finished day`() {
        val old = day(today, 2000, goal = 3000).copy(goalReachedAt = 1L)
        assertTrue(old.isDone)
        assertEquals(1, data(old).streak(today).days)
    }

    // ---- Everything agrees ----

    @Test
    fun `the week runs from Monday to Sunday and matches the streak`() {
        val week = doneDaysAgo(0, 1, 9).streakWeek()
        assertEquals(DayOfWeek.entries.toList(), week.map { it.date.dayOfWeek })
        assertEquals(listOf(false, true, true, false, false, false, false), week.map { it.done })
        assertEquals(2, week.indexOfFirst { it.isToday })
        assertEquals(4, week.count { it.isFuture })
    }

    private fun AppData.streakWeek() = week(today)

    @Test
    fun `days in the future are never shown as done`() {
        assertTrue(doneDaysAgo(0, from = today.plusDays(1)).week(today).none { it.done })
    }

    @Test
    fun `the streak, History ticks, week dots, points and Discipline score agree`() {
        val d = start.afterDoneDays(3).logWater(water, goal)
        val streak = d.streak().days
        assertEquals(4, streak)
        assertEquals(streak, d.bestStreak())
        assertEquals("History ticks", streak, d.days.values.count { it.isDone })
        assertTrue("week dot", d.week().single { it.isToday }.done)
        assertTrue(d.isDayDone(d.today()))
        assertEquals("Discipline", streak / 7f, d.disciplineOn(d.today())!!.streak, 0.001f)
        assertEquals("points are doubled", 20, d.todayLog()!!.points())
    }
}
