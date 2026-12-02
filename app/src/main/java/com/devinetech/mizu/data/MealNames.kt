package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R

/** The meal's name in the app's language. [MealType.label] stays English for saved data and tests. */
@get:StringRes
val MealType.nameRes: Int
    get() = when (this) {
        MealType.BREAKFAST -> R.string.meal_breakfast
        MealType.LUNCH -> R.string.meal_lunch
        MealType.SNACKS -> R.string.meal_snacks
        MealType.DINNER -> R.string.meal_dinner
    }

/** A picture for each meal, shown beside its name. */
val MealType.emoji: String
    get() = when (this) {
        MealType.BREAKFAST -> "🍳"
        MealType.LUNCH -> "🍛"
        MealType.SNACKS -> "🍪"
        MealType.DINNER -> "🍲"
    }

/** The meal people are most likely to be logging at this hour, so Home's food menu opens on it. */
fun mealTypeAt(hour: Int): MealType = when (hour) {
    in 4..10 -> MealType.BREAKFAST
    in 11..15 -> MealType.LUNCH
    in 16..18 -> MealType.SNACKS
    else -> MealType.DINNER
}
