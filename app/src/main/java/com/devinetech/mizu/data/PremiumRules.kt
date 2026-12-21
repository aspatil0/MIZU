package com.devinetech.mizu.data

/*
 * What each package unlocks, and the rules for entering codes. Everything reads
 * AppData.premium, so it also works offline and in background reminders.
 *
 * A package only changes what's used, never what's saved. Nobody loses a buddy they've
 * collected, and a saved theme or custom interval works again after an upgrade.
 */

val Premium.customReminders: Boolean get() = this >= Premium.PRO
val Premium.disciplineScore: Boolean get() = this >= Premium.PRO

/** Legendary buddies wear gold, and the Dojo shows a Legend badge. */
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

// ---------- Google Play ----------

/** The one-time product ids, exactly as created in Play Console. They can never be renamed there. */
val PLAY_PRODUCTS: Map<String, Premium> =
    mapOf("mizu_starter" to Premium.STARTER, "mizu_pro" to Premium.PRO, "mizu_legend" to Premium.LEGEND)

/** The biggest package among these products. */
fun planForProducts(ids: List<String>): Premium = ids.mapNotNull { PLAY_PRODUCTS[it] }.maxOrNull() ?: Premium.NONE

/** Saves a bought package. It never lowers the one already there. */
fun AppData.withPurchase(plan: Premium, now: Long = System.currentTimeMillis()): AppData =
    if (plan > premium) withPremium(plan, now) else this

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
    return if (plan > premium) fresh.withPremium(plan, now) to RedeemResult.Unlocked(plan)
    else fresh to RedeemResult.AlreadyIncluded(premium)
}
