package com.devinetech.mizu.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

/*
 * Coins, shared by Pro's Today and Mori's Grove shop: +1 for each day the water goal is reached,
 * +5 for each Mori tree that becomes a full tree, and minus whatever the shop costs. Coins are only
 * ever earned: never bought with money or a package.
 *
 * Like Mori, the balance and its history are worked out ([coinState]) from the day history
 * (DayLog.isDone), the forest and the purchases, never added up in a saved counter. So a coin can't
 * be awarded twice (not even by two phones), undoing a drink below the goal takes that day's coin
 * back by itself, and every past goal day counts from the start. What is saved ([Coins]) is only
 * what can't be worked out: coins kept after an undo because they were already spent, and which
 * awards have been announced. This is the only place coins are worked out.
 */

/** Coins for reaching the day's water goal, and for a tree becoming a full tree. */
const val GOAL_COINS = 1
const val TREE_COINS = 5

/** What's saved for coins. Everything else is worked out by [coinState]. Only add fields, with defaults. */
@Serializable
data class Coins(
    /**
     * Days (ISO) whose goal coin is kept although the goal was undone: it had been spent already,
     * and the balance never goes below 0.
     */
    val kept: List<String> = emptyList(),
    /** Coins have started for this user (the backfill below has been worked out). */
    val started: Boolean = false,
    /** The coins from past goal days and trees when coins started, announced once. 0 = nothing to say. */
    val backfill: Int = 0,
    val backfillShown: Boolean = false,
    /** Goal-day coins already announced ("+1 coin · Goal reached"). Trees use Mori.treesSeen. */
    val goalsSeen: Int = 0
)

/** Why coins came or went. */
enum class CoinReason { GOAL, TREE, LAND, SPECIES }

/**
 * One line of the history: when, why, how much (+ or −) and the balance after it. [item] is the
 * land or tree species bought, or the species of the tree that grew.
 */
data class CoinEntry(val at: Long, val date: LocalDate, val reason: CoinReason, val amount: Int, val item: String?, val balance: Int)

/** The coins on a given day. [history] is oldest first. */
data class CoinState(val balance: Int, val earned: Int, val spent: Int, val goalCoins: Int, val trees: Int, val history: List<CoinEntry>)

/** What kind of purchase [item] is, or null if the shop doesn't sell it. */
private fun reasonOf(item: String): CoinReason? = when {
    MoriLand.entries.any { it.item == item } -> CoinReason.LAND
    MoriSpecies.entries.any { it.item == item } -> CoinReason.SPECIES
    else -> null
}

/** The coins on [today]: every goal day, every full tree, every purchase, in time order. */
fun AppData.coinState(
    today: LocalDate = today(), zone: ZoneId = ZoneId.systemDefault(), forest: MoriForest = forest(today, zone)
): CoinState {
    fun dayStart(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
    fun reachedAt(date: LocalDate) = days[date.toString()]?.goalReachedAt ?: (dayStart(date.plusDays(1)) - 1)

    class Event(val at: Long, val date: LocalDate, val reason: CoinReason, val amount: Int, val item: String?)
    val events = mutableListOf<Event>()
    val goals = goalDates(today)
    val goalSet = goals.toSet()
    goals.forEach { events += Event(reachedAt(it), it, CoinReason.GOAL, GOAL_COINS, null) }
    coins.kept.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        .filter { it !in goalSet && it <= today }
        .forEach { events += Event(dayStart(it), it, CoinReason.GOAL, GOAL_COINS, null) }
    forest.plants.forEach { p ->
        val full = p.fullOn ?: return@forEach
        // Just after that day's goal coin, so the history reads in the order it happened.
        events += Event(reachedAt(full) + 1, full, CoinReason.TREE, TREE_COINS, p.species.id)
    }
    mori.bought.distinctBy { it.item }.forEach { buy ->
        val reason = reasonOf(buy.item) ?: return@forEach
        // What it cost when it was bought: a later price change never changes anyone's coins.
        val price = buy.paid()
        if (price == 0) return@forEach
        val date = Instant.ofEpochMilli(buy.at).atZone(zone).toLocalDate()
        events += Event(buy.at, date, reason, -price, buy.item.substringAfter('/'))
    }
    events.sortWith(compareBy<Event>({ it.at }, { it.reason.ordinal }))

    var balance = 0
    val history = events.map { e ->
        balance += e.amount
        CoinEntry(e.at, e.date, e.reason, e.amount, e.item, balance)
    }
    val earned = events.filter { it.amount > 0 }.sumOf { it.amount }
    val spent = -events.filter { it.amount < 0 }.sumOf { it.amount }
    return CoinState(
        // Two phones could each spend the same coins offline: both purchases are kept, and the
        // balance stays at 0 until new coins pay for them. It never shows below 0.
        balance = (earned - spent).coerceAtLeast(0),
        earned = earned, spent = spent,
        goalCoins = events.count { it.reason == CoinReason.GOAL },
        trees = forest.trees,
        history = history
    )
}

/** Whether there are coins enough for [price]. */
fun AppData.canAfford(price: Int, state: CoinState = coinState()): Boolean = state.balance >= price

// ---------- Undo, start, announcements ----------

/**
 * After an undo: if [before] had today's goal and this hasn't any more, today's coin goes, unless
 * it was already spent. Then it's kept, so the balance never goes below 0.
 */
fun AppData.withGoalCoinChecked(before: AppData): AppData {
    val day = todayKey()
    val wasDone = before.days[day]?.isDone == true
    val isDone = days[day]?.isDone == true
    if (!wasDone || isDone || day in coins.kept) return this
    val after = coinState()
    return if (after.earned - after.spent >= 0) this else copy(coins = coins.copy(kept = coins.kept + day))
}

/**
 * Starts coins once there's a profile: everything earned so far (+1 for every past goal day, +5 for
 * every full tree) is in the balance from the start, and announced once with one summary.
 */
fun AppData.withCoinsStart(): AppData {
    if (profile == null || coins.started) return this
    val state = coinState()
    return copy(
        coins = coins.copy(started = true, backfill = state.earned, backfillShown = state.earned == 0, goalsSeen = state.goalCoins),
        mori = mori.copy(treesSeen = maxOf(mori.treesSeen, state.trees))
    )
}

/** New coins to announce: goal days and trees since the last announcement. */
data class CoinNews(val goals: Int, val trees: Int) {
    val coins: Int get() = goals * GOAL_COINS + trees * TREE_COINS
    val isEmpty: Boolean get() = goals <= 0 && trees <= 0
}

fun AppData.coinNews(state: CoinState = coinState()): CoinNews =
    CoinNews((state.goalCoins - coins.goalsSeen).coerceAtLeast(0), (state.trees - mori.treesSeen).coerceAtLeast(0))

/** Everything up to [state] has been announced. Counts never go down, so nothing is announced twice. */
fun AppData.withCoinsSeen(state: CoinState): AppData = copy(
    coins = coins.copy(goalsSeen = maxOf(coins.goalsSeen, state.goalCoins), backfillShown = true),
    mori = mori.copy(treesSeen = maxOf(mori.treesSeen, state.trees))
)

/** The summary for coins from before they started, if it's still to be shown. */
val AppData.coinBackfillToShow: Int get() = if (coins.started && !coins.backfillShown) coins.backfill else 0

// ---------- Joining two copies ----------

/** Joins two copies: every kept coin, and the most announced. Nothing is awarded twice by a join. */
fun Coins.joinedWith(other: Coins): Coins = Coins(
    kept = (kept + other.kept).distinct().sorted(),
    started = started || other.started,
    backfill = maxOf(backfill, other.backfill),
    backfillShown = backfillShown || other.backfillShown,
    goalsSeen = maxOf(goalsSeen, other.goalsSeen)
)
