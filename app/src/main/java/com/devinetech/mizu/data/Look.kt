package com.devinetech.mizu.data

/*
 * The look chosen while signing up: the style, light or dark, and the app icon, so someone new
 * sees how the app can look before they start. Everything can be changed later in
 * Profile > Appearance. Nothing new is saved: these are the fields Appearance already sets.
 */

/** The app icons offered while signing up (the others are unlocked later). */
enum class StartIcon { PRO, MIZU, LIVING }

/** What was picked on the sign-up's last step. */
data class LookChoice(
    val style: AppStyle = AppStyle.FOCUS,
    val theme: AppTheme = AppTheme.SYSTEM,
    val icon: StartIcon = StartIcon.PRO
) : java.io.Serializable // so the sign-up keeps it when the screen is recreated

/**
 * Applies the look picked while signing up. The style is chosen as a first choice (see
 * [withStyle]), then the theme they picked replaces the style's default. A fixed icon turns the
 * Living icon off; the Living icon keeps the default icon underneath, for when it's turned off.
 */
fun AppData.withLook(choice: LookChoice): AppData = withStyle(choice.style, firstTime = true).copy(
    appTheme = choice.theme,
    appIcon = if (choice.icon == StartIcon.MIZU) AppIcon.MIZU else AppIcon.CLASSIC,
    livingIcon = choice.icon == StartIcon.LIVING,
    progressIcon = false
)
