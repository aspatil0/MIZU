package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

/*
 * Mori (森), Pro's forest. Every goal day plants one seed and grows every plant by one goal day.
 * A plant is a full tree after FULL_GOAL_DAYS goal days, and each full tree is one coin for the
 * Grove shop. Coins come only from trees: never from money or a package.
 *
 * Like the island, the forest itself is never saved. [forest] works it out from the day history
 * (DayLog.isDone) and the few things people choose, which are saved in [Mori]: when Mori started,
 * the species and plot picked for new seeds, what was bought and the plots' names. So a restore,
 * a reinstall or two phones joining their copies always give the same forest, a coin can't be
 * counted twice, and nothing that has grown can be lost. This is the only place it's worked out.
 */

/** How many goal days a plant needs to become a full tree. */
const val FULL_GOAL_DAYS = 15

/** Each plot is a 6 × 5 grid. */
const val PLOT_COLUMNS = 6
const val PLOT_ROWS = 5
const val PLOT_SPOTS = PLOT_COLUMNS * PLOT_ROWS

/** Existing users get a plant for each of their last goal days before Mori, up to this many. */
const val BACKFILL_MAX = 30

/** Full trees on a plot at which its stream appears. */
const val STREAM_TREES = 10

/** What's saved for Mori. Everything else is worked out by [forest]. Only add fields, with defaults. */
@Serializable
data class Mori(
    /** The day (ISO) Mori started for this user. Null until the app first opens with Mori. */
    val startDay: String? = null,
    /** The species and plot picked for new seeds, oldest first. The latest of each is in use. */
    val choices: List<MoriChoice> = emptyList(),
    /** Plots and species bought, by [MoriBuy.item]. */
    val bought: List<MoriBuy> = emptyList(),
    /** The names given to plots. The newest for each plot wins. */
    val names: List<MoriName> = emptyList(),
    /** The milestones already celebrated (see [moriMoments]). */
    val momentsSeen: List<String> = emptyList(),
    /** How many full trees have been announced ("A tree grew. +1 coin"). */
    val treesSeen: Int = 0
)

/** From [at] (epoch ms), new seeds are [species] and go to [plot]. Either can be null: unchanged. */
@Serializable
data class MoriChoice(val at: Long, val species: String? = null, val plot: String? = null)

/**
 * Something bought in the Grove shop: "plot/<id>" or "tree/<id>". [price] is what it cost, so a later
 * price change never changes anyone's coins; -1 for purchases saved before prices were recorded
 * (see ShopPrices.paid).
 */
@Serializable
data class MoriBuy(val item: String, val at: Long, val price: Int = -1)

@Serializable
data class MoriName(val plot: String, val name: String, val at: Long)

/** The plant stages, by goal days since planting. */
enum class MoriStage(val from: Int, @StringRes val nameRes: Int, @StringRes val inSentence: Int) {
    SEED(1, R.string.mori_stage_seed, R.string.mori_stage_seed_s),
    SPROUT(3, R.string.mori_stage_sprout, R.string.mori_stage_sprout_s),
    SAPLING(6, R.string.mori_stage_sapling, R.string.mori_stage_sapling_s),
    YOUNG(10, R.string.mori_stage_young, R.string.mori_stage_young_s),
    TREE(13, R.string.mori_stage_tree, R.string.mori_stage_tree_s),
    FULL(FULL_GOAL_DAYS, R.string.mori_stage_full, R.string.mori_stage_full_s)
}

fun moriStage(goalDays: Int): MoriStage = MoriStage.entries.last { goalDays >= it.from || it == MoriStage.SEED }

/** The trees. Never change an id: it's saved. Neem is free and the default. */
enum class MoriSpecies(val id: String, val price: Int, @StringRes val nameRes: Int) {
    NEEM("neem", ShopPrices.NEEM, R.string.mori_tree_neem),
    BANYAN("banyan", ShopPrices.BANYAN, R.string.mori_tree_banyan),
    PINE("pine", ShopPrices.PINE, R.string.mori_tree_pine),
    MAPLE("maple", ShopPrices.MAPLE, R.string.mori_tree_maple),
    BAMBOO("bamboo", ShopPrices.BAMBOO, R.string.mori_tree_bamboo),
    SAKURA("sakura", ShopPrices.SAKURA, R.string.mori_tree_sakura);

    val item: String get() = "tree/$id"

    companion object {
        fun byId(id: String?): MoriSpecies? = entries.firstOrNull { it.id == id }
    }
}

/** The plots. Everyone starts with HOME, a patch of dry land. Never change an id: it's saved. */
enum class MoriLand(val id: String, val price: Int, @StringRes val nameRes: Int) {
    HOME("home", 0, R.string.mori_land_home),
    RIVER("river", ShopPrices.RIVER_BANK, R.string.mori_land_river),
    VALLEY("valley", ShopPrices.MOUNTAIN_VALLEY, R.string.mori_land_valley),
    GARDEN("garden", ShopPrices.SAKURA_GARDEN, R.string.mori_land_garden),
    OASIS("oasis", ShopPrices.DESERT_OASIS, R.string.mori_land_oasis),
    SNOW("snow", ShopPrices.SNOW_PEAK, R.string.mori_land_snow);

    val item: String get() = "plot/$id"

    companion object {
        fun byId(id: String?): MoriLand? = entries.firstOrNull { it.id == id }
    }
}

/**
 * One plant, as worked out by [forest].
 *
 * @property id the goal day that earned it (ISO date), so the same day never plants twice.
 * @property plantedOn the day it went into the ground: its goal day, or later if it had to wait for room.
 * @property plantedGoalDay which goal day that was, counting from 1.
 * @property goalDaysGrown goal days since planting, counting the day it was planted.
 * @property fullOn the goal day it became a full tree, or null if it's still growing.
 */
data class MoriPlant(
    val id: String,
    val land: MoriLand,
    val species: MoriSpecies,
    val spot: Int,
    val plantedOn: LocalDate,
    val plantedGoalDay: Int,
    val goalDaysGrown: Int,
    val fullOn: LocalDate?
) {
    val stage: MoriStage get() = moriStage(goalDaysGrown)
    val isFull: Boolean get() = goalDaysGrown >= FULL_GOAL_DAYS
    val toFull: Int get() = (FULL_GOAL_DAYS - goalDaysGrown).coerceAtLeast(0)
}

data class MoriPlot(val land: MoriLand, val name: String?, val plants: List<MoriPlant>) {
    val trees: Int get() = plants.count { it.isFull }
    val growing: Int get() = plants.size - trees
    val isComplete: Boolean get() = trees >= PLOT_SPOTS
    val hasStream: Boolean get() = trees >= STREAM_TREES
    fun at(spot: Int): MoriPlant? = plants.firstOrNull { it.spot == spot }
}

/** The whole forest on a given day. */
data class MoriForest(
    /** Owned plots, in the shop's order. HOME is always first. */
    val plots: List<MoriPlot>,
    /** Where new seeds go. */
    val seedPlot: MoriLand,
    /** What new seeds will be. */
    val species: MoriSpecies,
    val ownedSpecies: Set<MoriSpecies>,
    /** Seeds earned while the seed plot was full. They're planted once there's room. */
    val waiting: Int,
    /** Full trees ([trees]; each brings TREE_COINS, see Coins.kt), and the coins spent in the Grove shop. */
    val earned: Int,
    val spent: Int,
    /** A day was missed and today's goal isn't reached yet: growing plants look thirsty. */
    val thirsty: Boolean,
    val goalDays: Int
) {
    val plants: List<MoriPlant> get() = plots.flatMap { it.plants }
    val trees: Int get() = earned
    val growing: Int get() = plants.size - trees

    fun plot(land: MoriLand): MoriPlot? = plots.firstOrNull { it.land == land }
    fun owns(land: MoriLand): Boolean = plot(land) != null
    fun owns(species: MoriSpecies): Boolean = species in ownedSpecies
}

private class Planted(val id: String, val spot: Int, val species: MoriSpecies, val on: LocalDate)

private sealed interface Event {
    val at: Long
    val order: Int

    class Goal(val date: LocalDate, override val at: Long) : Event { override val order = 2 }
    class Choice(val choice: MoriChoice) : Event {
        override val at = choice.at
        override val order = 1
    }
    class Buy(val buy: MoriBuy) : Event {
        override val at = buy.at
        override val order = 0
    }
}

/** The days whose water goal was reached, up to and including [today], oldest first. */
fun AppData.goalDates(today: LocalDate = today()): List<LocalDate> =
    days.values.asSequence().filter { it.isDone }
        .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        .filter { it <= today }.sorted().toList()

/**
 * The forest on [today]. Goal days, choices and purchases are replayed in time order: each goal
 * day plants one seed of the chosen species at the next free spot of the chosen plot (or, if it's
 * full, waits for room), and every plant grows by one for each goal day from its planting on.
 */
fun AppData.forest(today: LocalDate = today(), zone: ZoneId = ZoneId.systemDefault()): MoriForest {
    val goals = goalDates(today)
    val start = mori.startDay?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    val backfill = goals.filter { it < start }.takeLast(BACKFILL_MAX)
    val live = goals.filter { it >= start }

    fun dayOf(at: Long): LocalDate = Instant.ofEpochMilli(at).atZone(zone).toLocalDate().coerceAtMost(today)
    val events = buildList<Event> {
        live.forEach { date ->
            val at = days[date.toString()]?.goalReachedAt ?: date.atStartOfDay(zone).toInstant().toEpochMilli()
            add(Event.Goal(date, at))
        }
        mori.choices.forEach { add(Event.Choice(it)) }
        mori.bought.distinctBy { it.item }.forEach { add(Event.Buy(it)) }
    }.sortedWith(compareBy<Event>({ it.at }, { it.order }))

    val ownedLand = linkedSetOf(MoriLand.HOME)
    val ownedSpecies = linkedSetOf(MoriSpecies.NEEM)
    var spent = 0
    var species = MoriSpecies.NEEM
    var seedPlot = MoriLand.HOME
    val planted = mutableMapOf<MoriLand, MutableList<Planted>>()
    val waiting = ArrayDeque<String>()

    fun hasRoom(land: MoriLand) = (planted[land]?.size ?: 0) < PLOT_SPOTS
    fun plant(id: String, on: LocalDate) {
        val list = planted.getOrPut(seedPlot) { mutableListOf() }
        val taken = list.map { it.spot }.toSet()
        list += Planted(id, SPOT_ORDER.first { it !in taken }, species, on)
    }
    fun plantWaiting(on: LocalDate) {
        while (waiting.isNotEmpty() && hasRoom(seedPlot)) plant(waiting.removeFirst(), on)
    }

    // Backfilled history goes on the first plot, as neem, before anything else happened.
    backfill.forEach { plant(it.toString(), it) }
    events.forEach { e ->
        when (e) {
            is Event.Goal -> if (hasRoom(seedPlot)) plant(e.date.toString(), e.date) else waiting.addLast(e.date.toString())
            is Event.Buy -> {
                val land = MoriLand.entries.firstOrNull { it.item == e.buy.item }
                val tree = MoriSpecies.entries.firstOrNull { it.item == e.buy.item }
                if (land != null && ownedLand.add(land)) {
                    spent += e.buy.paid()
                    // Seeds waiting for room go to the new land.
                    if (!hasRoom(seedPlot)) {
                        seedPlot = land
                        plantWaiting(dayOf(e.at))
                    }
                }
                if (tree != null && ownedSpecies.add(tree)) spent += e.buy.paid()
            }
            is Event.Choice -> {
                MoriSpecies.byId(e.choice.species)?.takeIf { it in ownedSpecies }?.let { species = it }
                MoriLand.byId(e.choice.plot)?.takeIf { it in ownedLand }?.let {
                    seedPlot = it
                    plantWaiting(dayOf(e.at))
                }
            }
        }
    }

    // Growth: goal days from the day of planting on, found by position in the sorted list.
    fun grownSince(on: LocalDate): Pair<Int, Int> {
        val first = goals.binarySearch(on).let { if (it >= 0) it else -it - 1 }
        return first to goals.size - first
    }
    val names = mori.names.groupBy { it.plot }.mapValues { (_, v) -> v.maxBy { it.at }.name }
    val plots = MoriLand.entries.filter { it in ownedLand }.map { land ->
        val plants = planted[land].orEmpty().map { p ->
            val (firstIndex, count) = grownSince(p.on)
            // A seed planted on a day without a goal (it waited for room) is still a seed.
            val grown = count.coerceAtLeast(1)
            MoriPlant(
                p.id, land, p.species, p.spot, p.on,
                plantedGoalDay = firstIndex + 1,
                goalDaysGrown = grown,
                fullOn = if (count >= FULL_GOAL_DAYS) goals[firstIndex + FULL_GOAL_DAYS - 1] else null
            )
        }
        MoriPlot(land, names[land.id]?.takeIf { it.isNotBlank() }, plants)
    }
    val doneToday = goals.lastOrNull() == today
    val doneYesterday = goals.any { it == today.minusDays(1) }
    return MoriForest(
        plots = plots,
        seedPlot = seedPlot,
        species = species,
        ownedSpecies = ownedSpecies,
        waiting = waiting.size,
        earned = plots.sumOf { it.trees },
        spent = spent,
        thirsty = goals.isNotEmpty() && !doneToday && !doneYesterday,
        goalDays = goals.size
    )
}

/**
 * The order spots are filled in: from the middle of the plot outwards, so a young forest grows
 * as a grove rather than along one edge. Spot n is at column n % 6, row n / 6.
 */
val SPOT_ORDER: List<Int> = (0 until PLOT_SPOTS).sortedWith(
    compareBy({
        val dx = it % PLOT_COLUMNS - (PLOT_COLUMNS - 1) / 2f
        val dy = (it / PLOT_COLUMNS - (PLOT_ROWS - 1) / 2f) * 1.15f
        dx * dx + dy * dy
    }, { it })
)

// ---------- Choices and the shop ----------

/** Starts Mori once there's a profile. What has grown already is announced and celebrated quietly. */
fun AppData.withMoriStart(): AppData {
    if (profile == null || mori.startDay != null) return this
    val started = copy(mori = mori.copy(startDay = todayKey()))
    val f = started.forest()
    return started.copy(mori = started.mori.copy(treesSeen = f.trees, momentsSeen = f.moments()))
}

/** New seeds will be [species]. Only a species that's owned can be chosen. */
fun AppData.withMoriSpecies(species: MoriSpecies, now: Long = System.currentTimeMillis()): AppData {
    val f = forest()
    if (!f.owns(species) || f.species == species) return this
    return copy(mori = mori.copy(choices = mori.choices + MoriChoice(now, species = species.id)))
}

/** New seeds will go to [land]. Seeds waiting for room are planted there. */
fun AppData.withSeedPlot(land: MoriLand, now: Long = System.currentTimeMillis()): AppData {
    val f = forest()
    if (!f.owns(land) || f.seedPlot == land) return this
    return copy(mori = mori.copy(choices = mori.choices + MoriChoice(now, plot = land.id)))
}

/** Not owned yet, and there are coins enough (Coins.kt: goal days and trees, less what's been bought). */
fun AppData.canBuyMori(land: MoriLand, forest: MoriForest = forest()): Boolean =
    !forest.owns(land) && canAfford(land.price, coinState(forest = forest))

fun AppData.canBuyMori(species: MoriSpecies, forest: MoriForest = forest()): Boolean =
    !forest.owns(species) && canAfford(species.price, coinState(forest = forest))

/** Buys [land] with coins, if there are enough. */
fun AppData.buyMori(land: MoriLand, now: Long = System.currentTimeMillis()): AppData {
    if (!canBuyMori(land)) return this
    return copy(mori = mori.copy(bought = mori.bought + MoriBuy(land.item, now, land.price)))
}

/** Buys [species] with coins, if there are enough, and uses it for the next seeds. */
fun AppData.buyMori(species: MoriSpecies, now: Long = System.currentTimeMillis()): AppData {
    if (!canBuyMori(species)) return this
    val bought = copy(mori = mori.copy(bought = mori.bought + MoriBuy(species.item, now, species.price)))
    return bought.copy(mori = bought.mori.copy(choices = bought.mori.choices + MoriChoice(now + 1, species = species.id)))
}

/** A plot's name: trimmed, at most [MORI_NAME_MAX] characters. A blank name means the land's own name. */
const val MORI_NAME_MAX = 24

fun cleanMoriName(name: String): String = name.replace(Regex("\\s+"), " ").trim().take(MORI_NAME_MAX).trim()

fun AppData.withPlotName(land: MoriLand, name: String, now: Long = System.currentTimeMillis()): AppData {
    if (!forest().owns(land)) return this
    val clean = cleanMoriName(name)
    val current = mori.names.filter { it.plot == land.id }.maxByOrNull { it.at }?.name ?: ""
    if (clean == current) return this
    return copy(mori = mori.copy(names = mori.names + MoriName(land.id, clean, now)))
}

// ---------- Celebrations ----------

/** Milestones: the 1st, 10th, 50th and 100th tree, then each plot completed. */
val MORI_TREE_MILESTONES = listOf(1, 10, 50, 100)

fun treesMoment(n: Int) = "trees_$n"
fun plotMoment(land: MoriLand) = "plot_${land.id}"

/** Every milestone reached, in order. */
fun MoriForest.moments(): List<String> =
    MORI_TREE_MILESTONES.filter { trees >= it }.map(::treesMoment) +
        plots.filter { it.isComplete }.map { plotMoment(it.land) }

/** The milestone to celebrate now: the newest not yet seen, or null. */
fun AppData.moriMoment(forest: MoriForest = forest()): String? =
    forest.moments().lastOrNull { it !in mori.momentsSeen }

/** Every milestone reached so far is seen, so only one full-screen moment shows at a time. */
fun AppData.withMoriMomentsSeen(forest: MoriForest = forest()): AppData {
    val all = (mori.momentsSeen + forest.moments()).distinct()
    return if (all == mori.momentsSeen) this else copy(mori = mori.copy(momentsSeen = all))
}

/** Trees grown since the last "A tree grew" toast. */
fun AppData.newMoriTrees(forest: MoriForest = forest()): Int = (forest.trees - mori.treesSeen).coerceAtLeast(0)

fun AppData.withMoriTreesSeen(trees: Int): AppData =
    if (trees <= mori.treesSeen) this else copy(mori = mori.copy(treesSeen = trees))

// ---------- Text ----------

/** "Neem sapling, full in 9 goal days", for TalkBack and the plant card. */
fun MoriPlant.describe(): Txt = when {
    isFull -> Txt(R.string.mori_plant_full_desc, Txt(species.nameRes))
    toFull == 1 -> Txt(R.string.mori_plant_desc_one, Txt(species.nameRes), Txt(stage.inSentence))
    else -> Txt(R.string.mori_plant_desc, Txt(species.nameRes), Txt(stage.inSentence), toFull)
}

/** The line on a shared plot: "37 trees grown with Mizu · 42-day streak". */
fun moriShareLine(trees: Int, streak: Int): Txt = when {
    trees == 1 && streak > 0 -> Txt(R.string.mori_share_line_streak_one, streak)
    trees == 1 -> Txt(R.string.mori_share_line_one)
    streak > 0 -> Txt(R.string.mori_share_line_streak, trees, streak)
    else -> Txt(R.string.mori_share_line, trees)
}

// ---------- Joining two copies ----------

/**
 * Joins this phone's Mori with another copy, without losing anything: the earliest start, every
 * choice and purchase (each item once, at its first time), the newest name for each plot, and
 * every celebration already seen.
 */
fun Mori.joinedWith(other: Mori): Mori = Mori(
    startDay = listOfNotNull(startDay, other.startDay).minOrNull(),
    choices = (choices + other.choices).distinct().sortedBy { it.at },
    bought = (bought + other.bought).groupBy { it.item }.map { (_, v) -> v.minBy { it.at } }.sortedBy { it.at },
    names = (names + other.names).groupBy { it.plot }.map { (_, v) -> v.maxBy { it.at } }.sortedBy { it.plot },
    momentsSeen = (momentsSeen + other.momentsSeen).distinct(),
    treesSeen = maxOf(treesSeen, other.treesSeen)
)
