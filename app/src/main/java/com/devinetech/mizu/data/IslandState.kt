package com.devinetech.mizu.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.ZonedDateTime

/*
 * The island: the streak as a place. The ocean is the streak. When you drink, the water and your
 * crew stay. When you stop, the water drains and the crew sails off on a raft (leaving a message in
 * a bottle). When you come back, the water returns and the crew comes home, one buddy a day.
 *
 * Everything here is worked out from the day history, so a reinstall, a restore from the cloud or
 * the debug date jump all give the same island. Streaks and "done" come from Streaks.kt and
 * DayLog.isDone: there's no second definition here.
 */

/** Never rename a constant: it may be saved. */
@Serializable
enum class IslandMood { THRIVING, WAITING, SCARED, DEPARTED, RETURNING }

/** What the user has chosen for their island. Saved with everything else, and backed up for accounts. */
@Serializable
data class Island(
    /** Empty means "<first name>'s Island". */
    val name: String = "",
    /** Buddy ids in order. Empty means the default crew. Buddies away keep their place. */
    val crew: List<String> = emptyList(),
    /** Settings > Island > Gentle mode: the crew never leaves; the worst is SCARED. */
    val gentle: Boolean = false,
    /** Settings > Island > Notifications. */
    val notify: Boolean = true,
    /** The highest growth level already celebrated (see [IslandItem]), so each one plays once. */
    val grownSeen: Int = 0,
    /** Moments already shown or sent, like "n-scared@2026-03-11". Only the newest are kept. */
    val seen: List<String> = emptyList()
)

object IslandRules {
    const val NAME_MAX = 24
    const val CREW_SLOTS = 5
    const val EXTRA_SLOT_AT = 21
    const val DEPART_AFTER_MISSED_DAYS = 3
    const val WAITING_DROP_FROM_HOUR = 17
    const val WAITING_LOWEST = 0.85f
    const val SCARED_LEVEL = 0.5f

    /** How far back to look for the last time the crew left. */
    const val HISTORY_DAYS = 400
}

/**
 * What grows on the island with the best streak. Grown things stay forever. The island is painted
 * in four stages (each adds its things to the one before) plus a rainbow: the last item of each
 * level is the one its celebration and story are about.
 */
enum class IslandItem(val bestStreak: Int) {
    HUT(0),
    COCONUT_TREE(0),
    SECOND_TREE(7),
    PIER(7),
    SECOND_HUT(14),
    GARDEN(14),
    WATERFALL(30),
    LIGHTHOUSE(30),
    RAINBOW(60)
}

/** The best streaks where the island changes stage: 2 at 7, 3 at 14 and 4 at 30. */
val ISLAND_STAGE_AT = listOf(7, 14, 30)

/** Which painted stage the island is at, 1 to 4, by the best streak. Never goes down. */
fun islandStageFor(bestStreak: Int): Int = 1 + ISLAND_STAGE_AT.count { bestStreak >= it }

fun AppData.islandStage(): Int = islandStageFor(bestStreak())

/** Everything grown so far, by the best streak ever (never taken away). */
fun AppData.islandItems(): List<IslandItem> {
    val best = bestStreak()
    return IslandItem.entries.filter { best >= it.bestStreak }
}

/** Marks a moment as shown or sent, keeping only the last 30. */
fun AppData.withStorySeen(vararg keys: String): AppData =
    copy(island = island.copy(seen = (island.seen + keys).distinct().takeLast(30)))

/** The newest growth level: the index of the last grown [IslandItem]'s threshold, counted from 1. */
fun AppData.islandGrowth(): Int = IslandItem.entries.map { it.bestStreak }.distinct().count { bestStreak() >= it && it > 0 }

/** The items that grew at levels not yet celebrated. */
fun AppData.newIslandItems(): List<IslandItem> {
    val thresholds = IslandItem.entries.map { it.bestStreak }.distinct().filter { it > 0 }
    val unseen = thresholds.drop(island.grownSeen).filter { bestStreak() >= it }
    return IslandItem.entries.filter { it.bestStreak in unseen }
}

fun AppData.crewSlots(): Int = IslandRules.CREW_SLOTS + if (bestStreak() >= IslandRules.EXTRA_SLOT_AT) 1 else 0

/** Buddies that can be in the crew: Mizu always, and every collected buddy. */
fun AppData.crewChoices(): List<String> = (listOf("mizu") + collected).distinct()

/** The crew: the chosen one (only buddies still choosable), or Mizu plus the first collected buddies. */
fun AppData.islandCrew(): List<String> {
    val choices = crewChoices()
    val chosen = island.crew.filter { it in choices }.distinct()
    return (chosen.ifEmpty { choices }).take(crewSlots())
}

/** "Aditya's Island", or the name chosen in Settings. */
fun AppData.islandName(): Txt {
    val custom = island.name.trim()
    if (custom.isNotEmpty()) return Txt(com.devinetech.mizu.R.string.island_custom_name, custom.take(IslandRules.NAME_MAX))
    val first = profile?.name?.trim()?.split(' ')?.firstOrNull().orEmpty()
    return if (first.isEmpty()) Txt(com.devinetech.mizu.R.string.island_title_plain)
    else Txt(com.devinetech.mizu.R.string.island_title, first)
}

/**
 * The island right now.
 * @property waterLevel 1.0 is a full ocean, 0.0 is fully drained.
 * @property home crew members on the island. [away] are out on the raft and come back one goal day at a time.
 * @property waveToday today is a comeback: the water rushes back in.
 * @property arrivingToday the buddy who sailed home today, if any.
 */
data class IslandView(
    val mood: IslandMood,
    val waterLevel: Float,
    val crew: List<String>,
    val home: List<String>,
    val away: List<String>,
    val waveToday: Boolean,
    val arrivingToday: String?,
    val items: List<IslandItem>,
    /** Goal days missed in a row, just before today. */
    val missedDays: Int = 0
)

fun islandStateFor(data: AppData, now: ZonedDateTime): IslandView {
    val today = now.toLocalDate().plusDays(data.dayOffset.toLong())
    val crew = data.islandCrew()
    val items = data.islandItems()
    val firstDay = data.days.keys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.filter { it <= today }.minOrNull()
    fun done(d: LocalDate) = data.isDayDone(d)
    fun counts(d: LocalDate) = firstDay != null && d >= firstDay // days before the user started don't count

    // Missed days in a row, just before today.
    var missed = 0
    var d = today.minusDays(1)
    while (counts(d) && !done(d) && missed < IslandRules.HISTORY_DAYS) {
        missed++
        d = d.minusDays(1)
    }
    val doneToday = done(today)
    val gentle = data.island.gentle
    // Away right now. Once today's goal is done, the first buddy is already sailing home.
    val departedNow = !gentle && missed >= IslandRules.DEPART_AFTER_MISSED_DAYS && !doneToday

    // The last time the crew left: a run of 3+ missed days before today. Since then, one buddy
    // comes home for each goal day (today's counts as soon as it's done).
    var goalDaysSince = 0
    var foundDeparture = false
    if (!gentle && !departedNow) {
        var run = 0
        var day = today
        var scanned = 0
        while (counts(day) && scanned < IslandRules.HISTORY_DAYS) {
            if (done(day)) {
                if (run >= IslandRules.DEPART_AFTER_MISSED_DAYS) break
                run = 0
                goalDaysSince++
            } else if (day != today) {
                run++
            }
            day = day.minusDays(1)
            scanned++
        }
        foundDeparture = run >= IslandRules.DEPART_AFTER_MISSED_DAYS
    }
    val homeCount = when {
        departedNow -> 0
        foundDeparture -> minOf(goalDaysSince, crew.size)
        else -> crew.size
    }
    val home = crew.take(homeCount)
    val away = crew.drop(homeCount)
    val returningFromDeparture = foundDeparture && (homeCount < crew.size || goalDaysSince == crew.size && doneToday)
    val arriving = if (foundDeparture && doneToday && goalDaysSince in 1..crew.size) crew[goalDaysSince - 1] else null

    val mood = when {
        departedNow -> IslandMood.DEPARTED
        doneToday && (missed >= 1 || returningFromDeparture) -> IslandMood.RETURNING
        doneToday -> IslandMood.THRIVING
        missed >= 1 -> IslandMood.SCARED
        else -> IslandMood.WAITING // some of the crew may still be on the way home
    }
    val level = when (mood) {
        IslandMood.THRIVING, IslandMood.RETURNING -> 1f
        IslandMood.SCARED -> IslandRules.SCARED_LEVEL
        IslandMood.DEPARTED -> 0f
        IslandMood.WAITING -> {
            val minutes = now.hour * 60 + now.minute - IslandRules.WAITING_DROP_FROM_HOUR * 60
            if (minutes <= 0) 1f
            else 1f - (1f - IslandRules.WAITING_LOWEST) * (minutes / ((24 - IslandRules.WAITING_DROP_FROM_HOUR) * 60f)).coerceAtMost(1f)
        }
    }
    return IslandView(
        mood = mood,
        waterLevel = level,
        crew = crew,
        home = home,
        away = away,
        waveToday = doneToday && (missed >= 1 || (foundDeparture && goalDaysSince == 1)),
        arrivingToday = arriving,
        items = items,
        missedDays = missed
    )
}

/** The sky behind the island, by the local hour. */
enum class IslandSky { MORNING, DAY, EVENING, NIGHT }

fun islandSkyAt(now: ZonedDateTime): IslandSky = when (now.hour) {
    in 5..8 -> IslandSky.MORNING
    in 9..16 -> IslandSky.DAY
    in 17..19 -> IslandSky.EVENING
    else -> IslandSky.NIGHT
}

// ---------- Notifications ----------

enum class IslandNoticeKind { SCARED, DEPARTED, RETURN, GREW }

/** Something the island has to tell the user. [key] marks it as sent, so it's sent once. */
data class IslandNotice(val kind: IslandNoticeKind, val keys: List<String>, val buddy: String? = null, val item: IslandItem? = null)

/** The hour the "scared" notification can be sent, the day after a miss. */
const val ISLAND_SCARED_HOUR = 10

/**
 * The one notification the island should send now, or null. Happy news first: a buddy coming
 * home, then growth. Then the crew sailing off (once per time they leave), then the scare (once a
 * day, from 10:00). Never with island notifications off, and never before there's a profile.
 */
fun AppData.islandNotice(now: ZonedDateTime): IslandNotice? {
    if (!island.notify || profile == null) return null
    val view = islandStateFor(this, now)
    val today = now.toLocalDate().plusDays(dayOffset.toLong())
    fun fresh(key: String) = key !in island.seen

    view.arrivingToday?.let { buddy ->
        val key = "n-return@$today"
        if (fresh(key)) return IslandNotice(IslandNoticeKind.RETURN, listOf(key), buddy = buddy)
    }
    val reached = IslandItem.entries.filter { it.bestStreak > 0 && bestStreak() >= it.bestStreak }
    val growKeys = reached.map { "n-grow@" + it.bestStreak }.distinct()
    if (growKeys.any(::fresh)) return IslandNotice(IslandNoticeKind.GREW, growKeys, item = reached.last())
    if (view.mood == IslandMood.DEPARTED) {
        // Once each time they leave: the key is the first day of the missed run.
        val key = "n-departed@" + today.minusDays(view.missedDays.toLong())
        if (fresh(key)) return IslandNotice(IslandNoticeKind.DEPARTED, listOf(key))
    }
    if (view.mood == IslandMood.SCARED && now.hour >= ISLAND_SCARED_HOUR) {
        val key = "n-scared@$today"
        if (fresh(key)) return IslandNotice(IslandNoticeKind.SCARED, listOf(key))
    }
    return null
}

fun AppData.withIslandNoticeSent(notice: IslandNotice): AppData = withStorySeen(*notice.keys.toTypedArray())
