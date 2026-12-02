package com.devinetech.mizu.data

import kotlinx.serialization.Serializable
import java.time.ZonedDateTime

/**
 * The app's launcher icons, like Duolingo's. Each one is an activity-alias in the manifest (see
 * icons/AppIconSwitcher.kt). It's saved, so never rename a constant.
 */
@Serializable
enum class AppIcon {
    CLASSIC,

    /** Unlocked by a 7-day streak. */
    SPARKLE,

    /** Comes with the Legend package. */
    GOLDEN,

    /** Never chosen: the mood icon switches to it when the streak is at risk in the evening. */
    WORRIED
}

object IconRules {
    const val SPARKLE_STREAK = 7
    const val WORRIED_FROM_MIN = 20 * 60
}

/** The icons people can choose in Settings. */
val CHOOSABLE_ICONS = listOf(AppIcon.CLASSIC, AppIcon.SPARKLE, AppIcon.GOLDEN)

fun AppData.iconUnlocked(icon: AppIcon): Boolean = when (icon) {
    AppIcon.CLASSIC -> true
    AppIcon.SPARKLE -> bestStreak() >= IconRules.SPARKLE_STREAK
    AppIcon.GOLDEN -> premium.legendPerks
    AppIcon.WORRIED -> false
}

/**
 * The icon the launcher should show at [now]: the chosen one if it's unlocked (package limits
 * change what's used, never what's saved), or, with the mood icon on, the worried one after 20:00
 * while the streak is at risk. It goes back by itself when the goal is reached or the day ends,
 * so the icon turns worried at most once a day.
 */
fun AppData.iconFor(now: ZonedDateTime): AppIcon {
    val chosen = appIcon.takeIf { it in CHOOSABLE_ICONS && iconUnlocked(it) } ?: AppIcon.CLASSIC
    if (!moodIcon) return chosen
    val today = now.toLocalDate().plusDays(dayOffset.toLong())
    val evening = now.hour * 60 + now.minute >= IconRules.WORRIED_FROM_MIN
    return if (evening && streak(today).needsToday) AppIcon.WORRIED else chosen
}
