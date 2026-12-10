package com.devinetech.mizu.data

/*
 * Everything a user can do to today's log. The app and the notification buttons both use these,
 * so the rules (including unlocks) are the same everywhere.
 */

/** Logs a drink without checking any limits. The app and notifications use [tryLogWater]. */
fun AppData.logWater(drink: Drink, ml: Int, now: Long = System.currentTimeMillis()): AppData =
    updateToday(now) {
        it.copy(
            water = it.water + WaterEntry(
                id = System.nanoTime(),
                time = now,
                drinkId = drink.id,
                ml = ml,
                hydrationMl = drink.waterIn(ml)
            ),
            undosUsed = 0
        )
    }

/**
 * Removes the last drink, up to [WaterLimits.UNDO_STEPS] in a row. If that takes the day below
 * its goal, the day is open again. Its buddy stays.
 */
fun AppData.undoWater(now: Long = System.currentTimeMillis()): AppData = undoneWater(now).withGoalCoinChecked(this)

private fun AppData.undoneWater(now: Long): AppData =
    updateToday(now) { log ->
        if (log.undosLeft() == 0) return@updateToday log
        val fewer = log.copy(
            water = log.water.dropLast(1),
            undosUsed = log.undosUsed + 1,
            removed = log.removed + log.water.last().id
        )
        if (fewer.goalReachedAt != null && fewer.hydrationMl < fewer.waterGoalMl) {
            fewer.copy(goalReachedAt = null, rewarded = true)
        } else fewer
    }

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
    updateToday(now) { log ->
        if (log.meals.none { it.id == id }) log
        else log.copy(meals = log.meals.filterNot { it.id == id }, removed = log.removed + id)
    }

private fun AppData.updateToday(now: Long, transform: (DayLog) -> DayLog): AppData {
    // A notification can be the first thing to touch a new day, so create the day if needed.
    val d = withToday()
    val key = d.todayKey()
    val log = d.days[key] ?: return this
    return d.copy(days = d.days + (key to transform(log))).withUnlocks(now)
}

/**
 * Collects today's buddy once the water goal is reached, plus any Legendary buddy in the user's package that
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
        d = d.copy(days = d.days + (key to log.copy(goalReachedAt = now, rewarded = true)))
        if (!log.rewarded) d = d.copy(
            collected = (d.collected + log.characterId).distinct(),
            pendingReveals = d.pendingReveals + log.characterId
        )
    }
    val best = d.bestStreak()
    val earned = Buddies.legendary
        .filter { best >= (it.streakDays ?: Int.MAX_VALUE) && it.id !in d.collected && d.canCollect(it) }
        .map { it.id }
    if (earned.isNotEmpty()) {
        d = d.copy(collected = d.collected + earned, pendingReveals = d.pendingReveals + earned)
    }
    return d.withDates(now)
}

/**
 * What's left after "Reset all data". A package is something the user bought, so it stays. So
 * does the wait after wrong codes: otherwise a reset would be a way around it. The app then
 * opens on the Welcome screen. The guide is still there, under "How Mizu works".
 */
fun AppData.afterReset() = AppData(
    premium = premium,
    codeFails = codeFails,
    codeLockedUntil = codeLockedUntil,
    introSeen = true
)
