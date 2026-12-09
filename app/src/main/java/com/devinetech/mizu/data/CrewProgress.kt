package com.devinetech.mizu.data

/*
 * Pro's crew collection: what's collected (the shared slots: AppData.collected and buddyDates),
 * how long each avatar has been active, which ones are still "New", and how a locked one unlocks.
 * Day counts and the seen list sync as users/{uid}.crew and are joined, never lost.
 */

/** When [avatar] was collected (epoch milliseconds), 0 if before dates were kept, or null if not yet. */
fun AppData.crewCollectedAt(avatar: CrewAvatar): Long? =
    if (avatar.buddyId in collected) buddyDates[avatar.buddyId] ?: 0L else null

fun AppData.hasCrew(avatar: CrewAvatar): Boolean = avatar.buddyId in collected

/** How many days [avatar] has been the one Home fills. */
fun AppData.crewDaysOf(avatar: CrewAvatar): Int = crewDays[avatar.id] ?: 0

/** Collected, but not seen yet since: it wears a "New" dot. */
fun AppData.isNewCrew(avatar: CrewAvatar): Boolean = hasCrew(avatar) && avatar.id !in crewSeen

fun AppData.withCrewSeen(avatar: CrewAvatar): AppData =
    if (avatar.id in crewSeen) this else copy(crewSeen = crewSeen + avatar.id)

/**
 * Counts today once for the active avatar (the one Home fills). The very first time, everything
 * already collected is marked seen, so an existing crew doesn't light up with "New" dots.
 */
fun AppData.withCrewDay(): AppData {
    if (profile == null) return this
    val today = todayKey()
    if (crewCountedDay == today) return this
    val first = crewCountedDay == null
    val active = shownVessel().crew
    val seen = if (first) (crewSeen + CrewAvatars.all.filter { hasCrew(it) }.map { it.id }).distinct() else crewSeen
    return copy(
        crewDays = crewDays + (active.id to crewDaysOf(active) + 1),
        crewSeen = seen,
        crewCountedDay = today
    )
}

/** How a crew slot unlocks, worked out from the same rules as Playful's buddies. */
sealed interface CrewUnlock {
    data object Collected : CrewUnlock
    /** It's today's: reaching today's goal collects it. */
    data object Today : CrewUnlock
    /** It's the [n]th in line: it unlocks on the [n]th goal day from now. */
    data class GoalDay(val n: Int) : CrewUnlock
    /** A Legendary slot: it unlocks at a [days]-day streak. */
    data class Streak(val days: Int) : CrewUnlock
    /** It needs a package first. */
    data class Plan(val plan: Premium) : CrewUnlock
}

fun AppData.crewUnlock(avatar: CrewAvatar): CrewUnlock {
    if (hasCrew(avatar)) return CrewUnlock.Collected
    val buddy = Buddies.byId(avatar.buddyId)
    buddy.streakDays?.let { return CrewUnlock.Streak(it) }
    if (!canCollect(buddy)) return CrewUnlock.Plan(buddy.neededPlan())
    val today = todayLog()
    if (today?.characterId == buddy.id && !today.isDone) return CrewUnlock.Today
    // Daily slots come in line, one per goal day, skipping any already collected. Today's (still to
    // fill) is first in line, so the n-th in line unlocks on the n-th goal day from now.
    val line = Buddies.daily.filter { it.id !in collected && canCollect(it) }
    val i = line.indexOfFirst { it.id == buddy.id }
    return CrewUnlock.GoalDay(if (i < 0) line.size + 1 else i + 1)
}

/** Joins two copies of the day counts: the higher count for each avatar wins, so none goes down. */
fun joinCrewDays(a: Map<String, Int>, b: Map<String, Int>): Map<String, Int> =
    (a.keys + b.keys).associateWith { maxOf(a[it] ?: 0, b[it] ?: 0) }
