package com.devinetech.mizu.data

/** What the app opens with. WELCOME starts with the guide if [AppData.introSeen] is false. */
enum class StartStep { WELCOME, FINISH_SIGN_UP, COMPLETE_PROFILE, BACKED_UP, PROFILE, CHOOSE_MODE, HOME }

/**
 * A new account's profile has to be saved before anything else. Anyone who used Mizu before
 * accounts existed then chooses how to keep their progress. Nothing is lost either way.
 */
val AppData.startStep: StartStep
    get() = when {
        pendingSignUp?.uid != null -> StartStep.FINISH_SIGN_UP
        unfinishedAccount != null -> StartStep.COMPLETE_PROFILE
        showBackedUp -> StartStep.BACKED_UP
        profile != null && mode == AppMode.NONE -> StartStep.CHOOSE_MODE
        profile != null -> StartStep.HOME
        mode == AppMode.GUEST -> StartStep.PROFILE
        else -> StartStep.WELCOME
    }

/** "Continue as guest". Any data already on the phone stays. */
fun AppData.asGuest(): AppData = copy(mode = AppMode.GUEST)

/** Goes back to the Welcome screen from a guest's profile setup, before there's anything to lose. */
fun AppData.backToWelcome(): AppData = if (profile == null) copy(mode = AppMode.NONE) else this

/**
 * The welcome guide, in order. Keep it true to the app: no made-up reviews or user numbers,
 * and no health claims. It's shown before we know the user's age, so it never mentions calories.
 */
/** [title] and [text] are the English, for tests. Screens show [titleRes] and [textRes]. */
enum class GuidePage(val title: String, val text: String) {
    FILL(
        "Drink water, fill your buddy",
        "Every drink fills up today's buddy. Try it here! This is just practice, so nothing is saved."
    ),
    DRINKS(
        "Every drink counts its water",
        "Tea, milk, juice and more: Mizu adds only the water in each drink. Pick one to see how much."
    ),
    STREAKS(
        "Build a streak, meet new buddies",
        "Reach your water goal to collect the day's buddy and keep your streak going. " +
            "The first ${Premium.NONE.buddies} buddies are free, and packages add more."
    ),
    MEALS(
        "Log meals, get gentle nudges",
        "Tap a meal to fill the bento box. Reminders stay off until you turn them on, and you choose the hours."
    );

    /** Focus's title and text: the same app, without buddies or the bento. */
    val focusTitle: String
        get() = when (this) {
            FILL -> "Drink water, fill the ring"
            STREAKS -> "Build a streak, rise through the ranks"
            else -> title
        }

    val focusText: String
        get() = when (this) {
            FILL -> "Every drink fills today's ring. Try it here! This is just practice, so nothing is saved."
            STREAKS -> "Reach your water goal each day to keep your streak going and rise from Recruit to Legend. Badges mark the milestones."
            MEALS -> "Tap a meal to log it. Reminders stay off until you turn them on, and you choose the hours."
            else -> text
        }
}
