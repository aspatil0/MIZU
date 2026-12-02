package com.devinetech.mizu.data

import com.devinetech.mizu.R
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.max

/*
 * The only place streaks are worked out. The flame, week dots, History ticks, Discipline score,
 * ranks, points and reminders all use these functions and DayLog.isDone, so they always agree.
 *
 * The rule: a day counts once its water goal is reached. Meals don't affect the streak.
 *
 * `today` is a parameter so tests can use any date. The app always uses the default.
 */

/** True if [date]'s water goal was reached. */
fun AppData.isDayDone(date: LocalDate): Boolean = days[date.toString()]?.isDone == true

/** How many days in a row, ending on and including [date], are done. 0 if [date] isn't. */
fun AppData.streakEndingOn(date: LocalDate): Int {
    var day = date
    var count = 0
    while (isDayDone(day)) {
        count++
        day = day.minusDays(1)
    }
    return count
}

/**
 * @property days the streak to show. It goes up as soon as today's goal is reached. Until then
 * it's yesterday's streak, so it only drops to 0 once a whole day has been missed.
 */
data class Streak(val days: Int, val doneToday: Boolean) {

    /** There's a streak, but today still has to be finished to keep it. */
    val needsToday: Boolean get() = days > 0 && !doneToday

    val hint: Txt
        get() = when {
            doneToday && days == 1 -> Txt(R.string.hint_day1)
            doneToday -> Txt(R.string.hint_done, days)
            days > 0 -> Txt(R.string.hint_keep)
            else -> Txt(R.string.hint_start)
        }
}

fun AppData.streak(today: LocalDate = today()): Streak {
    val doneToday = isDayDone(today)
    return Streak(streakEndingOn(if (doneToday) today else today.minusDays(1)), doneToday)
}

/** The longest streak up to [today]. */
fun AppData.bestStreak(today: LocalDate = today()): Int {
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    days.values
        .filter { it.isDone }
        .map { LocalDate.parse(it.date) }
        .filter { it <= today } // the date-jump tool can leave days in the future
        .sorted()
        .forEach { day ->
            run = if (previous?.plusDays(1) == day) run + 1 else 1
            best = max(best, run)
            previous = day
        }
    return best
}

/** One of the seven markers for this week. */
data class WeekDay(val date: LocalDate, val done: Boolean, val isToday: Boolean, val isFuture: Boolean)

/** The week that contains [today], from Monday to Sunday. */
fun AppData.week(today: LocalDate = today()): List<WeekDay> {
    val monday = today.with(DayOfWeek.MONDAY)
    return (0L..6L).map {
        val date = monday.plusDays(it)
        // A future day is never shown as done, even if the date-jump tool was used.
        WeekDay(date, done = date <= today && isDayDone(date), isToday = date == today, isFuture = date > today)
    }
}
