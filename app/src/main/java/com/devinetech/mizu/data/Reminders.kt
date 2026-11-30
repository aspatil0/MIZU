package com.devinetech.mizu.data

import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale
import kotlin.random.Random

/*
 * When to remind and what to say. This file has no Android code, so every rule can be unit
 * tested. Times are minutes after midnight, on the phone's real clock.
 */

/** WorkManager can't repeat anything more often than this. */
const val MIN_REMINDER_INTERVAL = 15
const val MAX_REMINDER_INTERVAL = 12 * 60

val REMINDER_INTERVALS = listOf(15, 30, 60, 90, 120, 180)

/** 20:00. The last call for finishing the day. */
const val STREAK_SAVER_MINUTE = 20 * 60

/** A reminder that runs this late (the phone was off, say) is skipped instead of shown. */
val LATE_LIMIT: Duration = Duration.ofMinutes(100)

/** Reminders sent at a fixed time of day. */
enum class FixedReminder(val meal: MealType?) {
    BREAKFAST(MealType.BREAKFAST),
    LUNCH(MealType.LUNCH),
    DINNER(MealType.DINNER),
    STREAK_SAVER(null)
}

/** The minute this reminder is due, or null if it's switched off. */
fun ReminderSettings.minuteOf(r: FixedReminder): Int? = when (r) {
    FixedReminder.BREAKFAST -> breakfastMin.takeIf { mealsEnabled }
    FixedReminder.LUNCH -> lunchMin.takeIf { mealsEnabled }
    FixedReminder.DINNER -> dinnerMin.takeIf { mealsEnabled }
    FixedReminder.STREAK_SAVER -> STREAK_SAVER_MINUTE.takeIf { streakSaver }
}

/** The next time [minuteOfDay] comes round, strictly after [now]. */
fun nextOccurrence(minuteOfDay: Int, now: LocalDateTime): LocalDateTime {
    val today = now.toLocalDate().atStartOfDay().plusMinutes(minuteOfDay.toLong())
    return if (today > now) today else today.plusDays(1)
}

private val LocalDateTime.minuteOfDay: Int get() = hour * 60 + minute
private val ReminderSettings.isOvernight: Boolean get() = startMin > endMin

/** True if [minute] falls within the active hours. Equal start and end times mean all day. */
fun ReminderSettings.isActiveMinute(minute: Int): Boolean = when {
    startMin == endMin -> true
    isOvernight -> minute >= startMin || minute < endMin
    else -> minute in startMin until endMin
}

/** Within the active hours and not on a quiet day. */
fun ReminderSettings.isActiveAt(now: LocalDateTime): Boolean {
    val minute = now.minuteOfDay
    // With overnight hours (say 18:00 to 02:00), 01:00 still belongs to the evening before.
    val day = if (isOvernight && minute < endMin) now.dayOfWeek.minus(1) else now.dayOfWeek
    return isActiveMinute(minute) && day.value !in quietDays
}

private fun AppData.canRemind(now: LocalDateTime): Boolean =
    profile != null && reminders.enabled && reminders.isActiveAt(now)

fun AppData.lastDrinkAt(): Long? = days.values.maxOfOrNull { log -> log.water.maxOfOrNull { it.time } ?: 0L }
    ?.takeIf { it > 0L }

/** Skipped outside active hours, once the goal is done, or if the user drank within the interval. */
fun AppData.shouldRemindWater(now: LocalDateTime, nowMillis: Long): Boolean {
    if (!canRemind(now)) return false
    val log = todayLog()
    if (log != null && log.hydrationMl >= log.waterGoalMl) return false
    val last = lastDrinkAt() ?: return true
    return nowMillis - last >= reminders.intervalFor(proUnlocked) * 60_000L
}

/** Whether a fixed reminder that was due at [due] should still be shown [now]. */
fun AppData.shouldShow(r: FixedReminder, due: LocalDateTime, now: LocalDateTime): Boolean {
    if (!canRemind(now) || reminders.minuteOf(r) == null) return false
    if (Duration.between(due, now) > LATE_LIMIT || due.toLocalDate() != now.toLocalDate()) return false
    val log = todayLog() ?: return true
    return if (r.meal != null) log.meals.none { it.type == r.meal } else !log.isComplete
}

// ---------- What to say ----------

enum class Tone { CHEERFUL, PLEADING, DRAMATIC }

/** How much of the active day has passed, from 0 to 1. */
fun ReminderSettings.dayFraction(now: LocalDateTime): Float {
    val length = ((endMin - startMin + 1440) % 1440).let { if (it == 0) 1440 else it }
    val start = if (startMin == endMin) 0 else startMin
    val passed = (now.minuteOfDay - start + 1440) % 1440
    return (passed / length.toFloat()).coerceIn(0f, 1f)
}

/**
 * Gets more dramatic as the day goes on, but stays gentler for someone who's on track:
 * a person who is keeping up shouldn't be scolded.
 */
fun AppData.reminderTone(now: LocalDateTime): Tone {
    val passed = reminders.dayFraction(now)
    val behind = passed - (todayLog()?.waterProgress ?: 0f)
    return when {
        passed < 0.40f || behind < 0f -> Tone.CHEERFUL
        passed < 0.70f || behind < 0.25f -> Tone.PLEADING
        else -> Tone.DRAMATIC
    }
}

/** Values for the {name}, {buddy}, {left} and {streak} placeholders. */
data class LineValues(val name: String, val buddy: String, val leftMl: Int, val streak: Int) {
    fun fill(line: String): String = line
        .replace("{name}", name)
        .replace("{buddy}", buddy)
        .replace("{left}", String.format(Locale.getDefault(), "%,d", leftMl))
        .replace("{streak}", streak.toString())
}

fun AppData.lineValues(): LineValues {
    val log = todayLog()
    return LineValues(
        name = profile?.name?.trim().orEmpty().ifEmpty { "friend" },
        buddy = todayBuddy().name,
        leftMl = log?.let { (it.waterGoalMl - it.hydrationMl).coerceAtLeast(0) } ?: 0,
        streak = currentStreak()
    )
}

/**
 * Picks a random line that isn't [last], so the same one never appears twice in a row.
 * Lines about a streak are left out when there isn't one ("your 0-day streak" is no fun).
 */
fun pickLine(lines: List<String>, last: String?, streak: Int, random: Random = Random.Default): String {
    val usable = lines.filter { streak > 0 || "{streak}" !in it }.ifEmpty { lines }
    val fresh = usable.filter { it != last }.ifEmpty { usable }
    return fresh[random.nextInt(fresh.size)]
}

/** "45 min", "1 h" or "1.5 h". */
fun formatInterval(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60} h"
    minutes % 30 == 0 -> "${minutes / 60}.5 h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}
