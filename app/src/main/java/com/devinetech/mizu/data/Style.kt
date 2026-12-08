package com.devinetech.mizu.data

/*
 * Focus or Playful. Only the screens change: tracking, streaks, ranks, badges, sync, reminders
 * and the widget work the same in both, and switching never removes anything. Buddies, the
 * island and moods are only hidden in Focus, so switching back shows them again.
 */

/**
 * The style in use. New users start in Focus. Anyone who used Mizu before styles existed keeps
 * Playful, and is asked once whether they'd like to try Focus ([offersFocus]).
 */
val AppData.activeStyle: AppStyle get() = style ?: if (profile == null) AppStyle.FOCUS else AppStyle.PLAYFUL

val AppData.isFocus: Boolean get() = activeStyle == AppStyle.FOCUS

/** Shows the one-time "Try the new Focus style" card. It goes away once they answer either way. */
val AppData.offersFocus: Boolean get() = style == null && profile != null

/** The theme in use. Pro follows the phone by default, so someone new sees the phone's until they choose. */
val AppData.shownTheme: AppTheme get() = if (style == null && profile == null) AppTheme.SYSTEM else appTheme

/** Each style's own reminder voice: Coach for Focus, playful English for Playful. */
fun AppStyle.defaultVoice(): ReminderVoice = if (this == AppStyle.FOCUS) ReminderVoice.COACH else ReminderVoice.ENGLISH

/**
 * Chooses a style. [firstTime] is the step while setting up a profile, where Pro (FOCUS) starts by
 * following the phone's light or dark mode. Switching later keeps the theme they already have.
 *
 * Reminders follow the style's voice when it changes, but only if they still use the other
 * style's default: a voice someone picked themselves (Hinglish, Hindi, Marathi) stays.
 */
fun AppData.withStyle(chosen: AppStyle, firstTime: Boolean = false): AppData {
    val changes = firstTime || chosen != activeStyle
    val voice = reminders.voice
    val followed = if (changes && voice == chosen.other().defaultVoice()) chosen.defaultVoice() else voice
    return copy(
        style = chosen,
        appTheme = if (firstTime && chosen == AppStyle.FOCUS) AppTheme.SYSTEM else appTheme,
        reminders = reminders.copy(voice = followed)
    )
}

private fun AppStyle.other() = if (this == AppStyle.FOCUS) AppStyle.PLAYFUL else AppStyle.FOCUS
