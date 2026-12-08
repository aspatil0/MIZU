package com.devinetech.mizu.data

/*
 * What Pro's "goal reached" moment shows. It's worked out when the moment opens, from the saved
 * data, so nothing new is stored: a rank up or a streak milestone shows only on the day it
 * happens.
 */

/** Streaks worth a word of their own. */
val STREAK_MILESTONES = setOf(7, 14, 21, 30, 50, 75, 100, 150, 200, 365)

/**
 * @property vessel the vessel just collected (the day's buddy).
 * @property points today's league points.
 * @property newRank the rank this streak just reached, or null.
 * @property milestone the streak, if it's one of [STREAK_MILESTONES].
 */
data class GoalMoment(val vessel: Vessel, val points: Int, val streak: Int, val newRank: Rank?, val milestone: Int?)

fun AppData.goalMoment(buddyId: String): GoalMoment {
    val streak = streak().days
    val best = bestStreak()
    // A rank is new on the day the streak first reaches it, which is also the best streak so far.
    val newRank = RANKS.firstOrNull { it.minStreak in 1..streak && it.minStreak == streak && streak == best }
    return GoalMoment(
        vessel = Vessels.forBuddy(buddyId),
        points = todayLog()?.points() ?: 0,
        streak = streak,
        newRank = newRank,
        milestone = streak.takeIf { it in STREAK_MILESTONES }
    )
}
