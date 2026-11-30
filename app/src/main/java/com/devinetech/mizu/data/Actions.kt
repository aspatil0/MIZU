package com.devinetech.mizu.data

import kotlin.math.roundToInt

/*
 * Everything a user can do to today's log. The app and the notification buttons both use these,
 * so the rules (including unlocks) are the same everywhere.
 */

fun AppData.logWater(drink: Drink, ml: Int, now: Long = System.currentTimeMillis()): AppData =
    updateToday(now) {
        it.copy(
            water = it.water + WaterEntry(
                id = System.nanoTime(),
                time = now,
                drinkId = drink.id,
                ml = ml,
                hydrationMl = (ml * drink.factor).roundToInt()
            )
        )
    }

fun AppData.undoWater(now: Long = System.currentTimeMillis()): AppData =
    updateToday(now) { it.copy(water = it.water.dropLast(1)) }

fun AppData.logMeal(
    type: MealType, name: String, kcal: Int, proteinG: Int, now: Long = System.currentTimeMillis()
): AppData = updateToday(now) {
    it.copy(
        meals = it.meals + MealEntry(
            id = System.nanoTime(),
            time = now,
            type = type,
            name = name.trim(),
            kcal = kcal.coerceAtLeast(0),
            proteinG = proteinG.coerceAtLeast(0)
        )
    )
}

fun AppData.removeMeal(id: Long, now: Long = System.currentTimeMillis()): AppData =
    updateToday(now) { log -> log.copy(meals = log.meals.filterNot { it.id == id }) }

private fun AppData.updateToday(now: Long, transform: (DayLog) -> DayLog): AppData {
    // A notification can be the first thing to touch a new day, so create the day if needed.
    val d = withToday()
    val key = d.todayKey()
    val log = d.days[key] ?: return this
    return d.copy(days = d.days + (key to transform(log))).withUnlocks(now)
}

/**
 * Collects today's buddy once the water goal is reached, plus (with Pro) any Legendary buddy
 * the best streak has earned. New buddies also join [AppData.pendingReveals], so the celebration plays
 * the next time the app is open, even if the goal was finished from a notification.
 *
 * It only ever adds: undoing a drink or breaking a streak never takes a buddy away.
 */
fun AppData.withUnlocks(now: Long = System.currentTimeMillis()): AppData {
    var d = this
    val key = todayKey()
    val log = days[key]
    if (log != null && log.goalReachedAt == null && log.hydrationMl >= log.waterGoalMl) {
        d = d.copy(
            days = d.days + (key to log.copy(goalReachedAt = now)),
            collected = (d.collected + log.characterId).distinct(),
            pendingReveals = d.pendingReveals + log.characterId
        )
    }
    val best = d.bestStreak()
    val earned = Buddies.legendary
        .filter { best >= (it.streakDays ?: Int.MAX_VALUE) && it.id !in d.collected && d.canCollect(it) }
        .map { it.id }
    return if (earned.isEmpty()) d
    else d.copy(collected = d.collected + earned, pendingReveals = d.pendingReveals + earned)
}
