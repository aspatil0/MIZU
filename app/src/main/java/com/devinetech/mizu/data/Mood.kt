package com.devinetech.mizu.data

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/*
 * Mizu's mood, worked out from the water log alone. Every drink counts, so Mizu reacts the moment
 * anything is logged. Dramatic but cute: drying up, fading, evaporating. Never anything worse.
 */

/**
 * From happiest to saddest. The names match the art files, `mizu_mood_<name in lowercase>.webp`,
 * so never rename one.
 */
enum class MizuMood {
    OVERJOYED, HAPPY, FINE, GRUMPY, THIRSTY, DRYING, FADED, EVAPORATED;

    /** The moods hidden when "Show sad moods" is off. */
    val isSad: Boolean get() = this == DRYING || this == FADED || this == EVAPORATED

    /** Grey moods. Logging a drink in one of them is a comeback. */
    val isGrey: Boolean get() = this == FADED || this == EVAPORATED
}

object MoodRules {
    const val OVERJOYED_STREAK = 7
    const val GRUMPY_AFTER_MS = 3 * 60 * 60 * 1000L
    const val THIRSTY_FROM_MIN = 14 * 60
    const val THIRSTY_BELOW = 0.40f
    const val DRYING_FROM_MIN = 20 * 60
    const val FADED_BELOW = 0.25f
    const val EVAPORATED_DAYS = 3L
}

/**
 * How Mizu feels at [now]. With "Show sad moods" off, Mizu never goes below [MizuMood.THIRSTY], and
 * after a comeback Mizu stays in colour for the rest of the day.
 *
 * The date comes from [now] (plus the testing day shift), so pass the phone's own time zone. The
 * 3-hour wait is measured in real time, so it's the same in every time zone.
 */
fun moodFor(data: AppData, now: ZonedDateTime): MizuMood {
    val mood = rawMood(data, now)
    val today = now.toLocalDate().plusDays(data.dayOffset.toLong()).toString()
    return when {
        !data.showSadMoods && mood.isSad -> MizuMood.THIRSTY
        // A drink today already brought the colour back, so Mizu doesn't go grey again today.
        mood.isGrey && data.comebackDay == today -> MizuMood.THIRSTY
        else -> mood
    }
}

/**
 * The rules, most important first: a reached goal always wins, then the saddest mood that
 * applies, so a long absence shows as evaporated rather than merely grumpy.
 */
internal fun rawMood(data: AppData, now: ZonedDateTime): MizuMood {
    val today = now.toLocalDate().plusDays(data.dayOffset.toLong())
    val log = data.days[today.toString()]
    val progress = log?.waterProgress ?: 0f
    if (log?.isDone == true) {
        return if (data.streak(today).days >= MoodRules.OVERJOYED_STREAK) MizuMood.OVERJOYED else MizuMood.HAPPY
    }
    val minute = now.hour * 60 + now.minute
    val known = data.days.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.filter { it <= today }
    val firstDay = known.minOrNull()
    val lastLogDay = data.days.values.filter { it.water.isNotEmpty() }
        .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        .filter { it <= today }
        .maxOrNull()

    // Nothing logged today or on the days before: a new user's first days don't count.
    val quietSince = lastLogDay ?: firstDay
    if (quietSince != null && ChronoUnit.DAYS.between(quietSince, today) >= MoodRules.EVAPORATED_DAYS) {
        return MizuMood.EVAPORATED
    }
    val yesterday = today.minusDays(1)
    if (firstDay != null && firstDay <= yesterday && !data.isDayDone(yesterday) && progress < MoodRules.FADED_BELOW) {
        return MizuMood.FADED
    }
    if (minute >= MoodRules.DRYING_FROM_MIN && data.streak(today).days > 0) return MizuMood.DRYING
    if (minute >= MoodRules.THIRSTY_FROM_MIN && progress < MoodRules.THIRSTY_BELOW) return MizuMood.THIRSTY
    if (waitedTooLong(data, now)) return MizuMood.GRUMPY
    return MizuMood.FINE
}

/** Inside the reminder hours, and nothing logged for 3 hours (counting from the start of them). */
private fun waitedTooLong(data: AppData, now: ZonedDateTime): Boolean {
    val start = data.reminders.startMin
    val end = data.reminders.endMin
    val minute = now.hour * 60 + now.minute
    val inside = if (start <= end) minute in start until end else minute >= start || minute < end
    if (!inside) return false
    val startedOn = if (minute >= start) now.toLocalDate() else now.toLocalDate().minusDays(1)
    val hoursBegan = startedOn.atStartOfDay(now.zone).plusMinutes(start.toLong()).toInstant().toEpochMilli()
    val since = maxOf(data.lastDrinkAt() ?: 0L, hoursBegan)
    return now.toInstant().toEpochMilli() - since >= MoodRules.GRUMPY_AFTER_MS
}

/**
 * Marks a comeback if the drink just logged brought Mizu back from a grey mood: at most once a
 * day. [before] is the mood just before the drink.
 */
fun AppData.withComeback(before: MizuMood, now: ZonedDateTime): AppData {
    val day = now.toLocalDate().plusDays(dayOffset.toLong()).toString()
    return if (before.isGrey && comebackDay != day) copy(comebackDay = day, pendingComeback = true) else this
}
