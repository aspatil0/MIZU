package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

/*
 * Drop Legends: Pro's 60 avatars, one a goal day, each filling a glass water drop on Today. Day 1
 * is Ronin, day 60 is Mizu. A missed day loses nothing: the same legend waits. After all 60, the
 * chosen legend fills each day and earns up to three Ascension stars.
 *
 * Like Mori, nothing that's earned is saved: [dropState] works it out from the goal days
 * (DayLog.isDone) after [Drops.startAt], plus [Drops.carried], the avatars already collected in
 * the old Pro crew when Drop Legends started. So a restore, a reinstall or two phones always agree,
 * and an unlock can't be counted twice. This is the only place it's worked out.
 *
 * Pictures are res/drawable-nodpi/drop_<id>.webp (and drop_<id>_256.webp), made by
 * tools/art/convert_images.py. Never change an id: it's saved and finds the picture.
 */

/** Six rarities, ten legends each, in day order. */
enum class DropRarity(@StringRes val nameRes: Int) {
    COMMON(R.string.drop_rarity_common),
    RARE(R.string.drop_rarity_rare),
    ADVANCED(R.string.drop_rarity_advanced),
    ELITE(R.string.drop_rarity_elite),
    LEGENDARY(R.string.drop_rarity_legendary),
    MYTHIC(R.string.drop_rarity_mythic)
}

/** What drifts around a legend when it unlocks (Advanced and up). */
enum class DropElement { PETALS, LEAVES, SPARKS, SNOW, EMBERS, STARS, BUBBLES }

/**
 * One legend. [day] is its place (1 to 60), which sets its rarity; [colour] is its signature colour
 * (ARGB): its glow, its water and its particles.
 */
class DropLegend(
    val id: String,
    val name: String,
    val title: String,
    val colour: Long,
    val element: DropElement,
    val day: Int
) {
    val rarity: DropRarity get() = DropRarity.entries[(day - 1) / 10]
}

object DropLegends {
    private fun l(id: String, name: String, title: String, colour: Long, element: DropElement) = Triple(id, name, Triple(title, colour, element))

    private val list = listOf(
        // Common
        l("ronin", "Ronin", "The Samurai", 0xFFF4A6C0, DropElement.PETALS),
        l("kaizen", "Kaizen", "The Wanderer", 0xFFD7263D, DropElement.LEAVES),
        l("sora", "Sora", "The Summit Seeker", 0xFFFFB547, DropElement.SNOW),
        l("zenro", "Zenro", "The Wind Monk", 0xFF5FE3B0, DropElement.LEAVES),
        l("nami", "Nami", "The Ocean Song", 0xFF3FE0E8, DropElement.BUBBLES),
        l("veyron", "Veyron", "The Arc Striker", 0xFF22D3FF, DropElement.SPARKS),
        l("lumos", "Lumos", "The Spirit Fox", 0xFFA8DCFF, DropElement.STARS),
        l("kai", "Kai", "The Lantern Fisher", 0xFFFFC857, DropElement.EMBERS),
        l("orbit", "Orbit", "The Star Sentinel", 0xFF3D7BFF, DropElement.STARS),
        l("kitsune", "Kitsune", "The Mirage Spirit", 0xFFB79CFF, DropElement.PETALS),
        // Rare
        l("mizuki", "Mizuki", "The Water Priestess", 0xFF7CC8FF, DropElement.PETALS),
        l("astra", "Astra", "The Stargazer", 0xFF9B6BFF, DropElement.STARS),
        l("nyx", "Nyx", "The Shadow Blade", 0xFF8A4DFF, DropElement.SPARKS),
        l("auron", "Auron", "The Sunforged Knight", 0xFFFFC93C, DropElement.EMBERS),
        l("elara", "Elara", "The Ice Empress", 0xFFA8E6FF, DropElement.SNOW),
        l("nepta", "Nepta", "The Tide Guardian", 0xFF2D5BD8, DropElement.BUBBLES),
        l("flora", "Flora", "The Nature Warden", 0xFF6CCB4F, DropElement.LEAVES),
        l("ryuu", "Ryuu", "The Flowing Dragon", 0xFF2F9BFF, DropElement.BUBBLES),
        l("ignis", "Ignis", "The Ember Salamander", 0xFFFF8A2E, DropElement.EMBERS),
        l("fenrir", "Fenrir", "The Moon Wolf", 0xFF9DB8E0, DropElement.SNOW),
        // Advanced: the Shinobi Clan
        l("hayate", "Hayate", "The Moon Blade", 0xFFA8DCFF, DropElement.STARS),
        l("akuma", "Akuma", "The Red Oni", 0xFFE53935, DropElement.LEAVES),
        l("kasa", "Kasa", "The Straw Hat Ronin", 0xFFFFC14D, DropElement.EMBERS),
        l("shiden", "Shiden", "The Violet Bolt", 0xFF9C5CFF, DropElement.SPARKS),
        l("take", "Take", "The Bamboo Shadow", 0xFF9BE34A, DropElement.LEAVES),
        l("homura", "Homura", "The Fire Claw", 0xFFFF6A1F, DropElement.EMBERS),
        l("hyouga", "Hyouga", "The Frost Fang", 0xFFE6F4FF, DropElement.SNOW),
        l("suiren", "Suiren", "The Water Dancer", 0xFF3FA9FF, DropElement.BUBBLES),
        l("kinjo", "Kinjo", "The Golden Storm", 0xFFFFE14D, DropElement.SPARKS),
        l("sakuya", "Sakuya", "The Pink Moon", 0xFFFF4FA8, DropElement.PETALS),
        // Elite: Bonded Warriors
        l("seiryu", "Seiryu", "The Dragon Bond", 0xFF3D8BFF, DropElement.PETALS),
        l("hanami", "Hanami", "The Blossom Maiden", 0xFFFF9EC7, DropElement.PETALS),
        l("cipher", "Cipher", "The Ghost Code", 0xFF22F0FF, DropElement.SPARKS),
        l("garo", "Garo", "The Wolf Rider", 0xFF9FD8F5, DropElement.SNOW),
        l("kaen", "Kaen", "The Flame Queen", 0xFFFF3B2F, DropElement.EMBERS),
        l("sylva", "Sylva", "The Forest Dryad", 0xFF5FD35F, DropElement.LEAVES),
        l("selene", "Selene", "The Star Weaver", 0xFF5B5BE6, DropElement.STARS),
        l("veer", "Veer", "The Lion Warrior", 0xFFFF9933, DropElement.EMBERS),
        l("yukihime", "Yukihime", "The Fox Princess", 0xFFFF6F91, DropElement.PETALS),
        l("bjorn", "Bjorn", "The Raven Jarl", 0xFF3FD6C2, DropElement.SNOW),
        // Legendary
        l("nefera", "Nefera", "The Sun Queen", 0xFFE8B84A, DropElement.EMBERS),
        l("raiken", "Raiken", "The Storm Emperor", 0xFF3D7BFF, DropElement.SPARKS),
        l("orion", "Orion", "The Astral Seer", 0xFFFFC93C, DropElement.STARS),
        l("levia", "Levia", "The Ocean Sovereign", 0xFF1EB3A8, DropElement.BUBBLES),
        l("vardan", "Vardan", "The Earth Titan", 0xFF6E9F3A, DropElement.LEAVES),
        l("pyrin", "Pyrin", "The Eternal Phoenix", 0xFFFFB020, DropElement.EMBERS),
        l("auriel", "Auriel", "The Dawn Herald", 0xFFFFD77A, DropElement.STARS),
        l("umbra", "Umbra", "The Void General", 0xFF6A2DBF, DropElement.SPARKS),
        l("kairos", "Kairos", "The Time Keeper", 0xFFC9883A, DropElement.STARS),
        l("akashi", "Akashi", "The Crimson Oni Lord", 0xFFC8102E, DropElement.LEAVES),
        // Mythic
        l("renge", "Renge", "The Lotus Empress", 0xFFF5E2A8, DropElement.PETALS),
        l("tenjin", "Tenjin", "The Celestial Guardian", 0xFFE6C15C, DropElement.STARS),
        l("eden", "Eden", "The World Tree", 0xFF2ECC71, DropElement.LEAVES),
        l("kirin", "Kirin", "The Thunder Qilin", 0xFFC9D3DE, DropElement.SPARKS),
        l("nova", "Nova", "The Starborn", 0xFFFF5FA2, DropElement.STARS),
        l("solaris", "Solaris", "The Sun Emperor", 0xFFFFD23F, DropElement.EMBERS),
        l("shogun", "Shogun", "The Eternal Shogun", 0xFFE0B040, DropElement.PETALS),
        l("obsidian", "Obsidian", "The Black Knight", 0xFFFF6A2B, DropElement.EMBERS),
        l("aurora", "Aurora", "The Sky Spirit", 0xFF7CF5B5, DropElement.STARS),
        l("mizu", "Mizu", "The Water God", 0xFF5FE6FF, DropElement.BUBBLES)
    )

    val all: List<DropLegend> = list.mapIndexed { i, (id, name, rest) -> DropLegend(id, name, rest.first, rest.second, rest.third, i + 1) }

    const val COUNT = 60

    private val byId = all.associateBy { it.id }
    fun byId(id: String?): DropLegend? = byId[id]

    /** Mizu, the final reward: what fills after all 60 until another is chosen. */
    val last: DropLegend get() = all.last()
}

/** Ascension stars per legend, after all 60 are collected. */
const val MAX_STARS = 3

/** What's saved for Drop Legends. Everything else is worked out by [dropState]. Only add fields, with defaults. */
@Serializable
data class Drops(
    /** When Drop Legends started (epoch ms). Goal days reached after it unlock legends. */
    val startAt: Long? = null,
    /** Avatars already collected in the old Pro crew then: the first this many legends are unlocked. */
    val carried: Int = 0,
    /** Legends (by id) seen since they unlocked: no "New" dot. */
    val seen: List<String> = emptyList(),
    /** The legend picked as active, newest last. After all 60, it's the one Today fills. */
    val active: List<DropChoice> = emptyList(),
    /** How many unlocks have been celebrated on screen, in order. */
    val celebrated: Int = 0,
    /** Ronin's first appearance on Today (a slow push-in under a moonlit glow) has been shown. */
    val heroShown: Boolean = false,
    /**
     * How many legends were unlocked when the free limit of 20 arrived (-1 until then). They stay
     * unlocked without Premium: nothing anyone already had is taken away.
     */
    val kept: Int = -1
)

@Serializable
data class DropChoice(val at: Long, val id: String)

/** Drop Legends on a given day, worked out from the goal days. */
data class DropState(
    /** How many legends are unlocked: always the first this many, in day order. */
    val unlocked: Int,
    /** When each unlocked legend unlocked (epoch ms), by day order; 0 for those carried over. */
    val unlockedAt: List<Long>,
    /** The legend Today shows. */
    val today: DropLegend,
    /** Today's goal is reached: [today] is full (it unlocked today, or it's ascending). */
    val filledToday: Boolean,
    /** Tomorrow's legend, shown as a locked teaser once today's is full. */
    val next: DropLegend?,
    /** Ascension stars, by id (only legends with at least one). */
    val stars: Map<String, Int>,
    /** The legend picked as active, if any. */
    val active: DropLegend?,
    /** How many legends the package allows (20 free, 60 with Premium). */
    val limit: Int = DropLegends.COUNT,
    /** Goal days have earned more legends than the package allows: the next one waits for Premium. */
    val waitingForPremium: Boolean = false
) {
    val allCollected: Boolean get() = unlocked >= DropLegends.COUNT
    fun isUnlocked(legend: DropLegend): Boolean = legend.day <= unlocked
    fun unlockedAt(legend: DropLegend): Long? = unlockedAt.getOrNull(legend.day - 1)
    fun stars(legend: DropLegend): Int = stars[legend.id] ?: 0
    /** Locked because of the package (past the free 20), not because it's still to be earned. */
    fun needsPremium(legend: DropLegend): Boolean = legend.day > limit
    /** The first legend Premium would let in, while the package holds them back. */
    val nextPremium: DropLegend? get() = if (limit < DropLegends.COUNT) DropLegends.all.getOrNull(limit) else null
}

/** The old Pro crew's collected avatars: what Drop Legends carries over, in order. */
fun AppData.oldCrewCount(): Int = CrewAvatars.all.count { hasCrew(it) }.coerceAtMost(DropLegends.COUNT)

/** A goal day after [Drops.startAt], and when its goal was reached. */
private class GoalTime(val date: LocalDate, val at: Long)

/** The goal days reached after [start], up to [today], in time order. */
private fun AppData.goalsAfter(start: Long, today: LocalDate, zone: ZoneId): List<GoalTime> =
    days.values.mapNotNull { day ->
        if (!day.isDone) return@mapNotNull null
        val date = runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return@mapNotNull null
        if (date > today) return@mapNotNull null
        // Old days reached before times were kept count at the end of their day.
        val at = day.goalReachedAt ?: date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        if (at <= start) null else GoalTime(date, at)
    }.sortedBy { it.at }

/**
 * Drop Legends on [today]: the first legends unlock in order, one per goal day after the start
 * (plus those carried over); after all 60, each goal day gives the active legend a star.
 *
 * Without Premium only the first 20 unlock (Premium.legends). Goal days past that are still
 * counted, so Premium later brings in every legend already earned. What was carried over from the
 * old crew always stays.
 */
fun AppData.dropState(today: LocalDate = today(), zone: ZoneId = ZoneId.systemDefault()): DropState {
    val all = DropLegends.all
    val start = drops.startAt
    val carried = if (start == null) oldCrewCount() else drops.carried.coerceIn(0, DropLegends.COUNT)
    val goals = if (start == null) emptyList() else goalsAfter(start, today, zone)
    val limit = maxOf(premium.legends, carried, drops.kept).coerceAtMost(DropLegends.COUNT)
    val earned = (carried + goals.size).coerceAtMost(DropLegends.COUNT)
    val unlocked = earned.coerceAtMost(limit)
    val held = limit < DropLegends.COUNT && carried + goals.size > limit
    val unlockedAt = (0 until unlocked).map { k -> if (k < carried) 0L else goals[k - carried].at }

    fun activeAt(at: Long): DropLegend? =
        drops.active.filter { it.at <= at }.maxByOrNull { it.at }?.let { DropLegends.byId(it.id) }

    // Goal days after the 60th unlock: each gives the active legend (Mizu if none) a star.
    val stars = mutableMapOf<String, Int>()
    val lastUnlockGoal = DropLegends.COUNT - carried - 1
    goals.forEachIndexed { i, g ->
        if (i <= lastUnlockGoal || limit < DropLegends.COUNT) return@forEachIndexed
        val legend = activeAt(g.at)?.takeIf { it.day <= DropLegends.COUNT } ?: DropLegends.last
        stars[legend.id] = ((stars[legend.id] ?: 0) + 1).coerceAtMost(MAX_STARS)
    }

    val doneToday = isDayDone(today)
    val active = drops.active.maxByOrNull { it.at }?.let { DropLegends.byId(it.id) }?.takeIf { it.day <= unlocked }
    val unlockedToday = goals.isNotEmpty() && goals.last().date == today && goals.size + carried <= limit
    val (shown, filled, next) = when {
        // Held back by the package: the last free legend stays on Today, with the next as a teaser.
        held || (unlocked >= limit && limit < DropLegends.COUNT && unlocked > 0 && !unlockedToday) ->
            Triple(all[unlocked - 1], doneToday, all[unlocked])
        // The last one unlocked today: it's full, and tomorrow's waits as a teaser.
        unlockedToday -> Triple(all[unlocked - 1], true, all.getOrNull(unlocked))
        unlocked >= DropLegends.COUNT -> Triple(active ?: DropLegends.last, doneToday, null)
        // Reached before the start (the day Drop Legends arrived): today's is already counted.
        doneToday && unlocked > 0 -> Triple(all[unlocked - 1], true, all[unlocked])
        else -> Triple(all[unlocked], false, null)
    }
    return DropState(unlocked, unlockedAt, shown, filled, next, stars, active, limit, held)
}

/**
 * The first time this version runs: every legend already unlocked stays unlocked, whatever the
 * package. Later goal days follow the free limit.
 */
fun AppData.withLegendsKept(): AppData {
    if (drops.kept >= 0 || drops.startAt == null) return this
    val unlimited = copy(premium = Premium.LEGEND).dropState().unlocked
    return copy(drops = drops.copy(kept = unlimited))
}

/** The day [legend] unlocked, or null if it's locked or was carried over (the date isn't known). */
fun DropState.unlockDay(legend: DropLegend, zone: ZoneId = ZoneId.systemDefault()): LocalDate? =
    unlockedAt(legend)?.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }

// ---------- Starting, choosing and celebrating ----------

/**
 * Starts Drop Legends once there's a profile. Whatever the old Pro crew had collected carries over
 * as the first legends, already seen and celebrated.
 */
fun AppData.withDropsStart(now: Long = System.currentTimeMillis()): AppData {
    if (profile == null || drops.startAt != null) return this
    val carried = oldCrewCount()
    return copy(
        drops = drops.copy(
            // Anyone already past Ronin has met him: his first-day moment is only for new starts.
            startAt = now, carried = carried, celebrated = carried, heroShown = drops.heroShown || carried > 0,
            seen = (drops.seen + DropLegends.all.take(carried).map { it.id }).distinct()
        )
    )
}

/** Makes [legend] the active one, if it's unlocked. */
fun AppData.withActiveDrop(legend: DropLegend, now: Long = System.currentTimeMillis()): AppData {
    val state = dropState()
    if (!state.isUnlocked(legend) || state.active == legend) return this
    return copy(drops = drops.copy(active = drops.active + DropChoice(now, legend.id)))
}

fun AppData.isNewDrop(legend: DropLegend, state: DropState = dropState()): Boolean =
    state.isUnlocked(legend) && legend.id !in drops.seen

fun AppData.withDropSeen(legend: DropLegend): AppData =
    if (legend.id in drops.seen) this else copy(drops = drops.copy(seen = drops.seen + legend.id))

/** The next unlock to celebrate on screen, in order, or null. */
fun AppData.dropToCelebrate(state: DropState = dropState()): DropLegend? =
    if (drops.startAt == null || drops.celebrated >= state.unlocked) null else DropLegends.all[drops.celebrated]

/**
 * Premium just let in legends that were waiting ([before] is the state without it): only the
 * newest is celebrated; the others show in Crew with their "New" dot.
 */
fun AppData.withLegendsReleased(before: DropState): AppData {
    val after = dropState()
    if (after.unlocked - before.unlocked <= 1) return this
    return copy(drops = drops.copy(celebrated = maxOf(drops.celebrated, after.unlocked - 1)))
}

/**
 * "Hayate is waiting": shown to a free user on a goal day once the 20 free legends are in and the
 * next one is held back for Premium, at most once a day.
 */
fun AppData.legendsCardToShow(state: DropState = dropState()): DropLegend? {
    if (premium.isPremium || profile == null || !isFocus) return null
    val next = state.nextPremium ?: return null
    if (state.unlocked < state.limit || !isDayDone(today()) || legendsCardDay == todayKey()) return null
    return next
}

fun AppData.withLegendsCardShown(): AppData = copy(legendsCardDay = todayKey())

/** [legend]'s unlock has been celebrated (it's seen too). Celebrations go in order and never back. */
fun AppData.withDropCelebrated(legend: DropLegend): AppData {
    val count = maxOf(drops.celebrated, legend.day)
    return copy(drops = drops.copy(celebrated = count, seen = (drops.seen + legend.id).distinct()))
}

// ---------- Text ----------

/** "Ronin, The Samurai, Common, unlocked", for TalkBack. */
fun DropLegend.describe(unlocked: Boolean): Txt =
    if (unlocked) Txt(R.string.drop_desc_unlocked, name, title, Txt(rarity.nameRes))
    else Txt(R.string.drop_desc_locked, day, Txt(rarity.nameRes))

/** The line on a shared card: "Ronin · The Samurai". */
fun DropLegend.shareText(): Txt = Txt(R.string.drop_share_text, name, title)

// ---------- Joining two copies ----------

/**
 * Joins two copies without losing anything: the earlier start (with what it carried over, as a
 * pair), every choice, everything seen, and the higher count celebrated.
 */
fun Drops.joinedWith(other: Drops): Drops {
    val first = listOf(this, other).filter { it.startAt != null }.minByOrNull { it.startAt!! }
    return Drops(
        startAt = first?.startAt,
        carried = first?.carried ?: 0,
        // In the legends' order, so the join comes out the same whichever copy goes first.
        seen = (seen + other.seen).distinct().sortedWith(compareBy({ DropLegends.byId(it)?.day ?: Int.MAX_VALUE }, { it })),
        active = (active + other.active).distinct().sortedWith(compareBy({ it.at }, { it.id })),
        celebrated = maxOf(celebrated, other.celebrated),
        heroShown = heroShown || other.heroShown,
        kept = maxOf(kept, other.kept)
    )
}
