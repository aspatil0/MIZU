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
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.removeMeal
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.data.withUnlocks
import com.devinetech.mizu.notifications.Notifier
import com.devinetech.mizu.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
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

    fun addWater(drink: Drink, ml: Int) {
        viewModelScope.launch {
            val data = repo.update { it.logWater(drink, ml) }
            ReminderScheduler.restartWaterTimer(getApplication(), data)
        }
    }

    fun undoWater() = update { it.undoWater() }

    fun addMeal(type: MealType, name: String, kcal: Int, proteinG: Int) =
        update { it.logMeal(type, name, kcal, proteinG) }

    fun removeMeal(id: Long) = update { it.removeMeal(id) }

    fun setFillTheme(theme: FillTheme) = update { it.copy(fillTheme = theme) }

    // ---- Reminders ----

    fun setReminders(settings: ReminderSettings) {
        viewModelScope.launch {
            val before = data.value?.reminders
            val after = repo.update { it.copy(reminders = settings) }
            val restart = before?.enabled != settings.enabled || before.intervalMin != settings.intervalMin
            ReminderScheduler.sync(getApplication(), after, restartWater = restart)
        }
    }

    /** Makes sure the scheduled jobs match the settings. Call when the app opens. */
    fun syncReminders() {
        viewModelScope.launch {
            ReminderScheduler.sync(getApplication(), repo.update { it.withToday() }, restartWater = false)
        }
    }

    fun sendTestReminder() {
        viewModelScope.launch {
            Notifier(getApplication(), repo).showWater(repo.update { it.withToday() })
        }
    }

    fun reminderIntroShown() = update { it.copy(reminderIntroSeen = true) }

    private val _mealToOpen = MutableStateFlow<MealType?>(null)

    /** Set when a notification's "+ Meal" button opened the app. */
    val mealToOpen: StateFlow<MealType?> = _mealToOpen

    fun requestMeal(type: MealType) { _mealToOpen.value = type }
    fun mealOpened() { _mealToOpen.value = null }

    /** The oldest waiting celebration has been shown. */
    fun revealShown() = update { it.copy(pendingReveals = it.pendingReveals.drop(1)) }

    // ---- Testing helpers (Settings → Testing) ----
    fun nextDay() = update { it.copy(dayOffset = it.dayOffset + 1).withToday() }

    fun backToRealDate() = update { it.copy(dayOffset = 0).withToday() }

    fun resetAll() {
        viewModelScope.launch {
            ReminderScheduler.sync(getApplication(), repo.update { AppData() }, restartWater = false)
            Notifier(getApplication(), repo).cancelAll()
        }
    }

    private fun update(transform: (AppData) -> AppData) {
        viewModelScope.launch { repo.update(transform) }
    }
}
