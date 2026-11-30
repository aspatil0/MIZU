package com.devinetech.mizu.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.removeMeal
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.data.withUnlocks
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MizuViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MizuRepository(app)

    /** null while the first read from disk is in flight. */
    val data: StateFlow<AppData?> = repo.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init { ensureToday() }

    /** Call on resume too, so a new day starts after midnight. */
    fun ensureToday() = update { it.withToday().withUnlocks() }

    fun saveProfile(p: Profile) = update { d ->
        val withProfile = d.copy(profile = p)
        val key = withProfile.todayKey()
        val log = withProfile.days[key]
        val refreshed = if (log != null) {
            val goals = log.copy(waterGoalMl = Targets.waterMl(p), kcalGoal = Targets.kcal(p))
            withProfile.copy(days = withProfile.days + (key to goals))
        } else withProfile
        refreshed.withToday().withUnlocks()
    }

    fun addWater(drink: Drink, ml: Int) = update { it.logWater(drink, ml) }

    fun undoWater() = update { it.undoWater() }

    fun addMeal(type: MealType, name: String, kcal: Int, proteinG: Int) =
        update { it.logMeal(type, name, kcal, proteinG) }

    fun removeMeal(id: Long) = update { it.removeMeal(id) }

    fun setFillTheme(theme: FillTheme) = update { it.copy(fillTheme = theme) }

    /** The oldest waiting celebration has been shown. */
    fun revealShown() = update { it.copy(pendingReveals = it.pendingReveals.drop(1)) }

    // ---- Testing helpers (Settings → Testing) ----
    fun nextDay() = update { it.copy(dayOffset = it.dayOffset + 1).withToday() }

    fun backToRealDate() = update { it.copy(dayOffset = 0).withToday() }

    fun resetAll() = update { AppData() }

    private fun update(transform: (AppData) -> AppData) {
        viewModelScope.launch { repo.update(transform) }
    }
}
