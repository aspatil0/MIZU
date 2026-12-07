package com.devinetech.mizu.data

import com.devinetech.mizu.R
import kotlinx.serialization.Serializable
import java.time.ZonedDateTime

/*
 * The Living icon: Mizu's launcher icon (and the same pictures inside the app) follow the day.
 * Morning: waking up. Midday: joyful or tired. Evening and night: blooming or wilting. And a day
 * of celebration after every new badge.
 */

/** Never rename a constant: the debug override saves it. */
@Serializable
enum class LivingState { WAKEUP, TIRED, JOYFUL, WILT, BLOOM, CELEBRATE }

object LivingRules {
    const val MORNING_FROM_HOUR = 5
    const val MIDDAY_FROM_HOUR = 12
    const val EVENING_FROM_HOUR = 17
    const val JOYFUL_AT = 0.30f
    const val BLOOM_AT = 0.70f
    const val CELEBRATE_MS = 24 * 60 * 60 * 1000L

    /** Whether the Living icon is on for people who haven't chosen. On for the test builds. */
    // Off since Focus became the default: the Living cycle only runs for people who turn it on.
    const val ON_BY_DEFAULT = false
}

/** The picture for each state, made by tools/brand/make_living_icons.py. */
val LivingState.art: Int
    get() = when (this) {
        LivingState.WAKEUP -> R.drawable.living_wakeup
        LivingState.TIRED -> R.drawable.living_tired
        LivingState.JOYFUL -> R.drawable.living_joyful
        LivingState.WILT -> R.drawable.living_wilt
        LivingState.BLOOM -> R.drawable.living_bloom
        LivingState.CELEBRATE -> R.drawable.living_celebrate
    }

/** Whether the launcher icon follows the day. Picking Sparkle or Golden turns it off. */
val AppData.livingOn: Boolean get() = (livingIcon ?: LivingRules.ON_BY_DEFAULT) && appIcon == AppIcon.CLASSIC

/**
 * The Silver, Gold or Legendary badge earned in the last 24 hours, newest first, or null. Bronze
 * ones don't take over the Living icon (there are many). Badges with no known date (0) never
 * count: they were earned before dates were kept.
 */
fun AppData.celebratingBadge(nowMillis: Long): String? =
    badgeDates.filter { (id, at) -> at > 0 && nowMillis - at in 0 until LivingRules.CELEBRATE_MS && badgeDef(id)?.celebrates == true }
        .maxByOrNull { it.value }?.key

/** The newest badge of any tier earned in the last 24 hours, for the "You earned …" notification. */
fun AppData.newestBadge(nowMillis: Long): String? =
    badgeDates.filter { (_, at) -> at > 0 && nowMillis - at in 0 until LivingRules.CELEBRATE_MS }
        .maxByOrNull { it.value }?.key

/**
 * The Living icon's state at [now]. Priority: a new badge's celebration, then a festival icon
 * (none yet: one would slot in here), then the daily cycle.
 *
 * The night until 05:00 still belongs to the evening before, so it keeps that day's bloom or wilt
 * instead of wilting the moment the new day starts with nothing drunk.
 */
fun livingStateFor(data: AppData, now: ZonedDateTime): LivingState {
    data.livingTest?.let { return it }
    if (data.celebratingBadge(now.toInstant().toEpochMilli()) != null) return LivingState.CELEBRATE
    val hour = now.hour
    val date = now.toLocalDate().plusDays(data.dayOffset.toLong())
    val day = if (hour < LivingRules.MORNING_FROM_HOUR) date.minusDays(1) else date
    val log = data.days[day.toString()]
    val progress = log?.waterProgress ?: 0f
    val done = log?.isDone == true
    return when {
        hour >= LivingRules.EVENING_FROM_HOUR || hour < LivingRules.MORNING_FROM_HOUR ->
            if (done || progress >= LivingRules.BLOOM_AT) LivingState.BLOOM else LivingState.WILT
        hour >= LivingRules.MIDDAY_FROM_HOUR ->
            if (done || progress >= LivingRules.JOYFUL_AT) LivingState.JOYFUL else LivingState.TIRED
        else -> LivingState.WAKEUP
    }
}

/** When the state can next change by itself: the next 05:00, 12:00 or 17:00, or a celebration's end. */
fun nextLivingChange(data: AppData, now: ZonedDateTime): ZonedDateTime {
    val boundaries = (0L..1L).flatMap { d ->
        listOf(LivingRules.MORNING_FROM_HOUR, LivingRules.MIDDAY_FROM_HOUR, LivingRules.EVENING_FROM_HOUR).map { h ->
            now.toLocalDate().plusDays(d).atStartOfDay(now.zone).plusHours(h.toLong())
        }
    }
    val celebrationEnds = data.badgeDates.filter { (id, at) -> at > 0 && badgeDef(id)?.celebrates == true }.values.map { at ->
        java.time.Instant.ofEpochMilli(at + LivingRules.CELEBRATE_MS).atZone(now.zone)
    }
    return (boundaries + celebrationEnds).filter { it.isAfter(now) }.minBy { it.toInstant() }
}

/**
 * A new badge that hasn't had its "You earned …" notification yet, or null. Each badge gets one,
 * within a day of being earned.
 */
fun AppData.badgeToAnnounce(nowMillis: Long): String? =
    newestBadge(nowMillis)?.takeIf { it != celebratedBadge }
