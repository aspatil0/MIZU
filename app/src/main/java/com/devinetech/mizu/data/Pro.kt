package com.devinetech.mizu.data

/*
 * What's free and what needs Mizu Pro. These rules read AppData.proUnlocked, so they also work
 * offline and in background reminders.
 *
 * Limits only change what's used. They never change what's saved: someone whose Pro ends keeps
 * every buddy they collected, and gets their theme and custom interval back if they return.
 */

const val FREE_BUDDY_COUNT = 20

/** The buddies anyone can collect. */
val FREE_BUDDIES: List<Buddy> = Buddies.all.take(FREE_BUDDY_COUNT)

private val freeIds = FREE_BUDDIES.map { it.id }.toSet()

fun AppData.canCollect(buddy: Buddy): Boolean = proUnlocked || buddy.id in freeIds

/** True while there's a daily buddy left to meet. */
fun AppData.hasNewDailyBuddy(): Boolean = Buddies.daily.any { it.id !in collected && canCollect(it) }

/** The theme to show. Tree and Body need Pro. */
val AppData.activeTheme: FillTheme
    get() = if (proUnlocked) fillTheme else FillTheme.BUDDY

/**
 * The interval to use. Custom intervals need Pro, so without it a custom one moves up to the
 * next standard interval: never more reminders than the user asked for.
 */
fun ReminderSettings.intervalFor(pro: Boolean): Int = when {
    pro || intervalMin in REMINDER_INTERVALS -> intervalMin
    else -> REMINDER_INTERVALS.firstOrNull { it >= intervalMin } ?: REMINDER_INTERVALS.last()
}

/**
 * Saves whether Pro is unlocked. Unlocking it also awards any Legendary buddies the best streak
 * has already earned.
 */
fun AppData.withPro(unlocked: Boolean, now: Long = System.currentTimeMillis()): AppData =
    copy(proUnlocked = unlocked).withUnlocks(now)
