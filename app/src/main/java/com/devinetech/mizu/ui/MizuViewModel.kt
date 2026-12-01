package com.devinetech.mizu.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devinetech.mizu.BuildConfig
import com.devinetech.mizu.billing.LocalEntitlementRepository
import com.devinetech.mizu.billing.ProOffer
import com.devinetech.mizu.billing.ProPlan
import com.devinetech.mizu.billing.PurchaseResult
import com.devinetech.mizu.billing.createEntitlements
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.WaterCheck
import com.devinetech.mizu.data.WaterResult
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.removeMeal
import com.devinetech.mizu.data.tryLogWater
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withProfile
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.data.withUnlocks
import com.devinetech.mizu.notifications.Notifier
import com.devinetech.mizu.notifications.ReminderScheduler
import com.devinetech.mizu.ui.screens.WaterPrompt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MizuViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MizuRepository(app)
    private val entitlements = createEntitlements(repo)

    /** null while the first read from disk is in flight. */
    val data: StateFlow<AppData?> = repo.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init { ensureToday() }

    /** Call on resume too, so a new day starts after midnight. */
    fun ensureToday() = update { it.withToday().withUnlocks() }

    fun saveProfile(p: Profile) = update { it.withProfile(p) }

    private val _waterPrompt = MutableStateFlow<WaterPrompt?>(null)

    /** A question or message about the last add, shown over any screen. */
    val waterPrompt: StateFlow<WaterPrompt?> = _waterPrompt

    fun addWater(drink: Drink, ml: Int, confirmed: Boolean = false) {
        viewModelScope.launch {
            var result: WaterResult? = null
            val data = repo.update { d -> d.tryLogWater(drink, ml, confirmed = confirmed).also { result = it }.data }
            when (result?.check) {
                WaterCheck.OK -> {
                    if (result?.crossedWarning == true) _waterPrompt.value = WaterPrompt.TooMuch
                    ReminderScheduler.restartWaterTimer(getApplication(), data)
                }
                WaterCheck.CONFIRM_BURST -> _waterPrompt.value = WaterPrompt.ConfirmBurst(drink, ml)
                WaterCheck.DAILY_CAP -> _waterPrompt.value = WaterPrompt.DailyCap
                WaterCheck.TOO_FAST, null -> Unit // an accidental double tap
            }
        }
    }

    fun confirmWater(prompt: WaterPrompt.ConfirmBurst) {
        _waterPrompt.value = null
        addWater(prompt.drink, prompt.ml, confirmed = true)
    }

    fun dismissWaterPrompt() { _waterPrompt.value = null }

    fun undoWater() = update { it.undoWater() }

    fun addMeal(type: MealType, name: String, kcal: Int, proteinG: Int) =
        update { it.logMeal(type, name, kcal, proteinG) }

    fun removeMeal(id: Long) = update { it.removeMeal(id) }

    fun setFillTheme(theme: FillTheme) = update { it.copy(fillTheme = theme) }

    // ---- Mizu Pro ----

    val proOffers: StateFlow<List<ProOffer>> =
        entitlements.offers.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The Pro test switch exists only in debug builds that use the local stand-in. */
    val canTestPro: Boolean get() = BuildConfig.DEBUG && entitlements is LocalEntitlementRepository

    fun setTestPro(unlocked: Boolean) {
        viewModelScope.launch {
            (entitlements as? LocalEntitlementRepository)?.setForTesting(unlocked)
            applyProToReminders()
        }
    }

    fun purchase(activity: Activity, plan: ProPlan, onResult: (PurchaseResult) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { entitlements.purchase(activity, plan) }
                .getOrElse { if (it is CancellationException) throw it else PurchaseResult.UNAVAILABLE }
            if (result == PurchaseResult.SUCCESS) applyProToReminders()
            onResult(result)
        }
    }

    fun restorePurchases(onResult: (PurchaseResult) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { entitlements.restore() }
                .getOrElse { if (it is CancellationException) throw it else PurchaseResult.UNAVAILABLE }
            if (result == PurchaseResult.SUCCESS) applyProToReminders()
            onResult(result)
        }
    }

    /** Custom intervals need Pro, so the water timer may have to change. */
    private suspend fun applyProToReminders() =
        ReminderScheduler.sync(getApplication(), repo.data.first(), restartWater = true)

    // ---- Reminders ----

    fun setReminders(settings: ReminderSettings) {
        viewModelScope.launch {
            val before = data.value?.reminders
            val after = repo.update { it.copy(reminders = settings) }
            val restart = before?.enabled != settings.enabled || before.intervalMin != settings.intervalMin
            ReminderScheduler.sync(getApplication(), after, restartWater = restart)
        }
    }

    /** Checks Pro, and makes sure the scheduled jobs match the settings. Call when the app opens. */
    fun onAppOpened() {
        viewModelScope.launch {
            runCatching { entitlements.refresh() }.onFailure { if (it is CancellationException) throw it }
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
            // Pro is something the user bought, not data they logged, so it survives a reset.
            val fresh = repo.update { AppData(proUnlocked = it.proUnlocked) }
            ReminderScheduler.sync(getApplication(), fresh, restartWater = false)
            Notifier(getApplication(), repo).cancelAll()
        }
    }

    private fun update(transform: (AppData) -> AppData) {
        viewModelScope.launch { repo.update(transform) }
    }
}
