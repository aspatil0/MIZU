package com.devinetech.mizu.data

/*
 * What still has to be uploaded, and how two copies of a day are joined. MizuRepository.update
 * calls withChangesSince after every change, so nothing can be missed, including drinks logged
 * from a reminder. Guests never have anything to upload.
 */

/** True if the cloud may be used: there's an account, and it isn't being deleted. */
val AppData.canSync: Boolean get() = hasAccount && account != null && !deletingAccount

val AppData.needsSync: Boolean get() = canSync && (dirtyDays.isNotEmpty() || dirtyState)

// The island's name, crew and settings ride along with the other settings: only a change to them
// is a write, never the island's animations or its state (which come from the day history).
private fun AppData.settingsParts(): List<Any?> =
    listOf(reminders, fillTheme, appTheme, nickname, hideFromBoard, island, style, activeVessel, showQuotes, triedStyles)

/**
 * Everything in users/{uid} that's worth a write by itself. The total amount drunk isn't here:
 * it changes with every drink, so it's saved along with the next of these.
 */
internal fun AppData.stateParts(): List<Any?> = settingsParts() + listOf(
    profile, premium, collected, buddyDates, badgeDates, streak().days, bestStreak(), todayLog()?.characterId,
    crewDays, crewSeen, mori, drops, coins, premiumGrants, freezeSince
)

/** Notes what's different from [before], so it gets uploaded. */
internal fun AppData.withChangesSince(before: AppData, now: Long): AppData {
    // Logging in or out replaces everything at once. Whoever does that decides what to upload.
    if (!hasAccount || !before.hasAccount || account != before.account) return this
    val changedDays = days.filter { (date, day) -> before.days[date] != day }.keys
    val stateChanged = stateParts() != before.stateParts()
    if (changedDays.isEmpty() && !stateChanged) return this
    return copy(
        dirtyDays = dirtyDays + changedDays,
        dirtyState = dirtyState || stateChanged,
        changeCount = changeCount + 1,
        profileAt = if (profile != before.profile) now else profileAt,
        settingsAt = if (settingsParts() != before.settingsParts()) now else settingsAt
    )
}

/**
 * Joins two copies of the same day, without losing or repeating anything. Entries are matched
 * by id. If both have an entry, this copy's version is used. Anything that was undone or
 * removed in either copy stays removed.
 */
fun DayLog.mergedWith(other: DayLog): DayLog {
    val gone = (removed + other.removed).distinct()
    val goneIds = gone.toSet()

    fun <T> join(mine: List<T>, theirs: List<T>, id: (T) -> Long, time: (T) -> Long): List<T> {
        // Only compares the two copies. An old save could repeat an id, and both entries stay.
        val mineIds = mine.map(id).toSet()
        val extra = theirs.filter { id(it) !in mineIds }
        val all = if (extra.isEmpty()) mine else (mine + extra).sortedBy(time)
        return all.filter { id(it) !in goneIds }
    }

    val joined = copy(
        // A finished day keeps the buddy and goal it was finished with.
        characterId = if (isDone && !other.isDone) characterId else other.characterId,
        waterGoalMl = if (other.isDone && !isDone) other.waterGoalMl else waterGoalMl,
        water = join(water, other.water, WaterEntry::id, WaterEntry::time),
        meals = join(meals, other.meals, MealEntry::id, MealEntry::time),
        rewarded = rewarded || other.rewarded,
        removed = gone
    )
    val reached = joined.waterGoalMl > 0 && joined.hydrationMl >= joined.waterGoalMl
    // Undoing clears the time. Without a removed entry, an empty time just means an older copy.
    val undone = listOf(this, other).any { it.goalReachedAt == null && it.removed.isNotEmpty() }
    return joined.copy(
        // If it's only reached now they're joined, withUnlocks sets the time and gives the buddy.
        goalReachedAt = if (undone && !reached) null
        else listOfNotNull(goalReachedAt, other.goalReachedAt).minOrNull()
    )
}

/** The earliest real date for each id. 0 means unknown, so any real date is better. */
internal fun mergeDates(a: Map<String, Long>, b: Map<String, Long>): Map<String, Long> =
    (a.keys + b.keys).associateWith { id -> listOfNotNull(a[id], b[id]).filter { it > 0 }.minOrNull() ?: 0L }

/**
 * Saves what came back from uploading [dates].
 *
 * @param sent each day exactly as it was when its upload started.
 * @param merged each day as it is in the cloud now.
 */
internal fun AppData.withSyncedDays(
    uid: String, dates: Collection<String>, sent: Map<String, DayLog>, merged: Map<String, DayLog>, now: Long
): AppData {
    if (account?.uid != uid) return this
    val newDays = days.toMutableMap()
    val stillDirty = dirtyDays.toMutableSet()
    dates.forEach { date ->
        val current = days[date]
        val cloud = merged[date]
        when {
            current == null || cloud == null -> stillDirty -= date
            current == sent[date] -> {
                newDays[date] = cloud
                stillDirty -= date
            }
            // It changed during the upload, so it has to be uploaded again.
            else -> newDays[date] = current.mergedWith(cloud)
        }
    }
    val synced = copy(days = newDays, dirtyDays = stillDirty, lastSyncAt = now)
    // Joining two phones' drinks can finish today.
    return synced.withUnlocks(now).withChangesSince(synced, now)
}
