package com.devinetech.mizu.data

import java.time.LocalDate
import java.time.YearMonth

/*
 * The Streak Calendar's rules, shared by both styles. The streak itself is still the water
 * streak (DayLog.isDone and Streaks.kt): the Water / Meals / Both switch only changes which days
 * the calendar colours as complete.
 */

/** What the calendar counts as a complete day. */
enum class CalendarMode { WATER, MEALS, BOTH }

/** A day on the calendar. Today is a flag on top of these. */
enum class DayState { COMPLETE, PARTIAL, MISSED, FUTURE }

/**
 * One day on the calendar.
 *
 * @property level how much of the day's goal was done, 0 to 1 (for a half-filled bubble).
 * @property run how many complete days in a row this day is part of (in the days shown), 0 if
 *   it isn't complete.
 * @property runIndex where it sits in that run, from 0 (the first day).
 */
data class CalendarDay(
    val date: LocalDate,
    val state: DayState,
    val isToday: Boolean,
    val level: Float,
    val run: Int = 0,
    val runIndex: Int = 0
)

private val MAIN_MEALS = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)

/** Breakfast, lunch and dinner are logged. Snacks are optional, and calories never count. */
val DayLog.mealsComplete: Boolean get() = MAIN_MEALS.all { type -> meals.any { it.type == type } }

/** How many of the three main meals are logged, 0 to 1. */
val DayLog.mealShare: Float get() = MAIN_MEALS.count { type -> meals.any { it.type == type } } / MAIN_MEALS.size.toFloat()

/** How much of [date]'s goal was done in [mode], 0 to 1. */
fun AppData.calendarLevel(date: LocalDate, mode: CalendarMode): Float {
    val log = days[date.toString()] ?: return 0f
    return when (mode) {
        CalendarMode.WATER -> if (log.isDone) 1f else log.waterProgress.coerceIn(0f, 1f)
        CalendarMode.MEALS -> log.mealShare
        CalendarMode.BOTH -> minOf(if (log.isDone) 1f else log.waterProgress.coerceIn(0f, 1f), log.mealShare)
    }
}

/** Whether [date] counts as complete in [mode]. Water is exactly the streak's own rule. */
fun AppData.dayComplete(date: LocalDate, mode: CalendarMode): Boolean {
    val log = days[date.toString()] ?: return false
    return when (mode) {
        CalendarMode.WATER -> log.isDone
        CalendarMode.MEALS -> log.mealsComplete
        CalendarMode.BOTH -> log.isDone && log.mealsComplete
    }
}

/**
 * The calendar for [dates] (in order, one day apart), with the runs of complete days worked out
 * across them: a missed, partial or future day breaks a run.
 */
fun AppData.calendarDays(dates: List<LocalDate>, mode: CalendarMode): List<CalendarDay> {
    val today = today()
    val plain = dates.map { date ->
        val level = calendarLevel(date, mode)
        val state = when {
            date > today -> DayState.FUTURE
            dayComplete(date, mode) -> DayState.COMPLETE
            level >= 0.5f -> DayState.PARTIAL
            else -> DayState.MISSED
        }
        CalendarDay(date, state, date == today, if (state == DayState.FUTURE) 0f else level)
    }
    val result = plain.toMutableList()
    var i = 0
    while (i < plain.size) {
        if (plain[i].state != DayState.COMPLETE) {
            i++
            continue
        }
        var end = i
        while (end + 1 < plain.size && plain[end + 1].state == DayState.COMPLETE) end++
        val length = end - i + 1
        for (k in i..end) result[k] = plain[k].copy(run = length, runIndex = k - i)
        i = end + 1
    }
    return result
}

/** Every day of [month], first to last. */
fun AppData.calendarMonth(month: YearMonth, mode: CalendarMode): List<CalendarDay> =
    calendarDays((1..month.lengthOfMonth()).map { month.atDay(it) }, mode)

/** Monday to Sunday of the week [date] is in. */
fun AppData.calendarWeek(date: LocalDate, mode: CalendarMode): List<CalendarDay> {
    val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
    return calendarDays((0L until 7L).map { monday.plusDays(it) }, mode)
}

/** Empty cells before the 1st, so the month's grid starts on a Monday. */
fun YearMonth.leadingBlanks(): Int = atDay(1).dayOfWeek.value - 1

/**
 * How [month] went: complete days out of the days that count (from the first log, up to today).
 * [percent] is null if none counts yet.
 */
data class MonthSummary(val complete: Int, val counted: Int) {
    val percent: Int? get() = if (counted == 0) null else complete * 100 / counted
}

fun AppData.monthSummary(month: YearMonth, mode: CalendarMode): MonthSummary {
    val today = today()
    val first = firstLoggedDay() ?: return MonthSummary(0, 0)
    val counted = (1..month.lengthOfMonth()).map { month.atDay(it) }.filter { it in first..today }
    return MonthSummary(counted.count { dayComplete(it, mode) }, counted.size)
}

/** Today's discipline quote: the same all day, in turn through the list by day of the year. */
fun quoteIndex(date: LocalDate, count: Int): Int = if (count <= 0) 0 else (date.dayOfYear - 1) % count
