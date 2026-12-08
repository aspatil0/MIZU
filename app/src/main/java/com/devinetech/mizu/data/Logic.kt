package com.devinetech.mizu.data

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Children get water + "healthy plate" tracking, never calorie targets. */
val Profile.isKid: Boolean get() = age < 14

object Targets {
    fun waterMl(p: Profile): Int {
        val base = if (p.isKid) {
            if (p.age < 9) 1300 else if (p.sex == Sex.MALE) 1900 else 1700
        } else {
            (p.weightKg * 35).roundToInt()
        }
        val total = base + p.activity.extraWaterMl + p.climate.extraWaterMl
        return ((total / 50.0).roundToInt() * 50).coerceIn(1000, 5000)
    }

    /** Mifflin–St Jeor resting energy. */
    private fun bmr(p: Profile): Double =
        10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age + if (p.sex == Sex.MALE) 5 else -161

    fun upkeepKcal(p: Profile): Int = ((bmr(p) * p.activity.factor) / 10).roundToInt() * 10

    fun kcal(p: Profile): Int {
        val tdee = bmr(p) * p.activity.factor
        val adjusted = when (p.goal) {
            Goal.LOSE -> tdee - 450
            Goal.MAINTAIN -> tdee
            Goal.BUILD -> tdee + 300
        }
        val floor = if (p.sex == Sex.MALE) 1500.0 else 1200.0
        return (max(adjusted, floor) / 10).roundToInt() * 10
    }

    fun proteinG(p: Profile): Int {
        val perKg = when (p.goal) { Goal.LOSE -> 1.8; Goal.MAINTAIN -> 1.4; Goal.BUILD -> 2.0 }
        return (p.weightKg * perKg).roundToInt()
    }
}

// ---------- Day helpers ----------

val DayLog.hydrationMl: Int get() = water.sumOf { it.hydrationMl }
val DayLog.kcal: Int get() = meals.sumOf { it.kcal }
val DayLog.proteinG: Int get() = meals.sumOf { it.proteinG }

/**
 * The one test for "is this day done?": its water goal was reached. Streaks, week dots, History
 * ticks and reminders all use it. [DayLog.goalReachedAt] keeps the result, so changing the goal
 * later can't undo a finished day.
 */
val DayLog.isDone: Boolean get() = goalReachedAt != null || (waterGoalMl > 0 && hydrationMl >= waterGoalMl)

/** How full the buddy is, from 0 to 1. A finished day is always full. */
val DayLog.waterProgress: Float
    get() = when {
        isDone -> 1f
        waterGoalMl <= 0 -> 0f
        else -> (hydrationMl.toFloat() / waterGoalMl).coerceIn(0f, 1f)
    }

fun AppData.today(): LocalDate = LocalDate.now().plusDays(dayOffset.toLong())

/**
 * Back to the real date and the real Living icon. Settings used to have a Testing section that
 * could shift the date or pin an icon state; it's gone, so anyone left in one comes back.
 */
fun AppData.withoutTestTools(): AppData =
    if (dayOffset == 0 && livingTest == null) this else copy(dayOffset = 0, livingTest = null)
fun AppData.todayKey(): String = today().toString()
fun AppData.todayLog(): DayLog? = days[todayKey()]

/**
 * The next daily buddy this user can collect. Once there are none left, the crew takes turns.
 * Legendary buddies are never handed out here: only a streak unlocks them.
 */
fun AppData.nextCharacterId(): String {
    Buddies.daily.firstOrNull { it.id !in collected && canCollect(it) }?.let { return it.id }
    val crew = Buddies.all.filter { it.id in collected }
    return crew[days.size % crew.size].id
}

/** The buddy being filled today. */
fun AppData.todayBuddy(): Buddy = Buddies.byId(todayLog()?.characterId ?: nextCharacterId())

/** Creates today's log (with a new buddy if the last one was collected). */
fun AppData.withToday(): AppData {
    val p = profile ?: return this
    val key = todayKey()
    if (days.containsKey(key)) return this
    val log = DayLog(
        date = key,
        characterId = nextCharacterId(),
        waterGoalMl = Targets.waterMl(p),
        kcalGoal = Targets.kcal(p)
    )
    return copy(days = days + (key to log))
}

/**
 * Saves the profile and updates today's goals. Once today's goal is reached, its water goal
 * stays as it was, and the new one starts tomorrow.
 */
fun AppData.withProfile(p: Profile, now: Long = System.currentTimeMillis()): AppData {
    val d = copy(profile = p).withToday()
    val log = d.todayLog() ?: return d
    val updated = log.copy(
        waterGoalMl = if (log.isDone) log.waterGoalMl else Targets.waterMl(p),
        kcalGoal = Targets.kcal(p)
    )
    return d.copy(days = d.days + (log.date to updated)).withUnlocks(now)
}

// ---------- Ranks ----------

data class Rank(val name: String, val minStreak: Int, val perk: String)

val RANKS = listOf(
    Rank("Recruit", 0, "Your journey begins"),
    Rank("Warrior", 3, "3-day streak"),
    Rank("Soldier", 7, "7-day streak"),
    Rank("Samurai", 21, "21-day streak"),
    Rank("Shogun", 50, "50-day streak"),
    Rank("Legend", 100, "100-day streak")
)

fun rankFor(streak: Int): Rank = RANKS.last { streak >= it.minStreak }
fun nextRank(streak: Int): Rank? = RANKS.firstOrNull { it.minStreak > streak }

// ---------- Badges (see Badges.kt) ----------

data class Badge(val id: String, val name: String, val desc: String, val earned: Boolean)

/** Like buddies, badges are never taken away: [AppData.badgeDates] remembers each one. */
fun AppData.badges(): List<Badge> {
    val now = qualifyingBadges().toSet()
    return BADGES.map { Badge(it.id, it.name, it.howTo, it.id in badgeDates || it.id in now) }
}

// ---------- Points (see Leaderboard.kt) ----------

fun DayLog.points(): Int {
    val base = min(water.size, 12) * 10 + min(meals.size, 6) * 25
    return if (isDone) base * 2 else base
}
