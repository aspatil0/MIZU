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
