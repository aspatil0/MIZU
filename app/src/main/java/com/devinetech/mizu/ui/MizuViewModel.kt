package com.devinetech.mizu.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.withToday
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface MizuEvent {
    data class GoalReached(val characterId: String) : MizuEvent
}

class MizuViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = MizuRepository(app)

    /** null while the first read from disk is in flight. */
    val data: StateFlow<AppData?> = repo.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _events = MutableSharedFlow<MizuEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<MizuEvent> = _events

    init { ensureToday() }

    /** Call on resume too, so a new day starts after midnight. */
    fun ensureToday() {
        viewModelScope.launch { repo.update { it.withToday() } }
    }

    fun saveProfile(p: Profile) {
        viewModelScope.launch {
            repo.update { d ->
                val withProfile = d.copy(profile = p)
                val key = withProfile.todayKey()
                val log = withProfile.days[key]
                val refreshed = if (log != null) {
                    withProfile.copy(
                        days = withProfile.days + (key to log.copy(
                            waterGoalMl = Targets.waterMl(p),
                            kcalGoal = Targets.kcal(p)
                        ))
                    )
                } else withProfile
                refreshed.withToday()
            }
        }
    }

    fun addWater(drink: Drink, ml: Int) {
        viewModelScope.launch {
            var unlocked: String? = null
            repo.update { d ->
                val key = d.todayKey()
                val log = d.days[key] ?: return@update d
                val now = System.currentTimeMillis()
                val entry = WaterEntry(
                    id = System.nanoTime(),
                    time = now,
                    drinkId = drink.id,
                    ml = ml,
                    hydrationMl = (ml * drink.factor).roundToInt()
                )
                var newLog = log.copy(water = log.water + entry)
                var collected = d.collected
                if (newLog.goalReachedAt == null && newLog.hydrationMl >= newLog.waterGoalMl) {
                    newLog = newLog.copy(goalReachedAt = now)
                    if (log.characterId !in collected) collected = collected + log.characterId
                    unlocked = log.characterId
                }
                d.copy(days = d.days + (key to newLog), collected = collected)
            }
            unlocked?.let { _events.emit(MizuEvent.GoalReached(it)) }
        }
    }

    fun undoWater() = updateToday { it.copy(water = it.water.dropLast(1)) }

    fun addMeal(type: MealType, name: String, kcal: Int, proteinG: Int) = updateToday {
        it.copy(
            meals = it.meals + MealEntry(
                id = System.nanoTime(),
                time = System.currentTimeMillis(),
                type = type,
                name = name.trim(),
                kcal = kcal.coerceAtLeast(0),
                proteinG = proteinG.coerceAtLeast(0)
            )
        )
    }

    fun removeMeal(id: Long) = updateToday { log -> log.copy(meals = log.meals.filterNot { it.id == id }) }

    // ---- Testing helpers (Settings → Testing) ----
    fun nextDay() {
        viewModelScope.launch { repo.update { it.copy(dayOffset = it.dayOffset + 1).withToday() } }
    }

    fun backToRealDate() {
        viewModelScope.launch { repo.update { it.copy(dayOffset = 0).withToday() } }
    }

    fun resetAll() {
        viewModelScope.launch { repo.update { AppData() } }
    }

    private fun updateToday(transform: (DayLog) -> DayLog) {
        viewModelScope.launch {
            repo.update { d ->
                val key = d.todayKey()
                val log = d.days[key] ?: return@update d
                d.copy(days = d.days + (key to transform(log)))
            }
        }
    }
}
