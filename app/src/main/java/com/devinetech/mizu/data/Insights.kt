package com.devinetech.mizu.data

import com.devinetech.mizu.R
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

/*
 * The numbers behind Focus's Home and Insights: intake by hour, today's pace, daily totals, the
 * consistency heatmap and one insight a day. Everything is worked out from the day history,
 * never stored, and counts the water in each drink (hydrationMl), as the goal does.
 *
 * The wording stays neutral: it describes patterns and never judges anyone.
 */

private fun local(millis: Long, zone: ZoneId) = Instant.ofEpochMilli(millis).atZone(zone)

/** Water by hour of the day, 0 to 23. A drink logged after midnight for yesterday's log counts at its own hour. */
fun DayLog.hourlyMl(zone: ZoneId = ZoneId.systemDefault()): IntArray {
    val hours = IntArray(24)
    for (w in water) hours[local(w.time, zone).hour] += w.hydrationMl
    return hours
}

/** Water logged on this day before [minute] (minutes after midnight). */
private fun DayLog.mlBefore(minute: Int, zone: ZoneId): Int = water.sumOf { w ->
    val t = local(w.time, zone)
    if (t.toLocalDate().toString() == date && t.hour * 60 + t.minute < minute) w.hydrationMl else 0
}

// ---------- Today's pace ----------

/** How today is going. [finishAt] is when the goal will be reached at today's pace so far. */
sealed interface Pace {
    data object Done : Pace
    data object NotStarted : Pace
    data class OnTrack(val leftMl: Int, val finishAt: LocalTime) : Pace
    data class Behind(val leftMl: Int) : Pace
}

/** When the day starts for working out a pace, unless the first drink was earlier. */
private val DAY_START: LocalTime = LocalTime.of(7, 0)

/** A pace that would finish after this isn't "on track". */
private val LATEST_FINISH: LocalTime = LocalTime.of(22, 30)

/**
 * Today's pace: the water so far, spread over the time since the day started, carried on until
 * the goal. Finishing times are rounded up to the half hour, so they never sound more exact
 * than they are.
 */
fun DayLog.pace(now: ZonedDateTime): Pace {
    val left = waterGoalMl - hydrationMl
    if (isDone || left <= 0) return Pace.Done
    if (hydrationMl <= 0) return Pace.NotStarted
    val zone = now.zone
    val first = water.minOf { it.time }.let { local(it, zone).toLocalTime() }
    val start = now.toLocalDate().atTime(minOf(first, DAY_START)).atZone(zone)
    // At least an hour, so one early glass doesn't promise an impossible pace.
    val minutes = Duration.between(start, now).toMinutes().coerceAtLeast(60)
    val perMinute = hydrationMl.toDouble() / minutes
    val finish = now.toLocalTime().toSecondOfDay() / 60.0 + left / perMinute
    if (finish > LATEST_FINISH.toSecondOfDay() / 60.0) return Pace.Behind(left)
    val halfHours = ceil(finish / 30.0).toInt()
    return Pace.OnTrack(left, LocalTime.of(halfHours / 2 % 24, halfHours % 2 * 30))
}

// ---------- Days ----------

/** The days to count, oldest first: the last [count] days up to today, but none before the first log. */
fun AppData.recentDates(count: Int): List<LocalDate> {
    val today = today()
    val first = firstLoggedDay() ?: today
    return (count - 1 downTo 0).map { today.minusDays(it.toLong()) }.filter { it >= first }
}

/** The water drunk on each of the last [count] days, oldest first, with 0 for days without a log. */
fun AppData.dailyTotals(count: Int): List<Pair<LocalDate, Int>> =
    (count - 1 downTo 0).map { back ->
        val date = today().minusDays(back.toLong())
        date to (days[date.toString()]?.hydrationMl ?: 0)
    }

/**
 * One square of the consistency heatmap: null before the first log and in the future, 0 for
 * nothing, 1 to 3 for part of the goal, and 4 for a goal reached.
 */
fun AppData.heatLevel(date: LocalDate): Int? {
    val first = firstLoggedDay() ?: return null
    if (date < first || date > today()) return null
    val log = days[date.toString()] ?: return 0
    if (log.isDone) return 4
    val share = if (log.waterGoalMl > 0) log.hydrationMl / log.waterGoalMl.toFloat() else 0f
    return when {
        share <= 0f -> 0
        share < 0.34f -> 1
        share < 0.67f -> 2
        else -> 3
    }
}

/**
 * The heatmap: [weeks] columns of seven days, Monday at the top, ending with the current week.
 * Each square is a date with its [heatLevel].
 */
fun AppData.heatmap(weeks: Int): List<List<Pair<LocalDate, Int?>>> {
    val today = today()
    val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    return (weeks - 1 downTo 0).map { back ->
        val start = monday.minusWeeks(back.toLong())
        (0L until 7L).map { start.plusDays(it).let { d -> d to heatLevel(d) } }
    }
}

// ---------- Pro's Stats ----------

/** Water over [dates] in all, from the day logs. */
fun AppData.totalMl(dates: List<LocalDate>): Int = dates.sumOf { days[it.toString()]?.hydrationMl ?: 0 }

/** The day with the most water in the last [count] days, or null if none has any. */
fun AppData.bestDay(count: Int): Pair<LocalDate, Int>? =
    dailyTotals(count).filter { it.second > 0 }.maxByOrNull { it.second }

/**
 * Water in each of the last [count] calendar months, oldest first, ending with this one. Months
 * before the first log are left out.
 */
fun AppData.monthlyTotals(count: Int): List<Pair<YearMonth, Int>> {
    val first = firstLoggedDay() ?: return emptyList()
    val now = YearMonth.from(today())
    return (count - 1 downTo 0).map { now.minusMonths(it.toLong()) }
        .filter { !it.atEndOfMonth().isBefore(first) }
        .map { month -> month to days.values.filter { YearMonth.from(LocalDate.parse(it.date)) == month }.sumOf { it.hydrationMl } }
}

/**
 * The daily average of the last [count] days that are over, against the [count] days before
 * them, in percent (+12 is up). Null until both periods have at least a week logged.
 */
fun AppData.averageChange(count: Int = 30): Int? {
    val today = today()
    fun average(from: Long): Float? {
        val logs = (from until from + count).mapNotNull { days[today.minusDays(it).toString()] }.filter { it.hydrationMl > 0 }
        return if (logs.size < 7) null else logs.sumOf { it.hydrationMl } / logs.size.toFloat()
    }
    val recent = average(1) ?: return null
    val before = average(1L + count) ?: return null
    return ((recent - before) / before * 100).roundToInt()
}

/** Average calories and protein a day over the last [count] days, counting days with meals. */
data class MealTrend(val days: Int, val kcal: Int, val proteinG: Int)

fun AppData.mealTrend(count: Int): MealTrend {
    val logs = recentDates(count).mapNotNull { days[it.toString()] }.filter { it.meals.isNotEmpty() }
    if (logs.isEmpty()) return MealTrend(0, 0, 0)
    return MealTrend(logs.size, logs.sumOf { it.kcal } / logs.size, logs.sumOf { it.proteinG } / logs.size)
}

// ---------- A period's summary ----------

/**
 * The last [count] days in numbers. Today counts towards the hit rate only once its goal is
 * reached, so an unfinished today never lowers it.
 *
 * @property tracked days since the first log, up to [count].
 * @property hitRate goal days as a percentage of the days that are over, or null before there are any.
 * @property bestHour the hour with the most water, or null with nothing logged.
 */
data class Summary(
    val tracked: Int,
    val totalMl: Int,
    val averageMl: Int,
    val goalDays: Int,
    val hitRate: Int?,
    val meals: Int,
    val firstDrink: LocalTime?,
    val goalTime: LocalTime?,
    val bestHour: Int?
)

fun AppData.summary(count: Int, zone: ZoneId = ZoneId.systemDefault()): Summary {
    val today = today()
    val dates = recentDates(count)
    val logs = dates.mapNotNull { days[it.toString()] }
    val judged = dates.filter { it < today || days[it.toString()]?.isDone == true }
    val goalDays = judged.count { days[it.toString()]?.isDone == true }
    val hours = IntArray(24)
    logs.forEach { log -> log.hourlyMl(zone).forEachIndexed { h, ml -> hours[h] += ml } }
    val total = logs.sumOf { it.hydrationMl }
    // Over the days that are over, so today's unfinished total doesn't drag the average down.
    val over = dates.filter { it < today }
    val average = if (over.isEmpty()) total else over.sumOf { days[it.toString()]?.hydrationMl ?: 0 } / over.size
    return Summary(
        tracked = dates.size,
        totalMl = total,
        averageMl = average,
        goalDays = goalDays,
        hitRate = if (judged.isEmpty()) null else (goalDays * 100f / judged.size).roundToInt(),
        meals = logs.sumOf { it.meals.size },
        firstDrink = averageTime(logs.mapNotNull { l -> l.water.minOfOrNull { it.time } }, zone),
        goalTime = averageTime(logs.mapNotNull { it.goalReachedAt?.takeIf { at -> at > 1L } }, zone),
        bestHour = hours.indices.maxByOrNull { hours[it] }?.takeIf { hours[it] > 0 }
    )
}

/** The average time of day, or null without any. */
private fun averageTime(times: List<Long>, zone: ZoneId): LocalTime? {
    if (times.isEmpty()) return null
    val minutes = times.map { local(it, zone).let { t -> t.hour * 60 + t.minute } }.average().roundToInt()
    return LocalTime.of(minutes / 60 % 24, minutes % 60)
}

// ---------- One insight a day ----------

/** "9 AM", "12 PM": hours in insights are whole, so they read easily. */
fun hourLabel(hour: Int): String = when (val h = hour % 24) {
    0 -> "12 AM"
    in 1..11 -> "$h AM"
    12 -> "12 PM"
    else -> "${h - 12} PM"
}

/** "8 PM" on the hour, otherwise "8:30 PM". */
fun timeLabel(time: LocalTime): String =
    if (time.minute == 0) hourLabel(time.hour)
    else hourLabel(time.hour).replace(" ", ":%02d ".format(time.minute))

/** Days with water logged before today, newest first, up to four weeks back. */
private fun AppData.pastLogs(): List<DayLog> {
    val today = today()
    return (1L..28L).mapNotNull { days[today.minusDays(it).toString()] }.filter { it.hydrationMl > 0 }
}

/**
 * One thing worth knowing, chosen from the history so it doesn't change at random. The first
 * that applies wins: today's pace against the usual one, an afternoon dip, weekdays against
 * weekends, this week against last, then the strongest hour. With fewer than three days logged
 * it says that more are needed.
 */
fun AppData.insight(now: ZonedDateTime): Txt {
    val zone = now.zone
    val past = pastLogs()
    if (past.size < 3) return Txt(R.string.insight_starter)
    val today = todayLog()
    val minute = now.hour * 60 + now.minute

    // 1. Today against the usual amount by this time of day.
    if (today != null && !today.isDone && now.hour in 10..21) {
        val usual = past.map { it.mlBefore(minute, zone) }.average()
        if (usual >= 200) {
            val diff = ((today.hydrationMl - usual) / usual * 100).roundToInt()
            if (diff >= 15) return Txt(R.string.insight_ahead, diff.coerceAtMost(200))
            if (diff <= -15) return Txt(R.string.insight_behind, -diff)
        }
    }

    // 2. Less water after 3 PM than before it, over the last week.
    val week = past.take(7)
    val before = week.sumOf { it.mlBefore(15 * 60, zone) }
    val after = week.sumOf { it.hydrationMl } - before
    if (week.size >= 3 && before > 0) {
        val less = ((before - after) * 100f / before).roundToInt()
        if (less >= 25) return Txt(R.string.insight_afternoon, less)
    }

    // 3. Weekdays against weekends, over four weeks.
    val (weekend, weekday) = past.partition { LocalDate.parse(it.date).dayOfWeek.value >= 6 }
    if (weekend.size >= 2 && weekday.size >= 4) {
        val weekdayRate = (weekday.count { it.isDone } * 100f / weekday.size).roundToInt()
        val weekendRate = (weekend.count { it.isDone } * 100f / weekend.size).roundToInt()
        if (abs(weekdayRate - weekendRate) >= 25) return Txt(R.string.insight_weekend, weekdayRate, weekendRate)
    }

    // 4. This week's daily average against last week's.
    val dates = (1L..14L).map { today().minusDays(it).toString() }
    val thisWeek = dates.take(7).mapNotNull { days[it] }.filter { it.hydrationMl > 0 }
    val lastWeek = dates.drop(7).mapNotNull { days[it] }.filter { it.hydrationMl > 0 }
    if (thisWeek.size >= 3 && lastWeek.size >= 3) {
        val now7 = thisWeek.sumOf { it.hydrationMl } / thisWeek.size.toFloat()
        val last7 = lastWeek.sumOf { it.hydrationMl } / lastWeek.size.toFloat()
        val change = ((now7 - last7) / last7 * 100).roundToInt()
        if (change >= 10) return Txt(R.string.insight_week_up, change)
        if (change <= -10) return Txt(R.string.insight_week_down, -change)
    }

    // 5. The hour with the most water.
    val hours = IntArray(24)
    past.forEach { log -> log.hourlyMl(zone).forEachIndexed { h, ml -> hours[h] += ml } }
    val best = hours.indices.maxBy { hours[it] }
    val share = (hours[best] * 100f / hours.sum().coerceAtLeast(1)).roundToInt()
    return Txt(R.string.insight_best_hour, hourLabel(best), share)
}

/** How much of the goal was reached on average over [dates], each day counted up to 100 %: 0 to 1. */
fun AppData.goalShare(dates: List<LocalDate>): Float =
    if (dates.isEmpty()) 0f
    else dates.map { d -> days[d.toString()]?.let { minOf(1f, it.waterProgress) } ?: 0f }.average().toFloat()
