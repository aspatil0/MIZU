package com.devinetech.mizu.data

/*
 * Guest mode: everything works, but it's saved only on this phone. Accounts are 18+, so never
 * suggest one to anyone younger.
 */

private const val GUEST_RISK =
    "Guest mode saves your progress only on this phone. If you uninstall Mizu, clear app data or " +
        "change phones, your water history, meals, streaks, badges and buddies will be lost forever."

/** Shown before guest mode starts, and in Settings. */
fun guestWarning(canCreateAccount: Boolean): String =
    if (canCreateAccount) "$GUEST_RISK Create a free account anytime to back everything up." else GUEST_RISK

val AppData.isGuest: Boolean get() = mode == AppMode.GUEST

/** The leaderboard and Premium need one. */
val AppData.hasAccount: Boolean get() = mode == AppMode.ACCOUNT

/** True for someone without an account who's old enough for one. */
val AppData.canCreateAccount: Boolean get() = !hasAccount && profile?.canHaveAccount == true

// ---------- Gentle reminders to create an account ----------

/** Each one is shown at most once. */
enum class Nudge { FIRST_BUDDY, STREAK }

const val NUDGE_STREAK_DAYS = 3

/** The next reminder to show a guest. Celebrations always come first. */
fun AppData.nextNudge(): Nudge? = when {
    !isGuest || !canCreateAccount || pendingReveals.isNotEmpty() -> null
    collected.isNotEmpty() && Nudge.FIRST_BUDDY.name !in nudgesSeen -> Nudge.FIRST_BUDDY
    streak().days >= NUDGE_STREAK_DAYS && Nudge.STREAK.name !in nudgesSeen -> Nudge.STREAK
    else -> null
}

fun AppData.withNudgeSeen(nudge: Nudge): AppData = copy(nudgesSeen = (nudgesSeen + nudge.name).distinct())

fun AppData.nudgeText(nudge: Nudge): String = when (nudge) {
    Nudge.FIRST_BUDDY -> {
        val buddy = collected.lastOrNull()?.let { Buddies.byId(it).name } ?: "your buddies"
        "Don't lose $buddy! Create an account to keep your crew safe."
    }
    Nudge.STREAK -> "Your ${streak().days.coerceAtLeast(NUDGE_STREAK_DAYS)}-day streak is worth protecting 🔥 " +
        "Back it up for free."
}

// ---------- When buddies and badges were earned ----------

/**
 * Notes when each buddy and badge was earned. Dates weren't kept at first, so the first time
 * this runs, a buddy's date comes from the day it was collected. If that isn't known, and for
 * older badges, it's 0. Never make up a date.
 */
internal fun AppData.withDates(now: Long): AppData {
    if (profile == null) return this
    val newBuddies = collected.filter { it !in buddyDates }
    val newBadges = badges().filter { it.earned && it.id !in badgeDates }.map { it.id }
    if (datesKept && newBuddies.isEmpty() && newBadges.isEmpty()) return this

    fun collectedOn(id: String): Long =
        days.values.filter { it.characterId == id }.mapNotNull { it.goalReachedAt }.minOrNull() ?: 0L

    return copy(
        buddyDates = buddyDates + newBuddies.associateWith { if (datesKept) now else collectedOn(it) },
        badgeDates = badgeDates + newBadges.associateWith { if (datesKept) now else 0L },
        datesKept = true
    )
}
