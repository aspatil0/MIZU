package com.devinetech.mizu.data

import com.devinetech.mizu.R

/** The guide page's title in the app's language. */
val GuidePage.titleTxt: Txt
    get() = Txt(
        when (this) {
            GuidePage.FILL -> R.string.guide_fill_title
            GuidePage.DRINKS -> R.string.guide_drinks_title
            GuidePage.STREAKS -> R.string.guide_streaks_title
            GuidePage.MEALS -> R.string.guide_meals_title
        }
    )

val GuidePage.textTxt: Txt
    get() = when (this) {
        GuidePage.FILL -> Txt(R.string.guide_fill_text)
        GuidePage.DRINKS -> Txt(R.string.guide_drinks_text)
        GuidePage.STREAKS -> Txt(R.string.guide_streaks_text, Premium.NONE.buddies)
        GuidePage.MEALS -> Txt(R.string.guide_meals_text)
    }

/** Focus's versions ([GuidePage.focusTitle]), in the app's language. */
fun GuidePage.titleTxt(focus: Boolean): Txt = when {
    !focus -> titleTxt
    this == GuidePage.FILL -> Txt(R.string.focus_guide_fill_title)
    this == GuidePage.STREAKS -> Txt(R.string.focus_guide_streaks_title)
    else -> titleTxt
}

fun GuidePage.textTxt(focus: Boolean): Txt = when {
    !focus -> textTxt
    this == GuidePage.FILL -> Txt(R.string.focus_guide_fill_text)
    this == GuidePage.STREAKS -> Txt(R.string.focus_guide_streaks_text)
    this == GuidePage.MEALS -> Txt(R.string.focus_guide_meals_text)
    else -> textTxt
}

/** [guestWarning] in the app's language. */
fun guestWarningTxt(canCreateAccount: Boolean): Txt =
    Txt(if (canCreateAccount) R.string.guest_risk_create else R.string.guest_risk)

/** The names of the profile choices in the app's language. Their own labels stay English. */
val Sex.nameRes: Int get() = if (this == Sex.MALE) R.string.sex_male else R.string.sex_female

val Goal.nameRes: Int
    get() = when (this) {
        Goal.LOSE -> R.string.goal_lose
        Goal.MAINTAIN -> R.string.goal_maintain
        Goal.BUILD -> R.string.goal_build
    }

val Activity.nameRes: Int
    get() = when (this) {
        Activity.LIGHT -> R.string.act_light
        Activity.MODERATE -> R.string.act_moderate
        Activity.INTENSE -> R.string.act_intense
    }

val Activity.subRes: Int
    get() = when (this) {
        Activity.LIGHT -> R.string.act_light_sub
        Activity.MODERATE -> R.string.act_moderate_sub
        Activity.INTENSE -> R.string.act_intense_sub
    }

val Climate.nameRes: Int get() = if (this == Climate.MILD) R.string.climate_mild else R.string.climate_hot

val AppTheme.nameRes: Int
    get() = when (this) {
        AppTheme.LIGHT -> R.string.theme_light
        AppTheme.DARK -> R.string.theme_dark
        AppTheme.SYSTEM -> R.string.theme_system
    }

val Rarity.nameRes: Int
    get() = when (this) {
        Rarity.COMMON -> R.string.rarity_common
        Rarity.RARE -> R.string.rarity_rare
        Rarity.EPIC -> R.string.rarity_epic
        Rarity.LEGENDARY -> R.string.rarity_legendary
    }

val FillTheme.nameRes: Int
    get() = when (this) {
        FillTheme.BUDDY -> R.string.fill_buddy
        FillTheme.TREE -> R.string.fill_tree
        FillTheme.BODY -> R.string.fill_body
    }

val FillTheme.subRes: Int
    get() = when (this) {
        FillTheme.BUDDY -> R.string.fill_buddy_sub
        FillTheme.TREE -> R.string.fill_tree_sub
        FillTheme.BODY -> R.string.fill_body_sub
    }
