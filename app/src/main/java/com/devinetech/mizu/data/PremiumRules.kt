package com.devinetech.mizu.data

/*
 * What each package unlocks, and the rules for entering codes. Everything reads
 * AppData.premium, so it also works offline and in background reminders.
 *
 * A package only changes what's used, never what's saved. Nobody loses a buddy they've
 * collected, and a saved theme or custom interval works again after an upgrade.
 */

/*
 * Free and Premium. Free: water and meal tracking, reminders (custom ones too), the streak, ranks
 * (with the Discipline score), badges, Day and Week stats, cloud backup, buddies and avatars 1 to 20,
 * Mori with one land (Home Meadow) and neem, and the small widget.
 *
 * Premium (the lifetime purchase, mizu_lifetime, which is Legend): all 60 avatars and buddies, all
 * themes, Month and All-time stats, every Mori land and tree (bought with coins), every widget and
 * icon, streak freezes, and the Legend frame on the profile and the leaderboard.
 *
 * A package from a code (Starter, Pro or Legend, before Google Play) counts as Premium, and keeps
 * exactly what it had: the buddies, avatars and themes of its own size.
 */
val Premium.isPremium: Boolean get() = this > Premium.NONE

/** Buddies and Drop Legends without Premium: the first 20. */
const val FREE_AVATARS = 20

/** Custom reminders and the Discipline score are free (they used to need Pro). */
val Premium.customReminders: Boolean get() = true
val Premium.disciplineScore: Boolean get() = true

/** Month and All-time stats. Day and Week are free. */
val Premium.longStats: Boolean get() = isPremium

/** Every Mori land and tree. Without Premium: Home Meadow and neem (and anything already bought). */
val Premium.allMori: Boolean get() = isPremium

/** The wide widget, and every app icon but the classic one (and the progress icon). */
val Premium.allWidgets: Boolean get() = isPremium
val Premium.iconPacks: Boolean get() = isPremium

/** One streak freeze a week (see Streaks.kt). */
val Premium.streakFreezes: Boolean get() = isPremium

/**
 * How many Drop Legends can be unlocked: 20 free, all 60 with Premium. Every code package had all
 * 60 before (legends had no limit then), so it keeps them.
 */
val Premium.legends: Int get() = if (isPremium) 60 else FREE_AVATARS

/** Legendary buddies wear gold, and the Legend frame shows on the profile and the leaderboard. */
val Premium.legendPerks: Boolean get() = this >= Premium.LEGEND

fun Premium.includes(theme: FillTheme): Boolean = this >= theme.neededPlan()

/** The smallest package with this theme. */
fun FillTheme.neededPlan(): Premium = when (this) {
    FillTheme.BUDDY -> Premium.NONE
    FillTheme.TREE -> Premium.STARTER
    FillTheme.BODY -> Premium.PRO
}

private val buddyNumber: Map<String, Int> =
    Buddies.all.withIndex().associate { (index, buddy) -> buddy.id to index + 1 }

/** The smallest package that can collect this buddy, going by its number in the crew. */
fun Buddy.neededPlan(): Premium {
    val number = buddyNumber[id] ?: return Premium.PRO
    return Premium.entries.first { number <= it.buddies }
}

fun AppData.canCollect(buddy: Buddy): Boolean = premium >= buddy.neededPlan()

/** True while there's a daily buddy left to meet. */
fun AppData.hasNewDailyBuddy(): Boolean = Buddies.daily.any { it.id !in collected && canCollect(it) }

/** The theme to show. The saved choice stays, in case the user upgrades. */
val AppData.activeTheme: FillTheme
    get() = if (premium.includes(fillTheme)) fillTheme else FillTheme.BUDDY

/** The water interval to use, in minutes. */
val AppData.activeInterval: Int get() = reminders.intervalFor(premium)

/**
 * Without custom reminders, a custom interval moves up to the next standard one: never more
 * reminders than the user asked for.
 */
fun ReminderSettings.intervalFor(plan: Premium): Int = when {
    plan.customReminders || intervalMin in REMINDER_INTERVALS -> intervalMin
    else -> REMINDER_INTERVALS.firstOrNull { it >= intervalMin } ?: REMINDER_INTERVALS.last()
}

/** Saves a package. Legendary buddies that the best streak has already earned join straight away. */
fun AppData.withPremium(plan: Premium, now: Long = System.currentTimeMillis()): AppData =
    copy(premium = plan).withUnlocks(now)

// ---------- Codes ----------

object CodeLimits {
    const val LENGTH = 4
    const val MAX_TRIES = 5
    const val LOCK_MS = 60_000L
}

sealed interface RedeemResult {
    data class Unlocked(val plan: Premium) : RedeemResult
    data class Invalid(val triesLeft: Int) : RedeemResult
    data class Locked(val waitMs: Long) : RedeemResult

    /** A real code, but for the current package or a smaller one. */
    data class AlreadyIncluded(val current: Premium) : RedeemResult
}

/** How long until another code can be tried. The wait is saved, so restarting the app doesn't skip it. */
fun AppData.codeWaitMs(now: Long): Long {
    val left = codeLockedUntil - now
    // More than a full wait means the clock was moved back, so don't lock the user out for longer.
    return if (left in 1..CodeLimits.LOCK_MS) left else 0
}

/** Tries a code. [planFor] returns the code's package, or null if the code is wrong. */
fun AppData.redeem(
    code: String, now: Long, planFor: (String) -> Premium?
): Pair<AppData, RedeemResult> {
    val wait = codeWaitMs(now)
    if (wait > 0) return this to RedeemResult.Locked(wait)

    val plan = planFor(code)
    if (plan == null || plan == Premium.NONE) {
        val fails = codeFails + 1
        return if (fails >= CodeLimits.MAX_TRIES) {
            copy(codeFails = 0, codeLockedUntil = now + CodeLimits.LOCK_MS) to
                RedeemResult.Locked(CodeLimits.LOCK_MS)
        } else {
            copy(codeFails = fails) to RedeemResult.Invalid(CodeLimits.MAX_TRIES - fails)
        }
    }
    val fresh = copy(codeFails = 0, codeLockedUntil = 0)
    return if (plan > premium) fresh.withCodeGrant(plan, now) to RedeemResult.Unlocked(plan)
    else fresh to RedeemResult.AlreadyIncluded(premium)
}
