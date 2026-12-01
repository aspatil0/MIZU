package com.devinetech.mizu.data

import java.util.Locale

/* What the Home screen says. It's kept out of the UI so the wording can be tested. */

/** "2,950" */
fun formatMl(ml: Int): String = String.format(Locale.US, "%,d", ml)

/** The buddy's speech bubble. */
fun DayLog.speech(): String = when {
    isDone -> "Goal achieved! 🎉"
    waterProgress <= 0f -> "Ready for our first sip? 💧"
    waterProgress < 0.25f -> "Every drop counts! 💙"
    waterProgress < 0.5f -> "I feel better already!"
    waterProgress < 0.75f -> "Halfway there!"
    else -> "So close! Just a little more!"
}

data class Encouragement(val title: String, val text: String)

fun DayLog.encouragement(): Encouragement = when {
    isDone -> Encouragement("Great job!", "You reached today's goal!")
    waterProgress <= 0f -> Encouragement("Let's go!", "Your first drink starts the day.")
    waterProgress < 0.5f -> Encouragement("Great job!", "You're off to a good start.")
    else -> Encouragement("Great job!", "You're more than halfway!")
}

/** "2,950 / 2,950 ml · +500 extra" */
fun DayLog.amountText(): String =
    "${formatMl(shownMl)} / ${formatMl(waterGoalMl)} ml" + if (extraMl > 0) " · +${formatMl(extraMl)} extra" else ""

/** The streak card's message. */
fun Streak.message(): String = when (days) {
    0 -> "Reach today's goal to start a streak!"
    1 -> "Keep it up! You've logged 1 day in a row"
    else -> "Keep it up! You've logged $days days in a row"
}

// ---------- The bell ----------

enum class UpdateKind { GOAL, STREAK, MEALS, REMINDERS }

/** @property needsAction puts the red dot on the bell. */
data class Update(val kind: UpdateKind, val title: String, val text: String, val needsAction: Boolean)

/** What the bell shows, most important first. */
fun AppData.updates(): List<Update> {
    val log = todayLog() ?: return emptyList()
    val streak = streak()
    return buildList {
        if (streak.needsToday) add(
            Update(
                UpdateKind.STREAK, "Keep your ${streak.days}-day streak alive",
                "Reach today's water goal to keep it going.", needsAction = true
            )
        )
        add(
            if (log.isDone) Update(UpdateKind.GOAL, "Goal achieved ✓", log.amountText(), needsAction = false)
            else Update(
                UpdateKind.GOAL, "${formatMl(log.waterGoalMl - log.hydrationMl)} ml to go",
                "${todayBuddy().name} is waiting to be filled.", needsAction = true
            )
        )
        if (log.meals.isEmpty()) add(
            Update(UpdateKind.MEALS, "No meals logged yet", "Fill your first bento box.", needsAction = false)
        )
        if (!reminders.enabled) add(
            Update(
                UpdateKind.REMINDERS, "Reminders are off",
                "Turn them on for little nudges from ${todayBuddy().name}.", needsAction = false
            )
        )
    }
}
