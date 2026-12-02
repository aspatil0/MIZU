package com.devinetech.mizu.data

import java.time.Instant
import java.time.ZoneId

/** Every limit on logging water. Change them here only. */
object WaterLimits {
    /** A second add this soon after the last one is treated as an accidental double tap. */
    const val DEBOUNCE_MS = 700L

    /** Adding more than [BURST_ML] within [BURST_WINDOW_MS] needs a "Did you really drink this?". */
    const val BURST_WINDOW_MS = 10 * 60_000L
    const val BURST_ML = 1500

    /** At this percentage of the goal, a gentle warning appears. */
    const val WARN_PERCENT = 200

    /** Nothing more is logged once a day's drinks would go over this. */
    const val DAILY_CAP_ML = 6000

    /** How many drinks in a row can be undone. Adding a drink starts the count again. */
    const val UNDO_STEPS = 5
}

enum class WaterCheck { OK, TOO_FAST, CONFIRM_BURST, DAILY_CAP }

/**
 * @property data the new state. It's unchanged unless [check] is OK.
 * @property crossedWarning true only for the drink that reaches [WaterLimits.WARN_PERCENT].
 */
data class WaterResult(val data: AppData, val check: WaterCheck, val crossedWarning: Boolean = false)

/** How much was drunk, whatever the drink. The safety limits use this, not the hydration value. */
val DayLog.drunkMl: Int get() = water.sumOf { it.ml }

/** The main number on screen. It never goes past the goal: see [extraMl]. */
val DayLog.shownMl: Int get() = hydrationMl.coerceAtMost(waterGoalMl)

/** Hydration beyond the goal. It's recorded, but shown separately. */
val DayLog.extraMl: Int get() = (hydrationMl - waterGoalMl).coerceAtLeast(0)

val DayLog.isOverWarning: Boolean
    get() = waterGoalMl > 0 && hydrationMl.toLong() * 100 >= waterGoalMl.toLong() * WaterLimits.WARN_PERCENT

/**
 * Whether a drink of [ml] can be logged now.
 *
 * @param confirmed the user has just answered "Yes" to the burst question.
 */
fun AppData.checkWater(ml: Int, now: Long, confirmed: Boolean = false): WaterCheck {
    // `in 0 until …` ignores times in the future, so moving the clock back can't block logging.
    val last = lastDrinkAt()
    if (!confirmed && last != null && now - last in 0 until WaterLimits.DEBOUNCE_MS) return WaterCheck.TOO_FAST

    if ((todayLog()?.drunkMl ?: 0) + ml > WaterLimits.DAILY_CAP_ML) return WaterCheck.DAILY_CAP

    if (!confirmed) {
        val recent = days.values.sumOf { log ->
            log.water.sumOf { w ->
                // Drinks the user has already confirmed don't count towards the next question.
                val counts = now - w.time in 0 until WaterLimits.BURST_WINDOW_MS && w.time > burstConfirmedAt
                if (counts) w.ml else 0
            }
        }
        if (recent + ml > WaterLimits.BURST_ML) return WaterCheck.CONFIRM_BURST
    }
    return WaterCheck.OK
}

/**
 * Logs a drink if the limits allow it. Call this inside `MizuRepository.update`, so the check
 * and the save happen together and very fast taps can't slip between them.
 */
fun AppData.tryLogWater(
    drink: Drink, ml: Int, now: Long = System.currentTimeMillis(), confirmed: Boolean = false,
    zone: ZoneId = ZoneId.systemDefault()
): WaterResult {
    val d = withToday()
    val check = d.checkWater(ml, now, confirmed)
    if (check != WaterCheck.OK || d.todayLog() == null) return WaterResult(this, check)
    val wasOver = d.todayLog()?.isOverWarning == true
    val at = Instant.ofEpochMilli(now).atZone(zone)
    val moodBefore = moodFor(d, at)
    val after = (if (confirmed) d.copy(burstConfirmedAt = now) else d).logWater(drink, ml, now)
        .withComeback(moodBefore, at)
    return WaterResult(after, check, crossedWarning = !wasOver && after.todayLog()?.isOverWarning == true)
}

/** How many more drinks can be undone right now. */
fun DayLog.undosLeft(): Int = (WaterLimits.UNDO_STEPS - undosUsed).coerceIn(0, water.size)
