package com.devinetech.mizu.data

import com.devinetech.mizu.R
import java.util.Locale

/* What the Home screen says. It's kept out of the UI so the wording can be tested. */

/** "2,950" */
fun formatMl(ml: Int): String = String.format(Locale.US, "%,d", ml)

/** The buddy's speech bubble. */
fun DayLog.speech(): Txt = Txt(
    when {
        isDone -> R.string.speech_done
        waterProgress <= 0f -> R.string.speech_start
        waterProgress < 0.25f -> R.string.speech_quarter
        waterProgress < 0.5f -> R.string.speech_better
        waterProgress < 0.75f -> R.string.speech_half
        else -> R.string.speech_close
    }
)

data class Encouragement(val title: Txt, val text: Txt)

fun DayLog.encouragement(): Encouragement = when {
    isDone -> Encouragement(Txt(R.string.enc_great), Txt(R.string.enc_done))
    waterProgress <= 0f -> Encouragement(Txt(R.string.enc_lets_go), Txt(R.string.enc_first))
    waterProgress < 0.5f -> Encouragement(Txt(R.string.enc_great), Txt(R.string.enc_good_start))
    else -> Encouragement(Txt(R.string.enc_great), Txt(R.string.enc_halfway))
}

/** "2,950 / 2,950 ml · +500 extra" */
fun DayLog.amountText(): Txt =
    if (extraMl > 0) Txt(R.string.amount_extra, formatMl(shownMl), formatMl(waterGoalMl), formatMl(extraMl))
    else Txt(R.string.amount, formatMl(shownMl), formatMl(waterGoalMl))

/** The streak card's message. */
fun Streak.message(): Txt = when (days) {
    0 -> Txt(R.string.streak_msg_zero)
    1 -> Txt(R.string.streak_msg_one)
    else -> Txt(R.string.streak_msg_many, days)
}

// ---------- The bell ----------

enum class UpdateKind { GOAL, STREAK, MEALS, REMINDERS }

/** @property needsAction puts the red dot on the bell. */
data class Update(val kind: UpdateKind, val title: Txt, val text: Txt, val needsAction: Boolean)

/** What the bell shows, most important first. */
fun AppData.updates(): List<Update> {
    val log = todayLog() ?: return emptyList()
    val streak = streak()
    return buildList {
        if (streak.needsToday) add(
            Update(
                UpdateKind.STREAK, Txt(R.string.upd_streak_title, streak.days), Txt(R.string.upd_streak_text),
                needsAction = true
            )
        )
        add(
            if (log.isDone) Update(UpdateKind.GOAL, Txt(R.string.goal_achieved), log.amountText(), needsAction = false)
            else Update(
                UpdateKind.GOAL, Txt(R.string.upd_to_go, formatMl(log.waterGoalMl - log.hydrationMl)),
                Txt(R.string.upd_waiting, todayBuddy().name), needsAction = true
            )
        )
        if (log.meals.isEmpty()) add(
            Update(UpdateKind.MEALS, Txt(R.string.upd_no_meals), Txt(R.string.upd_first_bento), needsAction = false)
        )
        if (!reminders.enabled) add(
            Update(
                UpdateKind.REMINDERS, Txt(R.string.upd_reminders_off),
                Txt(R.string.upd_reminders_text, todayBuddy().name), needsAction = false
            )
        )
    }
}
