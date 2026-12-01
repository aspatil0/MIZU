package com.devinetech.mizu.data

/** What the app opens with. */
enum class StartStep { WELCOME, PROFILE, HOME }

/** Anyone with a profile already knows the app, including users from before the guide existed. */
val AppData.startStep: StartStep
    get() = when {
        profile != null -> StartStep.HOME
        introSeen -> StartStep.PROFILE
        else -> StartStep.WELCOME
    }

/**
 * The welcome guide, in order. Keep it true to the app: no made-up reviews or user numbers,
 * and no health claims. It's shown before we know the user's age, so it never mentions calories.
 */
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
    )
}

/** What the "Start for free" page lists: what everyone gets, then the Free package. */
val FREE_FEATURES: List<String> =
    listOf("Water and meal tracking", "Streaks, ranks and badges") + Premium.NONE.perks
