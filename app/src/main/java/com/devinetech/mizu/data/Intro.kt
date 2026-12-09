package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R

/*
 * The intro: four pages before the goal setup. Keep it true to the app (no made-up numbers or
 * reviews) and free of health claims: page 3 states plain facts and names where they come from.
 * It's shown before we know the user's age, so it never mentions calories or weight, and nothing
 * tried in it is saved (the style picked on page 2 is only carried into sign-up's look step).
 */

/** The four pages, in order: a two-tone headline ([first], [second]) and a line of body text. */
enum class IntroPage(@StringRes val first: Int, @StringRes val second: Int, @StringRes val body: Int) {
    SIP(R.string.intro_sip_a, R.string.intro_sip_b, R.string.intro_sip_body),
    STYLES(R.string.intro_styles_a, R.string.intro_styles_b, R.string.intro_styles_body),
    MATTERS(R.string.intro_matters_a, R.string.intro_matters_b, R.string.intro_matters_body),
    WAY(R.string.intro_way_a, R.string.intro_way_b, R.string.intro_way_body)
}

/** One of page 3's facts, the place on the body it points at (0 to 1 across the picture, or null), and its source. */
class BodyFact(@StringRes val text: Int, @StringRes val source: Int, val spotX: Float?, val spotY: Float?)

object IntroFacts {
    val all = listOf(
        BodyFact(R.string.intro_fact_kidneys, R.string.intro_src_kidneys, 0.44f, 0.70f),
        BodyFact(R.string.intro_fact_brain, R.string.intro_src_brain, 0.50f, 0.12f),
        BodyFact(R.string.intro_fact_temp, R.string.intro_src_temp, 0.50f, 0.42f),
        BodyFact(R.string.intro_fact_food, R.string.intro_src_food, null, null)
    )
}

/** Page 1's demo: a 2,000 ml goal reached with eight glasses of 250 ml. */
const val INTRO_GOAL_ML = 2000
const val INTRO_GLASS_ML = 250

/**
 * The points the demo's goal day would really earn, worked out by the app's own rule
 * ([DayLog.points]), so the demo never shows a made-up number.
 */
fun introDemoPoints(): Int {
    val glasses = INTRO_GOAL_ML / INTRO_GLASS_ML
    val day = DayLog(
        date = "2026-01-01", characterId = "mizu", waterGoalMl = INTRO_GOAL_ML, kcalGoal = 0,
        water = List(glasses) { WaterEntry(it + 1L, it + 1L, "water", INTRO_GLASS_ML, INTRO_GLASS_ML) }
    )
    return day.points()
}
