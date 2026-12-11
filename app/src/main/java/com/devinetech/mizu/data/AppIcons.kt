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
    WORRIED,

    // The Living icon's states (LivingIcon.kt). Never chosen directly.
    LIVING_WAKEUP, LIVING_TIRED, LIVING_JOYFUL, LIVING_WILT, LIVING_BLOOM, LIVING_CELEBRATE,

    /** The Mizu character, the app's icon before Focus. CLASSIC is now Focus's drop in a ring. */
    MIZU,

    // The progress icon's quarters (Settings > App icon > Progress icon). Never chosen directly.
    PROGRESS_0, PROGRESS_25, PROGRESS_50, PROGRESS_75, PROGRESS_100
}

/** The launcher icon for a Living icon state. */
fun LivingState.icon(): AppIcon = when (this) {
    LivingState.WAKEUP -> AppIcon.LIVING_WAKEUP
    LivingState.TIRED -> AppIcon.LIVING_TIRED
    LivingState.JOYFUL -> AppIcon.LIVING_JOYFUL
    LivingState.WILT -> AppIcon.LIVING_WILT
    LivingState.BLOOM -> AppIcon.LIVING_BLOOM
    LivingState.CELEBRATE -> AppIcon.LIVING_CELEBRATE
}

/** The progress icon is on, over the default icon. The Living icon wins if both are somehow on. */
/** The progress icon: Premium, like the other icons. Without it, the setting is kept but not used. */
val AppData.progressOn: Boolean get() = progressIcon && appIcon == AppIcon.CLASSIC && !livingOn && premium.iconPacks

/**
 * The progress icon for today: the ring at the last quarter reached (0, 25, 50, 75 or 100 %), so
 * it changes at most four times a day, and only when a quarter is reached.
 */
fun AppData.progressIconFor(now: ZonedDateTime): AppIcon {
    val today = now.toLocalDate().plusDays(dayOffset.toLong())
    val log = days[today.toString()]
    val percent = if (log == null || log.waterGoalMl <= 0) 0 else (log.hydrationMl * 100L / log.waterGoalMl).toInt()
    return when {
        percent >= 100 -> AppIcon.PROGRESS_100
        percent >= 75 -> AppIcon.PROGRESS_75
        percent >= 50 -> AppIcon.PROGRESS_50
        percent >= 25 -> AppIcon.PROGRESS_25
        else -> AppIcon.PROGRESS_0
    }
}

object IconRules {
    const val SPARKLE_STREAK = 7
    const val WORRIED_FROM_MIN = 20 * 60
}

/** The icons people can choose in Settings. CLASSIC, the default, is Focus's drop in a ring. */
val CHOOSABLE_ICONS = listOf(AppIcon.CLASSIC, AppIcon.MIZU, AppIcon.SPARKLE, AppIcon.GOLDEN)

fun AppData.iconUnlocked(icon: AppIcon): Boolean = when (icon) {
    AppIcon.CLASSIC -> true
    // Icon packs are Premium.
    AppIcon.MIZU -> premium.iconPacks
    AppIcon.SPARKLE -> premium.iconPacks && bestStreak() >= IconRules.SPARKLE_STREAK
    AppIcon.GOLDEN -> premium.legendPerks
    else -> false
}

/**
 * The icon the launcher should show at [now]. With the Living icon on, it follows the day (see
 * LivingIcon.kt). Otherwise it's the chosen one if it's unlocked (package limits
 * change what's used, never what's saved), or, with the mood icon on, the worried one after 20:00
 * while the streak is at risk. It goes back by itself when the goal is reached or the day ends,
 * so the icon turns worried at most once a day.
 */
fun AppData.iconFor(now: ZonedDateTime): AppIcon {
    if (livingOn) return livingStateFor(this, now).icon()
    if (progressOn) return progressIconFor(now)
    val chosen = appIcon.takeIf { it in CHOOSABLE_ICONS && iconUnlocked(it) } ?: AppIcon.CLASSIC
    if (!moodIcon) return chosen
    val today = now.toLocalDate().plusDays(dayOffset.toLong())
    val evening = now.hour * 60 + now.minute >= IconRules.WORRIED_FROM_MIN
    return if (evening && streak(today).needsToday) AppIcon.WORRIED else chosen
}
