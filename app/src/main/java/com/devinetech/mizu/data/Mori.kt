package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

/*
 * Mori (森), Pro's forest. Every goal day plants one seed and grows every plant by one goal day.
 * A plant is a full tree after FULL_GOAL_DAYS goal days, and each full tree brings TREE_COINS coins
 * for the Grove shop (Coins.kt). Coins are never bought with money or a package.
 *
 * There is ONE forest: one set of plants (species, spot, growth). Every land the user owns shows
 * that same forest in its own scenery, so buying land never shows an empty field, and every plant
 * grows on every land at once. The "Home land" is the one Today and the share card show.
 *
 * Like the island, the forest itself is never saved. [forest] works it out from the day history
 * (DayLog.isDone) and the few things people choose, which are saved in [Mori]: when Mori started,
 * the species picked for new seeds, the Home land, what was bought and the lands' names. So a
 * restore, a reinstall or two phones joining their copies always give the same forest, a coin can't
 * be counted twice, and nothing that has grown can be lost. This is the only place it's worked out.
 */

/** How many goal days a plant needs to become a full tree. */
const val FULL_GOAL_DAYS = 15

/**
 * The forest's grid is 10 columns by 7 rows. A spot is `row * GRID_COLUMNS + column`. The middle
 * 6 × 5 is used first (30 spots); once all are planted, every land grows to the middle 8 × 6 (48),
 * then the whole grid (70). See [MORI_CAPACITIES] and [moriBlock].
 */
const val GRID_COLUMNS = 10
const val GRID_ROWS = 7

/** The first size of the forest. A land is complete with this many full trees. */
const val PLOT_SPOTS = 30

/** The most plants a forest holds. Seeds after this wait (see [MoriForest.waiting]). */
const val MAX_SPOTS = 70

/** The sizes the forest grows through, together on every land. */
val MORI_CAPACITIES = listOf(PLOT_SPOTS, 48, MAX_SPOTS)

/** The stream runs between grid rows 3 and 4: rows from this one on sit past it. */
const val STREAM_ROW = 4

/** Existing users get a plant for each of their last goal days before Mori, up to this many. */
const val BACKFILL_MAX = 30

/** Full trees at which a stream appears on lands without a river. */
const val STREAM_TREES = 10

/** What's saved for Mori. Everything else is worked out by [forest]. Only add fields, with defaults. */
@Serializable
data class Mori(
    /** The day (ISO) Mori started for this user. Null until the app first opens with Mori. */
    val startDay: String? = null,
    /**
     * The species picked for new seeds, and the land picked as Home, oldest first. The latest of
     * each is in use. ([MoriChoice.plot] once said where new seeds went; it now picks the Home land.)
     */
    val choices: List<MoriChoice> = emptyList(),
    /** Lands and species bought, by [MoriBuy.item]. */
    val bought: List<MoriBuy> = emptyList(),
    /** The names given to lands. The newest for each land wins. */
    val names: List<MoriName> = emptyList(),
    /** The milestones already celebrated (see [moments]). */
    val momentsSeen: List<String> = emptyList(),
    /** How many full trees have been announced ("A tree grew. +5 coins"). */
    val treesSeen: Int = 0,
    /** The first-visit tip ("A plant becomes a full tree after 15 goal days…") was closed. */
    val tipSeen: Boolean = false
)

/** From [at] (epoch ms), new seeds are [species], and [plot] is the Home land. Either can be null: unchanged. */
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

/**
 * The lands: scenery around the one forest. Everyone starts with HOME (Home Meadow). Never change
 * an id: it's saved. [englishName] is the name the app gives it, so a land whose saved name is
 * still a default shows its own name.
 */
enum class MoriLand(val id: String, val price: Int, @StringRes val nameRes: Int, private val englishName: String) {
    HOME("home", 0, R.string.mori_land_home, "Home Meadow"),
    RIVER("river", ShopPrices.RIVER_BANK, R.string.mori_land_river, "River Bank"),
    VALLEY("valley", ShopPrices.MOUNTAIN_VALLEY, R.string.mori_land_valley, "Mountain Valley"),
    GARDEN("garden", ShopPrices.SAKURA_GARDEN, R.string.mori_land_garden, "Sakura Garden"),
    OASIS("oasis", ShopPrices.DESERT_OASIS, R.string.mori_land_oasis, "Desert Oasis"),
    SNOW("snow", ShopPrices.SNOW_PEAK, R.string.mori_land_snow, "Snow Peak");

    val item: String get() = "plot/$id"

    /** A saved name that's only a default (the old "First plot" or "My Own", or this land's own name). */
    fun isDefaultName(name: String): Boolean {
        val n = cleanMoriName(name).lowercase()
        return n.isEmpty() || n in OLD_DEFAULT_NAMES || n == englishName.lowercase()
    }

    companion object {
        fun byId(id: String?): MoriLand? = entries.firstOrNull { it.id == id }
        private val OLD_DEFAULT_NAMES = setOf("first plot", "my own", "my own plot")
    }
}

/**
 * One plant, as worked out by [forest]. The same plant stands on every land.
 *
 * @property id the goal day that earned it (ISO date), so the same day never plants twice.
 * @property spot where it stands on the grid: `row * GRID_COLUMNS + column`.
 * @property plantedOn the day it went into the ground: its goal day.
 * @property plantedGoalDay which goal day that was, counting from 1.
 * @property goalDaysGrown goal days since planting, counting the day it was planted.
 * @property fullOn the goal day it became a full tree, or null if it's still growing.
 */
data class MoriPlant(
    val id: String,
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

/** One land, showing the whole forest ([plants]) in [capacity] spots. */
data class MoriPlot(val land: MoriLand, val name: String?, val plants: List<MoriPlant>, val capacity: Int = moriCapacity(plants.size)) {
    val trees: Int get() = plants.count { it.isFull }
    val growing: Int get() = plants.size - trees
    val isComplete: Boolean get() = trees >= PLOT_SPOTS
    /** Lands without a river get a stream once enough trees have grown. River Bank always has its river. */
    val hasStream: Boolean get() = land == MoriLand.RIVER || trees >= STREAM_TREES
    fun at(spot: Int): MoriPlant? = plants.firstOrNull { it.spot == spot }
}

/** The whole forest on a given day. */
data class MoriForest(
    /** Every plant, oldest first. The same on every land. */
    val plants: List<MoriPlant>,
    /** The owned lands, in the shop's order, each showing [plants]. HOME is always first. */
    val plots: List<MoriPlot>,
    /** The land Today and the share card show: the newest bought, unless another was picked since. */
    val home: MoriLand,
    /** How many spots every land has now (see [MORI_CAPACITIES]). */
    val capacity: Int,
    /** What new seeds will be. */
    val species: MoriSpecies,
    val ownedSpecies: Set<MoriSpecies>,
    /** Seeds earned once all [MAX_SPOTS] spots were planted. */
    val waiting: Int,
    /** The coins spent in the Grove shop. */
    val spent: Int,
    /** A day was missed and today's goal isn't reached yet: growing plants look thirsty. */
    val thirsty: Boolean,
    val goalDays: Int
) {
    /** Full trees, counted once for the whole forest (each brings TREE_COINS, see Coins.kt). */
    val trees: Int get() = plants.count { it.isFull }
    val growing: Int get() = plants.size - trees

    fun plot(land: MoriLand): MoriPlot? = plots.firstOrNull { it.land == land }
    val homePlot: MoriPlot get() = plot(home) ?: plots.first()
    fun owns(land: MoriLand): Boolean = plot(land) != null
    fun owns(species: MoriSpecies): Boolean = species in ownedSpecies
}

/** The grid columns and rows a forest of [capacity] spots uses, first to last. */
class MoriBlock(val col0: Int, val col1: Int, val row0: Int, val row1: Int) {
    val columns: Int get() = col1 - col0 + 1
    val rows: Int get() = row1 - row0 + 1
}

private val BLOCKS = listOf(MoriBlock(2, 7, 1, 5), MoriBlock(1, 8, 1, 6), MoriBlock(0, 9, 0, 6))

fun moriBlock(capacity: Int): MoriBlock = BLOCKS[MORI_CAPACITIES.indexOfFirst { capacity <= it }.takeIf { it >= 0 } ?: BLOCKS.lastIndex]

/** How many spots every land has with [planted] plants: it grows once every spot is used. */
fun moriCapacity(planted: Int): Int = MORI_CAPACITIES.firstOrNull { planted < it } ?: MAX_SPOTS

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
 * day plants one seed of the chosen species at the next spot in [SPOT_ORDER], and every plant
 * grows by one for each goal day from its planting on. Lands are only scenery: each owned land
 * shows the same plants.
 */
fun AppData.forest(today: LocalDate = today(), zone: ZoneId = ZoneId.systemDefault()): MoriForest {
    val goals = goalDates(today)
    val start = mori.startDay?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    val backfill = goals.filter { it < start }.takeLast(BACKFILL_MAX)
    val live = goals.filter { it >= start }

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
    var home = MoriLand.HOME
    val planted = mutableListOf<Planted>()
    var waiting = 0

    fun plant(id: String, on: LocalDate) {
        if (planted.size < MAX_SPOTS) planted += Planted(id, SPOT_ORDER[planted.size], species, on) else waiting++
    }

    // Backfilled history is planted first, as neem, before anything else happened.
    backfill.forEach { plant(it.toString(), it) }
    events.forEach { e ->
        when (e) {
            is Event.Goal -> plant(e.date.toString(), e.date)
            is Event.Buy -> {
                val land = MoriLand.entries.firstOrNull { it.item == e.buy.item }
                val tree = MoriSpecies.entries.firstOrNull { it.item == e.buy.item }
                if (land != null && ownedLand.add(land)) {
                    spent += e.buy.paid()
                    // The newest land becomes Home, until another is picked.
                    home = land
                }
                if (tree != null && ownedSpecies.add(tree)) spent += e.buy.paid()
            }
            is Event.Choice -> {
                MoriSpecies.byId(e.choice.species)?.takeIf { it in ownedSpecies }?.let { species = it }
                MoriLand.byId(e.choice.plot)?.takeIf { it in ownedLand }?.let { home = it }
            }
        }
    }

    // Growth: goal days from the day of planting on, found by position in the sorted list.
    val plants = planted.map { p ->
        val first = goals.binarySearch(p.on).let { if (it >= 0) it else -it - 1 }
        val count = goals.size - first
        MoriPlant(
            p.id, p.species, p.spot, p.on,
            plantedGoalDay = first + 1,
            goalDaysGrown = count.coerceAtLeast(1),
            fullOn = if (count >= FULL_GOAL_DAYS) goals[first + FULL_GOAL_DAYS - 1] else null
        )
    }
    val capacity = moriCapacity(plants.size)
    val names = mori.names.groupBy { it.plot }.mapValues { (_, v) -> v.maxBy { it.at }.name }
    val plots = MoriLand.entries.filter { it in ownedLand }.map { land ->
        MoriPlot(land, names[land.id]?.takeIf { !land.isDefaultName(it) }, plants, capacity)
    }
    val doneToday = goals.lastOrNull() == today
    val doneYesterday = goals.any { it == today.minusDays(1) }
    return MoriForest(
        plants = plants,
        plots = plots,
        home = home,
        capacity = capacity,
        species = species,
        ownedSpecies = ownedSpecies,
        waiting = waiting,
        spent = spent,
        thirsty = goals.isNotEmpty() && !doneToday && !doneYesterday,
        goalDays = goals.size
    )
}

/**
 * The order spots are filled in: the middle 6 × 5 first, from its middle outwards (so a young
 * forest grows as a grove rather than along one edge), then the ring that makes it 8 × 6, then
 * the ring that makes it 10 × 7. The first 30 are where the forest has always planted, so no
 * plant ever moves.
 */
val SPOT_ORDER: List<Int> = buildList {
    val inner = mutableSetOf<Int>()
    MORI_CAPACITIES.forEach { cap ->
        val b = moriBlock(cap)
        val cx = (b.col0 + b.col1) / 2f
        val cy = (b.row0 + b.row1) / 2f
        val ring = (b.row0..b.row1).flatMap { r -> (b.col0..b.col1).map { c -> r * GRID_COLUMNS + c } }.filter { it !in inner }
        addAll(
            ring.sortedWith(
                compareBy({
                    val dx = it % GRID_COLUMNS - cx
                    val dy = (it / GRID_COLUMNS - cy) * 1.15f
                    dx * dx + dy * dy
                }, { it })
            )
        )
        inner += ring
    }
}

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

/** [land] becomes the Home land, shown on Today and in shares. Only owned land can be picked. */
fun AppData.withHomeLand(land: MoriLand, now: Long = System.currentTimeMillis()): AppData {
    val f = forest()
    if (!f.owns(land) || f.home == land) return this
    return copy(mori = mori.copy(choices = mori.choices + MoriChoice(now, plot = land.id)))
}

/** The first-visit tip was closed. */
fun AppData.withMoriTipSeen(): AppData = if (mori.tipSeen) this else copy(mori = mori.copy(tipSeen = true))

/**
 * Not owned yet, there are coins enough (Coins.kt: goal days and trees, less what's been bought),
 * and there's Premium: without it Mori has Home Meadow and neem. What was bought before stays.
 */
fun AppData.canBuyMori(land: MoriLand, forest: MoriForest = forest()): Boolean =
    premium.allMori && !forest.owns(land) && canAfford(land.price, coinState(forest = forest))

fun AppData.canBuyMori(species: MoriSpecies, forest: MoriForest = forest()): Boolean =
    premium.allMori && !forest.owns(species) && canAfford(species.price, coinState(forest = forest))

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

/** A land's name: trimmed, at most [MORI_NAME_MAX] characters. A blank name means the land's own name. */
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

/**
 * Milestones: the 1st, 10th, 50th and 100th tree, then each land completed (30 full trees, which
 * the one forest shows on every land it owns).
 */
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

/**
 * What a shared forest says. With no full trees yet: "My forest has 11 plants growing in Mizu";
 * once some are full: "I've grown 3 trees and 11 more are growing in Mizu". Then " · 11-day streak"
 * when there's a streak.
 */
fun moriShareLine(plants: Int, trees: Int, streak: Int): Txt {
    val growing = (plants - trees).coerceAtLeast(0)
    fun treesTxt() = if (trees == 1) Txt(R.string.mori_share_trees_one) else Txt(R.string.mori_share_trees, trees)
    val line = when {
        plants == 0 -> Txt(R.string.mori_share_starting)
        trees == 0 && plants == 1 -> Txt(R.string.mori_share_plants_one)
        trees == 0 -> Txt(R.string.mori_share_plants, plants)
        growing == 0 -> Txt(R.string.mori_share_grown_all, treesTxt())
        else -> Txt(
            R.string.mori_share_grown, treesTxt(),
            if (growing == 1) Txt(R.string.mori_share_more_one) else Txt(R.string.mori_share_more, growing)
        )
    }
    return if (streak > 0) Txt(R.string.mori_share_streak, line, streak) else line
}

// ---------- Joining two copies ----------

/**
 * Joins this phone's Mori with another copy, without losing anything: the earliest start, every
 * choice and purchase (each item once, at its first time), the newest name for each land, every
 * celebration already seen, and the tip once closed.
 */
fun Mori.joinedWith(other: Mori): Mori = Mori(
    startDay = listOfNotNull(startDay, other.startDay).minOrNull(),
    choices = (choices + other.choices).distinct().sortedBy { it.at },
    bought = (bought + other.bought).groupBy { it.item }.map { (_, v) -> v.minBy { it.at } }.sortedBy { it.at },
    names = (names + other.names).groupBy { it.plot }.map { (_, v) -> v.maxBy { it.at } }.sortedBy { it.plot },
    momentsSeen = (momentsSeen + other.momentsSeen).distinct(),
    treesSeen = maxOf(treesSeen, other.treesSeen),
    tipSeen = tipSeen || other.tipSeen
)
