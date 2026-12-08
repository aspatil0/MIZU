package com.devinetech.mizu.data

import com.devinetech.mizu.R

/* Small rules for Pro's Home, kept here so they can be tested without a screen. */

/** "Good morning, Asha": morning from 5, afternoon from 12, evening from 17 until 5. */
fun greetingFor(hour: Int, name: String): Txt = Txt(
    when (hour) {
        in 5..11 -> R.string.pro_greet_morning
        in 12..16 -> R.string.pro_greet_afternoon
        else -> R.string.pro_greet_evening
    },
    name
)

/**
 * Where this user stands on this week's leaderboard, 1 for first, or null if they're not on
 * the part that's been downloaded (or have no account, or chose to hide).
 */
fun AppData.leaguePosition(): Int? =
    boardView().top.indexOfFirst { it.isYou }.takeIf { it >= 0 }?.plus(1)
