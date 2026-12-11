package com.devinetech.mizu.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.IsoFields

/*
 * The 65 badges. Every one is worked out from what the app already saves; [AppData.badgeDates]
 * remembers each one earned, so a badge is never taken away. No badge rewards drinking past the
 * app's limits, and none is about weight or looks. The six original ids are kept.
 */

enum class BadgeTier { BRONZE, SILVER, GOLD, LEGENDARY }

enum class BadgeCategory(val icon: String) {
    FIRST_STEPS("🌱"), STREAKS("🔥"), COMEBACKS("💪"), WATER("💧"), GOAL_DAYS("🎯"), TIMING("🌅"),
    MEALS("🍱"), DRINKS("☕"), BUDDIES("🐾"), ISLAND("🏝️"), DOJO("🏆"), SECRET("⭐"),

    /** Pro's forest. Only earned in Pro, where Mori is. */
    MORI("🌳")
}

/** One badge. [hidden] ones show "???" until earned. [icon] is drawn in the medallion's middle. */
class BadgeDef(
    val id: String,
    val name: String,
    val tag: String,
    val howTo: String,
    val category: BadgeCategory,
    val tier: BadgeTier,
    val hidden: Boolean = false,
    val icon: String = category.icon,
    val rule: (BadgeFacts) -> Boolean
)

/** What the badges look at, worked out once from the saved data. Times use the phone's [zone]. */
class BadgeFacts(val data: AppData, val zone: ZoneId = ZoneId.systemDefault()) {
    val today: LocalDate = data.today()
    val logs: List<DayLog> = data.days.values.filter { runCatching { LocalDate.parse(it.date) <= today }.getOrDefault(false) }
        .sortedBy { it.date }
    private fun local(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone)
    private fun minuteOfDay(millis: Long) = local(millis).let { it.hour * 60 + it.minute }

    val drinks: List<WaterEntry> = logs.flatMap { it.water }
    val totalMl: Long = logs.sumOf { it.hydrationMl.toLong() }
    val goalDays: Int = logs.count { it.isDone }
    val best: Int = data.bestStreak(today)
    val meals: List<MealEntry> = logs.flatMap { it.meals }
    private val doneDates: Set<LocalDate> = logs.filter { it.isDone }.map { LocalDate.parse(it.date) }.toSet()
    private val firstDay: LocalDate? = logs.firstOrNull()?.let { LocalDate.parse(it.date) }
    fun done(d: LocalDate) = d in doneDates

    /** Days with a drink between 04:00 and 08:00 (a 1 a.m. drink isn't an early one). */
    val earlyDays: Int = logs.count { l -> l.water.any { local(it.time).hour in 4..7 } }

    fun drinkCount(vararg ids: String) = drinks.count { it.drinkId in ids }

    /** Reached the goal the day after a missed day that broke a streak. */
    val cameBack: Boolean = doneDates.any { d -> !done(d.minusDays(1)) && done(d.minusDays(2)) }

    /** A 7-day run that started after a streak had broken before it. */
    val roseAgain: Boolean = doneDates.any { start ->
        !done(start.minusDays(1)) && (0L until 7L).all { done(start.plusDays(it)) } &&
            doneDates.any { it < start.minusDays(1) }
    }

    /** A day with drinks in the morning (05-12), afternoon (12-17) and evening (17-24). */
    val steady: Boolean = logs.any { l ->
        val hours = l.water.map { local(it.time).hour }
        hours.any { it in 5..11 } && hours.any { it in 12..16 } && hours.any { it in 17..23 }
    }

    /** A day where the water drunk before [minute] (on that same day) reached [share] of the goal. */
    fun reachedBy(minute: Int, share: Float): Boolean = logs.any { l ->
        l.waterGoalMl > 0 && l.water
            .filter { local(it.time).toLocalDate().toString() == l.date && minuteOfDay(it.time) < minute }
            .sumOf { it.hydrationMl } >= l.waterGoalMl * share
    }

    /** Monday to Sunday, every day done. */
    val perfectWeek: Boolean = doneDates.any { d ->
        d.dayOfWeek == DayOfWeek.MONDAY && (0L until 7L).all { done(d.plusDays(it)) }
    }

    private fun allMeals(l: DayLog) = MealType.entries.all { t -> l.meals.any { it.type == t } }
    val fullBentoDays: Int = logs.count(::allMeals)
    val breakfastDays: Int = logs.count { l -> l.meals.any { it.type == MealType.BREAKFAST } }

    /** A thali from the builder, or one meal of four or more things. */
    val thali: Boolean = meals.any { it.name.startsWith("Thali (") } ||
        logs.any { l -> l.meals.groupBy { it.type }.values.any { it.size >= 4 } }

    val proteinDays: Int = data.profile?.takeIf { !it.isKid }?.let { p ->
        val target = Targets.proteinG(p)
        logs.count { it.proteinG >= target }
    } ?: 0

    /** Regions (other than everyday food) of the foods logged from the list. */
    val regions: Int = run {
        val byName = FOODS.associateBy { it.name }
        meals.mapNotNull { m -> byName[m.name.substringBefore(" (")]?.region }.filter { it != Region.EVERYDAY }.toSet().size
    }

    /** Five different drinks within one calendar week. */
    val mixedWeek: Boolean = drinks.groupBy { local(it.time).let { t -> t.get(IsoFields.WEEK_BASED_YEAR) * 100 + t.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) } }
        .values.any { week -> week.map { it.drinkId }.toSet().size >= 5 }

    /** A goal reached with plain water only. */
    val pureDay: Boolean = logs.any { l -> l.isDone && l.water.isNotEmpty() && l.water.all { it.drinkId == "water" } }

    val stage: Int = islandStageFor(best)

    /** Pro's forest, worked out once, and only for Pro: Playful has no Mori. */
    val forest: MoriForest? by lazy { if (data.isFocus) data.forest(today, zone) else null }
    val trees: Int get() = forest?.trees ?: 0
    fun plotDone(land: MoriLand): Boolean = forest?.plot(land)?.isComplete == true
    val podium: Boolean = data.boardRanks.any { (week, rank) -> rank in 1..3 && week < weekId(today) }
}

private fun def(
    id: String, name: String, tag: String, howTo: String, category: BadgeCategory, tier: BadgeTier,
    hidden: Boolean = false, icon: String = category.icon, rule: (BadgeFacts) -> Boolean
) = BadgeDef(id, name, tag, howTo, category, tier, hidden, icon, rule)

private val B = BadgeTier.BRONZE
private val S = BadgeTier.SILVER
private val G = BadgeTier.GOLD
private val L = BadgeTier.LEGENDARY

val BADGES: List<BadgeDef> = run {
    listOf(
        // First steps
        def("first_sip", "First Sip", "Every journey starts with one drop.", "Log your first drink", BadgeCategory.FIRST_STEPS, B, icon = "💧") { it.drinks.isNotEmpty() },
        def("first_goal", "Splash Down", "Your first fully hydrated day!", "Reach your water goal for the first time", BadgeCategory.FIRST_STEPS, B, icon = "🌊") { it.goalDays >= 1 },
        def("first_meal", "Bento Beginner", "First meal logged. Mizu approves!", "Log your first meal", BadgeCategory.FIRST_STEPS, B, icon = "🍙") { it.meals.isNotEmpty() },
        def("ready_set_sip", "Ready, Set, Sip", "Goals set. Journey begins.", "Finish setting up your profile", BadgeCategory.FIRST_STEPS, B, icon = "🚀") { it.data.profile != null },
        def("first_buddy", "New Friend", "Your first buddy joined the crew.", "Collect your first buddy", BadgeCategory.FIRST_STEPS, B, icon = "🤝") { it.data.collected.isNotEmpty() },
        // Streaks
        def("streak_3", "Warm-Up Warrior", "Three days strong.", "Reach a 3-day streak", BadgeCategory.STREAKS, B) { it.best >= 3 },
        def("streak_7", "One-Week Wave", "A whole week of good habits.", "Reach a 7-day streak", BadgeCategory.STREAKS, S) { it.best >= 7 },
        def("iron_will", "Iron Will", "Two weeks of pure discipline.", "Reach a 14-day streak", BadgeCategory.STREAKS, S) { it.best >= 14 },
        def("streak_21", "Habit Hatched", "21 days: it's officially a habit.", "Reach a 21-day streak", BadgeCategory.STREAKS, G) { it.best >= 21 },
        def("streak_30", "Monthly Monsoon", "A month of showing up.", "Reach a 30-day streak", BadgeCategory.STREAKS, G) { it.best >= 30 },
        def("streak_50", "Half-Century Hydrator", "50 days. Unstoppable.", "Reach a 50-day streak", BadgeCategory.STREAKS, G) { it.best >= 50 },
        def("streak_75", "Tidal Titan", "The tide bends to your will.", "Reach a 75-day streak", BadgeCategory.STREAKS, L) { it.best >= 75 },
        def("streak_100", "Century of Sips", "100 days. Absolute legend.", "Reach a 100-day streak", BadgeCategory.STREAKS, L) { it.best >= 100 },
        def("streak_365", "Ocean Eternal", "One full year. Mizu bows to you.", "Reach a 365-day streak", BadgeCategory.STREAKS, L) { it.best >= 365 },
        // Comebacks
        def("the_return", "The Return", "Fell off, got back on. That's strength.", "Reach your goal the day after a streak broke", BadgeCategory.COMEBACKS, S) { it.cameBack },
        def("rise_again", "Rise Again", "Rebuilt from zero.", "Build a 7-day streak after a broken streak", BadgeCategory.COMEBACKS, G) { it.roseAgain },
        // Total water
        def("liters_10", "10 Litre Club", "Your first ten litres!", "Drink 10 L in total", BadgeCategory.WATER, B) { it.totalMl >= 10_000 },
        def("liters_50", "Bucket Brigade", "Fifty litres and counting.", "Drink 50 L in total", BadgeCategory.WATER, S) { it.totalMl >= 50_000 },
        def("liters_100", "Rain Maker", "You've made it rain.", "Drink 100 L in total", BadgeCategory.WATER, S) { it.totalMl >= 100_000 },
        def("liters_250", "River Runner", "A river's worth of good habits.", "Drink 250 L in total", BadgeCategory.WATER, G) { it.totalMl >= 250_000 },
        def("liters_500", "Lake Legend", "Half a thousand litres!", "Drink 500 L in total", BadgeCategory.WATER, G) { it.totalMl >= 500_000 },
        def("liters_1000", "Ocean Keeper", "One thousand litres. Legendary.", "Drink 1,000 L in total", BadgeCategory.WATER, L) { it.totalMl >= 1_000_000 },
        // Goal days
        def("hydro_hero", "Hydro Hero", "Seven goals crushed.", "Reach your water goal on 7 days", BadgeCategory.GOAL_DAYS, S) { it.goalDays >= 7 },
        def("goal_days_30", "Thirty Splashes", "Thirty hydrated days.", "Reach your water goal on 30 days", BadgeCategory.GOAL_DAYS, G) { it.goalDays >= 30 },
        def("goal_days_100", "Hundred Hydrations", "100 days of hitting the mark.", "Reach your water goal on 100 days", BadgeCategory.GOAL_DAYS, L) { it.goalDays >= 100 },
        // Timing
        def("early_bird", "Early Bird", "The early sip catches the day.", "Drink before 8 AM", BadgeCategory.TIMING, B, icon = "🐦") { it.earlyDays >= 1 },
        def("sunrise_sipper", "Sunrise Sipper", "Morning rituals, mastered.", "Drink before 8 AM on 7 different days", BadgeCategory.TIMING, S) { it.earlyDays >= 7 },
        def("steady_flow", "Steady Flow", "Morning, afternoon, evening: balanced.", "Drink in the morning, afternoon and evening on the same day", BadgeCategory.TIMING, B, icon = "🕒") { it.steady },
        def("half_by_noon", "Half by Noon", "Ahead of the curve.", "Reach 50% of your goal before 12:00", BadgeCategory.TIMING, S, icon = "🕛") { it.reachedBy(12 * 60, 0.5f) },
        def("golden_hour_hero", "Golden Hour Hero", "Done before sunset.", "Reach your goal before 17:00", BadgeCategory.TIMING, S, icon = "🌇") { it.reachedBy(17 * 60, 1f) },
        def("perfect_week", "Perfect Week", "Monday to Sunday. Flawless.", "Reach your goal every day of one calendar week", BadgeCategory.TIMING, G, icon = "📅") { it.perfectWeek },
        // Meals
        def("full_bento", "Full Bento", "All four meals. Chef's kiss.", "Log breakfast, lunch, snacks and dinner in one day", BadgeCategory.MEALS, B) { it.fullBentoDays >= 1 },
        def("bento_master", "Bento Master", "A full bento, again and again.", "Log all 4 meals on 7 days", BadgeCategory.MEALS, G) { it.fullBentoDays >= 7 },
        def("breakfast_champ", "Breakfast Champion", "Never skip the most important meal.", "Log breakfast on 7 days", BadgeCategory.MEALS, S, icon = "🍳") { it.breakfastDays >= 7 },
        def("thali_time", "Thali Time", "A proper Indian thali!", "Log a thali with the thali builder (or one meal with 4+ items)", BadgeCategory.MEALS, B, icon = "🍛") { it.thali },
        def("protein_power", "Protein Power", "Fuel for the warrior.", "Reach your protein target on 5 days", BadgeCategory.MEALS, S, icon = "💪") { it.proteinDays >= 5 },
        def("hundred_plates", "Hundred Plates", "100 meals logged. Discipline!", "Log 100 meals", BadgeCategory.MEALS, G, icon = "🍽️") { it.meals.size >= 100 },
        def("desi_explorer", "Desi Explorer", "A tour of India on your plate.", "Log foods from 5 different regions", BadgeCategory.MEALS, S, icon = "🗺️") { it.regions >= 5 },
        // Drinks
        def("chai_pe_charcha", "Chai Pe Charcha", "Conversations over chai.", "Log chai 20 times", BadgeCategory.DRINKS, B) { it.drinkCount("tea", "cutting_chai", "kulhad_chai") >= 20 },
        def("coconut_cool", "Coconut Cool", "Nature's sports drink.", "Log coconut water 10 times", BadgeCategory.DRINKS, B, icon = "🥥") { it.drinkCount("coconut") >= 10 },
        def("chaas_champion", "Chaas Champion", "Cool, calm and buttermilky.", "Log chaas 10 times", BadgeCategory.DRINKS, B, icon = "🥛") { it.drinkCount("chaas") >= 10 },
        def("mixologist", "Mixologist", "Variety is the spice of hydration.", "Log 5 different drink types in one week", BadgeCategory.DRINKS, S, icon = "🍹") { it.mixedWeek },
        def("pure_and_simple", "Pure & Simple", "Just water. Just perfect.", "Reach your goal with only plain water in a day", BadgeCategory.DRINKS, S, icon = "💧") { it.pureDay },
        // Buddies
        def("collector", "Collector", "Three friends, one crew.", "Collect 3 buddies", BadgeCategory.BUDDIES, B) { it.data.collected.size >= 3 },
        def("squad_goals", "Squad Goals", "Ten buddies strong.", "Collect 10 buddies", BadgeCategory.BUDDIES, S) { it.data.collected.size >= 10 },
        def("full_house", "Full House", "Twenty buddies. A real party.", "Collect 20 buddies", BadgeCategory.BUDDIES, G) { it.data.collected.size >= 20 },
        def("legend_spotter", "Legend Spotter", "Your first Legendary buddy!", "Collect any Legendary buddy", BadgeCategory.BUDDIES, G, icon = "👑") { f ->
            f.data.collected.any { id -> Buddies.all.firstOrNull { it.id == id }?.rarity == Rarity.LEGENDARY }
        },
        def("mizu_master", "Mizu Master", "Every buddy. Every story.", "Collect all 60 buddies", BadgeCategory.BUDDIES, L, icon = "🌟") { f ->
            Buddies.all.all { it.id in f.data.collected }
        },
        // Island
        def("home_sweet_island", "Home Sweet Island", "Every island needs a name.", "Name your island", BadgeCategory.ISLAND, B, icon = "🏡") { it.data.island.name.isNotBlank() },
        def("dockmaster", "Dockmaster", "A pier to watch the sunset.", "Reach island stage 2", BadgeCategory.ISLAND, S, icon = "⚓") { it.stage >= 2 },
        def("green_thumb", "Green Thumb", "Your garden is blooming.", "Reach island stage 3", BadgeCategory.ISLAND, G, icon = "🌺") { it.stage >= 3 },
        def("paradise_found", "Paradise Found", "The lighthouse shines for you.", "Reach island stage 4", BadgeCategory.ISLAND, L, icon = "🗼") { it.stage >= 4 },
        // Dojo
        def("dojo_rookie", "Dojo Rookie", "Welcome to the leaderboard.", "Join the leaderboard with a nickname (account only)", BadgeCategory.DOJO, B, icon = "🥋") { f ->
            f.data.hasAccount && isNickname(f.data.nickname)
        },
        def("podium_splash", "Podium Splash", "Top 3 this week!", "Finish a week in the top 3 of the leaderboard (account only)", BadgeCategory.DOJO, G, icon = "🏆") { it.podium },
        // Mori (Pro's forest)
        def("mori_first_tree", "First Tree", "One seed, one goal day at a time.", "Grow your first full tree in Mori (Pro)", BadgeCategory.MORI, B, icon = "🌱") { it.trees >= 1 },
        def("mori_trees_10", "Little Grove", "Ten trees, and the land is waking up.", "Grow 10 full trees in Mori (Pro)", BadgeCategory.MORI, S, icon = "🌿") { it.trees >= 10 },
        def("mori_trees_50", "Deep Woods", "Fifty trees, all grown by you.", "Grow 50 full trees in Mori (Pro)", BadgeCategory.MORI, G, icon = "🌲") { it.trees >= 50 },
        def("mori_trees_100", "Old Forest", "A hundred trees. A real forest.", "Grow 100 full trees in Mori (Pro)", BadgeCategory.MORI, L, icon = "🌳") { it.trees >= 100 },
        def("mori_plot_home", "First Plot", "From dry land to a full grove.", "Grow 30 full trees on your first plot (Pro)", BadgeCategory.MORI, G, icon = "🏡") { it.plotDone(MoriLand.HOME) },
        def("mori_plot_river", "River Keeper", "A whole river bank, green.", "Grow 30 full trees on River Bank (Pro)", BadgeCategory.MORI, G, icon = "🏞️") { it.plotDone(MoriLand.RIVER) },
        def("mori_plot_valley", "Valley Warden", "The valley is full of trees.", "Grow 30 full trees on Mountain Valley (Pro)", BadgeCategory.MORI, G, icon = "⛰️") { it.plotDone(MoriLand.VALLEY) },
        def("mori_plot_garden", "Blossom Keeper", "A garden in full bloom.", "Grow 30 full trees on Sakura Garden (Pro)", BadgeCategory.MORI, L, icon = "🌸") { it.plotDone(MoriLand.GARDEN) },
        def("mori_plot_oasis", "Oasis Maker", "Green in the middle of the sand.", "Grow 30 full trees on Desert Oasis (Pro)", BadgeCategory.MORI, L, icon = "🌴") { it.plotDone(MoriLand.OASIS) },
        def("mori_plot_snow", "Snow Peak Sage", "Trees all the way up the peak.", "Grow 30 full trees on Snow Peak (Pro)", BadgeCategory.MORI, L, icon = "🏔️") { it.plotDone(MoriLand.SNOW) },
        // Secret
        def("secret_splash", "Mizu's Secret", "You found the hidden splash! 🤫", "???", BadgeCategory.SECRET, B, hidden = true, icon = "🤫") { it.data.secretFound }
    )
}

private val BY_ID = BADGES.associateBy { it.id }

fun badgeDef(id: String): BadgeDef? = BY_ID[id]

/** The ids of every badge [this] qualifies for now, whether or not it was earned before. */
fun AppData.qualifyingBadges(zone: ZoneId = ZoneId.systemDefault()): List<String> {
    val facts = BadgeFacts(this, zone)
    return BADGES.filter { it.rule(facts) }.map { it.id }
}

/** Silver, Gold and Legendary badges get a day of celebration from the Living icon; Bronze ones don't. */
val BadgeDef.celebrates: Boolean get() = tier != BadgeTier.BRONZE

/**
 * Records newly earned badges with today's date, and queues them for the unlock screen. The very
 * first time (an existing user updating), every badge they already qualify for is recorded
 * silently, with no date (it's unknown), and listed once on a summary screen instead.
 */
fun AppData.withNewBadges(now: Long, zone: ZoneId = ZoneId.systemDefault(), unknownDates: Boolean = false): AppData {
    if (profile == null) return this
    val fresh = qualifyingBadges(zone).filter { it !in badgeDates }
    // [unknownDates]: saved by a version that didn't keep dates, so these may be old. Never make one up.
    if (!badgesMigrated || unknownDates) {
        // People with history get one summary; a brand-new user just sees their first badges normally.
        val existing = days.size > 1 || unknownDates
        val dated = copy(badgeDates = badgeDates + fresh.associateWith { if (existing) 0L else now }, badgesMigrated = true)
        return if (existing) dated.copy(badgeSummary = (badgeSummary + fresh).distinct()) else dated.queued(fresh)
    }
    if (fresh.isEmpty()) return this
    return copy(badgeDates = badgeDates + fresh.associateWith { now }).queued(fresh)
}

/** How many new badges get their own unlock screen in a row. Any more share one summary screen. */
const val BADGES_ONE_BY_ONE = 3

private fun AppData.queued(fresh: List<String>): AppData {
    val all = (pendingBadges + fresh).distinct()
    return copy(
        pendingBadges = all.take(BADGES_ONE_BY_ONE),
        badgeSummary = (badgeSummary + all.drop(BADGES_ONE_BY_ONE)).distinct()
    )
}

/** Whether an unlock or summary screen is still to be shown. Other pop-ups wait for them. */
val AppData.badgesWaiting: Boolean get() = pendingBadges.isNotEmpty() || badgeSummary.isNotEmpty()

/** The unlock screen for [id] has been shown. */
fun AppData.withBadgeShown(id: String): AppData = copy(pendingBadges = pendingBadges - id)

/** Mizu's Secret: tap Mizu on Home this many times, each within [SECRET_WINDOW_MS] of the first. */
const val SECRET_TAPS = 10
const val SECRET_WINDOW_MS = 4_000L

/** The taps on Mizu that still count after one at [now]. [SECRET_TAPS] of them finds the secret. */
fun secretTaps(taps: List<Long>, now: Long): List<Long> =
    (taps + now).filter { now - it in 0 until SECRET_WINDOW_MS }.takeLast(SECRET_TAPS)

/** Where the share text sends people: the Play Store listing (live once the app is published), built from the package name so the two always match. */
val STORE_LINK: String get() = "https://play.google.com/store/apps/details?id=${com.devinetech.mizu.BuildConfig.APPLICATION_ID}"

/** The text that goes with a shared badge card. Never includes weight, body details or email. */
fun badgeShareText(def: BadgeDef): String = "I just earned the ${def.name} badge on Mizu! 💧 ${def.tag}\n$STORE_LINK"

/** The text that goes with a shared summary of [count] badges. */
fun badgesShareText(count: Int): String = "I've earned $count badges on Mizu! 💧\n$STORE_LINK"

/**
 * The name printed on a share card: the first word of the profile name only, at most 20
 * characters, or null if there isn't one. Only adults see it switched on by default.
 */
fun shareName(profile: Profile?): String? =
    profile?.name?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.take(20)?.takeIf { it.isNotBlank() }

fun showNameByDefault(profile: Profile?): Boolean = (profile?.age ?: 0) >= 18

/** Remembers this week's rank on the downloaded leaderboard, for Podium Splash. */
fun AppData.withBoardRank(): AppData {
    val board = board ?: return this
    val rank = boardView().top.indexOfFirst { it.isYou }.takeIf { it >= 0 }?.plus(1) ?: return this
    return copy(boardRanks = boardRanks + (board.weekId to rank))
}
