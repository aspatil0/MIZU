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
 * Premium's streak freeze: one a week (Monday to Sunday), used by itself on a missed day between
 * goal days, so the streak carries on. A frozen day doesn't count as a day of the streak, and it
 * gives nothing else (no coin, plant or legend). Freezes only apply from the day Premium started
 * here ([AppData.freezeSince]), so buying Premium never rewrites older streaks. Nothing about
 * them is saved: they're worked out again each time, like everything else here.
 *
 * `today` is a parameter so tests can use any date. The app always uses the default.
 */

/** True if [date]'s water goal was reached. */
fun AppData.isDayDone(date: LocalDate): Boolean = days[date.toString()]?.isDone == true

/**
 * The days a streak freeze kept, up to [today]: a missed day after a goal day, followed by a goal
 * day (or by today, which can still be reached), at most one a week, from [AppData.freezeSince].
 */
fun AppData.frozenDays(today: LocalDate = today()): Set<LocalDate> {
    if (!premium.streakFreezes) return emptySet()
    val since = freezeSince?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return emptySet()
    val frozen = mutableSetOf<LocalDate>()
    val weeks = mutableSetOf<LocalDate>()
    var day = since
    while (day < today) {
        val next = day.plusDays(1)
        if (!isDayDone(day) && isDayDone(day.minusDays(1)) && (next == today || isDayDone(next))) {
            if (weeks.add(day.with(DayOfWeek.MONDAY))) frozen += day
        }
        day = next
    }
    return frozen
}

/**
 * How many days in a row, ending on and including [date], are done. A frozen day in between (or
 * [date] itself, frozen) keeps the run going without counting. 0 if [date] is neither.
 */
fun AppData.streakEndingOn(date: LocalDate, frozen: Set<LocalDate> = frozenDays()): Int {
    var day = date
    var count = 0
    while (isDayDone(day) || day in frozen) {
        if (isDayDone(day)) count++
        day = day.minusDays(1)
    }
    return count
}

/**
 * @property days the streak to show. It goes up as soon as today's goal is reached. Until then
 * it's yesterday's streak, so it only drops to 0 once a whole day has been missed.
 */
data class Streak(val days: Int, val doneToday: Boolean, val frozeYesterday: Boolean = false) {

    /** There's a streak, but today still has to be finished to keep it. */
    val needsToday: Boolean get() = days > 0 && !doneToday

    val hint: Txt
        get() = when {
            doneToday && days == 1 -> Txt(R.string.hint_day1)
            doneToday -> Txt(R.string.hint_done, days)
            frozeYesterday && days > 0 -> Txt(R.string.hint_frozen)
            days > 0 -> Txt(R.string.hint_keep)
            else -> Txt(R.string.hint_start)
        }
}

fun AppData.streak(today: LocalDate = today()): Streak {
    val doneToday = isDayDone(today)
    val frozen = frozenDays(today)
    val yesterday = today.minusDays(1)
    return Streak(streakEndingOn(if (doneToday) today else yesterday, frozen), doneToday, frozeYesterday = yesterday in frozen)
}

/** The longest streak up to [today] (a frozen day joins two runs). */
fun AppData.bestStreak(today: LocalDate = today()): Int {
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    val frozen = frozenDays(today)
    days.values
        .filter { it.isDone }
        .map { LocalDate.parse(it.date) }
        .filter { it <= today } // the date-jump tool can leave days in the future
        .sorted()
        .forEach { day ->
            val prev = previous
            // Back to back, or with one frozen day between.
            val joined = prev != null && (prev.plusDays(1) == day || (prev.plusDays(2) == day && prev.plusDays(1) in frozen))
            run = if (joined) run + 1 else 1
            best = max(best, run)
            previous = day
        }
    return best
}

/** One of the seven markers for this week. [frozen]: a streak freeze kept it. */
data class WeekDay(val date: LocalDate, val done: Boolean, val isToday: Boolean, val isFuture: Boolean, val frozen: Boolean = false)

/** The week that contains [today], from Monday to Sunday. */
fun AppData.week(today: LocalDate = today()): List<WeekDay> {
    val monday = today.with(DayOfWeek.MONDAY)
    val frozen = frozenDays(today)
    return (0L..6L).map {
        val date = monday.plusDays(it)
        // A future day is never shown as done, even if the date-jump tool was used.
        WeekDay(date, done = date <= today && isDayDone(date), isToday = date == today, isFuture = date > today, frozen = date in frozen)
    }
}

/** Streak freezes start counting today, the first time Premium is seen here. Never moves later. */
fun AppData.withFreezeStart(): AppData =
    if (!premium.streakFreezes || freezeSince != null || profile == null) this else copy(freezeSince = todayKey())
