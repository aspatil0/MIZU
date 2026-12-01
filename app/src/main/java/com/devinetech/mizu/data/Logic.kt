package com.devinetech.mizu.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.IsoFields
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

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

/** A streak day = water goal hit AND at least two meals logged. */
val DayLog.isComplete: Boolean get() = hydrationMl >= waterGoalMl && meals.size >= 2

fun AppData.today(): LocalDate = LocalDate.now().plusDays(dayOffset.toLong())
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

// ---------- Streaks ----------

fun AppData.currentStreak(): Int {
    val done = days.values.filter { it.isComplete }.map { it.date }.toSet()
    var day = today()
    if (day.toString() !in done) day = day.minusDays(1)   // today still in progress
    var n = 0
    while (day.toString() in done) { n++; day = day.minusDays(1) }
    return n
}

fun AppData.bestStreak(): Int {
    val dates = days.values.filter { it.isComplete }.map { LocalDate.parse(it.date) }.sorted()
    var best = 0
    var run = 0
    var prev: LocalDate? = null
    for (d in dates) {
        run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
        best = max(best, run)
        prev = d
    }
    return max(best, currentStreak())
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

// ---------- Badges ----------

data class Badge(val id: String, val name: String, val desc: String, val earned: Boolean)

private fun hourOf(millis: Long): Int = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).hour

fun AppData.badges(): List<Badge> {
    val logs = days.values
    val waterDays = logs.count { it.goalReachedAt != null }
    return listOf(
        Badge("first_sip", "First Sip", "Log your first drink", logs.any { it.water.isNotEmpty() }),
        Badge("early_bird", "Early Bird", "Drink water before 8 AM", logs.any { l -> l.water.any { hourOf(it.time) < 8 } }),
        Badge("full_bento", "Full Bento", "Log all 4 meals in a day",
            logs.any { l -> MealType.entries.all { t -> l.meals.any { it.type == t } } }),
        Badge("hydro_hero", "Hydro Hero", "Hit your water goal 7 times", waterDays >= 7),
        Badge("collector", "Collector", "Collect 3 buddies", collected.size >= 3),
        Badge("iron_will", "Iron Will", "Reach a 14-day streak", bestStreak() >= 14)
    )
}

// ---------- Points & leaderboard ----------

fun DayLog.points(): Int {
    val base = min(water.size, 12) * 10 + min(meals.size, 6) * 25
    return if (isComplete) base * 2 else base
}

fun AppData.weeklyPoints(): Int {
    val t = today()
    return (0..6).sumOf { days[t.minusDays(it.toLong()).toString()]?.points() ?: 0 }
}

data class Player(val name: String, val points: Int, val rank: String, val streak: Int, val isYou: Boolean)

private val DEMO_NAMES = listOf(
    "Kabir", "Riya", "Sneha", "Arjun", "Meera", "Ishaan", "Tanvi", "Rohan",
    "Zara", "Dev", "Ananya", "Vihaan", "Pooja", "Aarav"
)

/**
 * Local demo leaderboard. Players are generated per week + scope so the board
 * feels alive offline. Replace with a server call later.
 */
fun AppData.leaderboard(scope: Int): List<Player> {
    val week = today().get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
    val rnd = Random(week * 31 + scope * 977)
    val count = when (scope) { 0 -> 6; 1 -> 9; else -> 11 }
    val others = DEMO_NAMES.shuffled(rnd).take(count).map { n ->
        val s = rnd.nextInt(0, 45)
        Player(n, rnd.nextInt(250, 2300), rankFor(s).name, s, false)
    }
    val me = Player(
        name = profile?.name?.ifBlank { "You" } ?: "You",
        points = weeklyPoints(),
        rank = rankFor(bestStreak()).name,
        streak = currentStreak(),
        isYou = true
    )
    return (others + me).sortedByDescending { it.points }
}
