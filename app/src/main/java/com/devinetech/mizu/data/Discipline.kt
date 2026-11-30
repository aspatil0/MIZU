package com.devinetech.mizu.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** A meal counts as on time if it's logged within this many minutes of the user's mealtime. */
const val ON_TIME_MINUTES = 90

private const val WINDOW_DAYS = 7
private const val WEIGHT_CONSISTENCY = 40
private const val WEIGHT_MEALS = 30
private const val WEIGHT_STREAK = 30

/**
 * A score from 0 to 100 for the seven days up to [date]. It rewards showing up, never how much
 * someone eats. Each part is from 0 to 1.
 *
 * @property consistency how often water and meals were logged.
 * @property mealsOnTime how many main meals were logged near mealtime. Null if none was due yet.
 * @property streak the streak so far, out of seven days.
 */
data class Discipline(
    val date: LocalDate,
    val consistency: Float,
    val mealsOnTime: Float?,
    val streak: Float
) {
    val score: Int
        get() {
            // Before the first mealtime there's nothing to judge, so that part is left out.
            val mealWeight = if (mealsOnTime == null) 0 else WEIGHT_MEALS
            val total = WEIGHT_CONSISTENCY + mealWeight + WEIGHT_STREAK
            val points = consistency * WEIGHT_CONSISTENCY +
                (mealsOnTime ?: 0f) * mealWeight + streak * WEIGHT_STREAK
            return (points / total * 100).roundToInt()
        }
}

private val MAIN_MEALS = listOf(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)

private fun ReminderSettings.mealMinute(type: MealType): Int = when (type) {
    MealType.BREAKFAST -> breakfastMin
    MealType.LUNCH -> lunchMin
    else -> dinnerMin
}

private fun minuteOf(millis: Long, zone: ZoneId): Int =
    Instant.ofEpochMilli(millis).atZone(zone).let { it.hour * 60 + it.minute }

/** The first day with anything logged. Days before it never count against the user. */
fun AppData.firstLoggedDay(): LocalDate? = days.values
    .filter { it.water.isNotEmpty() || it.meals.isNotEmpty() }
    .minOfOrNull { LocalDate.parse(it.date) }

/**
 * The score for the week up to [day], or null if nothing had been logged by then.
 *
 * Today is judged fairly: a drink or meal that could still happen isn't counted as missed.
 */
fun AppData.disciplineOn(
    day: LocalDate,
    now: LocalTime = LocalTime.now(),
    zone: ZoneId = ZoneId.systemDefault()
): Discipline? {
    val first = firstLoggedDay() ?: return null
    if (day < first) return null
    val today = today()
    val nowMinute = now.hour * 60 + now.minute

    var logged = 0
    var loggable = 0
    var onTime = 0
    var due = 0
    for (back in 0 until WINDOW_DAYS) {
        val date = day.minusDays(back.toLong())
        if (date < first) break
        val log = days[date.toString()]
        val isToday = date == today

        for (done in listOf(log?.water?.isNotEmpty() == true, log?.meals?.isNotEmpty() == true)) {
            if (done) logged++
            if (done || !isToday) loggable++
        }
        for (type in MAIN_MEALS) {
            val target = reminders.mealMinute(type)
            val hit = log?.meals?.any {
                it.type == type && minutesApart(minuteOf(it.time, zone), target) <= ON_TIME_MINUTES
            } == true
            if (hit) onTime++
            if (hit || !isToday || nowMinute > target + ON_TIME_MINUTES) due++
        }
    }
    return Discipline(
        date = day,
        consistency = if (loggable == 0) 0f else logged / loggable.toFloat(),
        mealsOnTime = if (due == 0) null else onTime / due.toFloat(),
        streak = min(streakUpTo(day), WINDOW_DAYS) / WINDOW_DAYS.toFloat()
    )
}

/** Minutes between two times of day, also across midnight. */
private fun minutesApart(a: Int, b: Int): Int = abs(a - b).let { min(it, 1440 - it) }

private fun AppData.streakUpTo(day: LocalDate): Int {
    if (day == today()) return currentStreak() // an unfinished today doesn't break a streak
    var date = day
    var n = 0
    while (days[date.toString()]?.isComplete == true) {
        n++
        date = date.minusDays(1)
    }
    return n
}

/** The score on each of the last seven days, oldest first. Days before the first log are left out. */
fun AppData.disciplineTrend(
    now: LocalTime = LocalTime.now(),
    zone: ZoneId = ZoneId.systemDefault()
): List<Discipline> = (WINDOW_DAYS - 1 downTo 0).mapNotNull {
    disciplineOn(today().minusDays(it.toLong()), now, zone)
}
