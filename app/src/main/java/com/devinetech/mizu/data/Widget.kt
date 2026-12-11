package com.devinetech.mizu.data

import java.time.ZonedDateTime

/**
 * What the home-screen widget shows. [ready] is false until there's a profile: the widget then
 * just asks to open the app.
 */
data class WidgetState(
    val ready: Boolean,
    val ml: Int,
    val goalMl: Int,
    val percent: Int,
    val streak: Int,
    val mood: MizuMood,
    val living: LivingState,
    /** Focus's widget: a ring and the numbers, with no character. */
    val focus: Boolean = false,
    /** The app's theme, so the widget matches it. */
    val theme: AppTheme = AppTheme.LIGHT,
    /** Pro's vessel on Home, drawn small on the widget. */
    val vesselId: String = "",
    /** The wide widget is Premium; the small one is free. */
    val allWidgets: Boolean = true
)

fun widgetState(data: AppData, now: ZonedDateTime): WidgetState {
    val profile = data.profile
    val today = now.toLocalDate().plusDays(data.dayOffset.toLong())
    val log = data.days[today.toString()]
    // Before the app has been opened today there's no log yet, but the goal is already known.
    val goal = log?.waterGoalMl ?: profile?.let { Targets.waterMl(it) } ?: 0
    val ml = log?.hydrationMl ?: 0
    return WidgetState(
        ready = profile != null,
        ml = ml,
        goalMl = goal,
        percent = if (goal > 0) (ml.toLong() * 100 / goal).toInt() else 0,
        streak = data.streak(today).days,
        mood = moodFor(data, now),
        living = livingStateFor(data, now),
        focus = data.isFocus,
        allWidgets = data.premium.allWidgets,
        theme = data.shownTheme,
        vesselId = if (profile != null) data.shownVessel().id else ""
    )
}
