package com.devinetech.mizu.billing

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.devinetech.mizu.data.LIFETIME_PLAN
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.PlayPurchase
import com.devinetech.mizu.data.PlayState
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.ownsPlayPurchaseHere
import com.devinetech.mizu.data.redeem
import com.devinetech.mizu.data.withPlayPurchases
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Where people buy a package for now. */
const val CONTACT_URL = "https://patiladityaraj.netlify.app/#contact"

enum class PurchaseResult {
    SUCCESS, CANCELLED, UNAVAILABLE,

    /** The contact page opened. Nothing is unlocked until a code is entered. */
    CONTACT_OPENED,

    /** Google Play is waiting for the payment (cash, a bank transfer…). Nothing unlocks until it's paid. */
    PENDING
}

/** What "Restore purchases" found. */
enum class RestoreResult {
    /** A lifetime purchase this Play account owns unlocks the package. */
    RESTORED,
    /** Google Play answered: this Play account owns no lifetime purchase. */
    NOTHING,
    /** Google Play couldn't be asked (offline, no Play Store). Nothing was changed. */
    UNAVAILABLE
}

/**
 * The only way the app learns which package the user has.
 *
 * Implementations must save it with [com.devinetech.mizu.data.withPremium] through
 * [MizuRepository.update]. All the rules read that saved value (see data/PremiumRules.kt), so
 * they also work offline and in the background.
 *
 * The app uses [PlayEntitlementRepository]: Google Play Billing, with one product, the lifetime
 * purchase (Purchases.kt). It isn't a [CodeRedeemer], so the app hides everything about codes by
 * itself; packages people already unlocked with a code are kept as code grants.
 *
 * There's no server on the Spark plan to check purchases, so users/{uid} (premium and
 * premiumGrants) is written by the app itself, and someone technical could give themselves a
 * package. firestore.rules can't prevent that; a server of your own, or Cloud Functions (Blaze),
 * checking purchase tokens with the Google Play Developer API, can.
 *
 * Google Play normally requires its own billing for digital features in apps it distributes.
 * Check its current payments policy before publishing a version that sells codes.
 */
interface EntitlementRepository {

    val plan: Flow<Premium>

    /** Checks for changes. Called each time the app opens, and after logging in. */
    suspend fun refresh()

    /** [activity] hosts the payment sheet, or opens the contact page. */
    suspend fun purchase(activity: Activity, plan: Premium): PurchaseResult

    /** "Restore purchases": asks the store what this account owns, and applies it. */
    suspend fun restore(): RestoreResult = RestoreResult.UNAVAILABLE

    /** The price to show, formatted by the store, or null (then no price is shown: never a made-up one). */
    suspend fun lifetimePrice(): String? = null
}

/** Implemented by repositories that accept unlock codes. */
interface CodeRedeemer {
    suspend fun redeem(code: String): RedeemResult
}

/** The single place that chooses the implementation. */
fun createEntitlements(context: Context, repo: MizuRepository): EntitlementRepository =
    PlayEntitlementRepository(repo, GooglePlayStore(context))

/**
 * Google Play Billing's lifetime purchase. It's never consumed, so it stays owned for good:
 *
 * - On every app start, after logging in and on "Restore purchases", Google Play is asked what
 *   this Play account owns ([check]). Owned unlocks; a purchase this phone saw before that's gone
 *   (refunded) ends, unless another purchase or a code still gives the package (Purchases.kt).
 * - Only PURCHASED unlocks. PENDING waits until Google Play reports it paid.
 * - Every PURCHASED purchase is acknowledged. If that fails, the next check tries again (Google
 *   refunds a purchase left unacknowledged for three days).
 * - Signed-in users' grants sync to users/{uid}, so a new phone unlocks after login even with
 *   another Play account.
 */
class PlayEntitlementRepository(
    private val repo: MizuRepository,
    private val store: PlayStore,
    private val now: () -> Long = System::currentTimeMillis,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) : EntitlementRepository {

    override val plan: Flow<Premium> = repo.data.map { it.premium }.distinctUntilChanged()

    init {
        // A pending payment that finishes while the app is open: check everything again.
        store.onUpdates { scope.launch { runCatching { check() } } }
    }

    override suspend fun refresh() {
        check()
    }

    override suspend fun restore(): RestoreResult = check()

    override suspend fun lifetimePrice(): String? = store.lifetimePrice()

    /** Asks Google Play what's owned, acknowledges what needs it, and applies the answer. */
    suspend fun check(): RestoreResult {
        val owned = store.ownedPurchases() ?: return RestoreResult.UNAVAILABLE
        acknowledge(owned)
        val after = repo.update { it.withPlayPurchases(owned, now()) }
        return if (after.ownsPlayPurchaseHere) RestoreResult.RESTORED else RestoreResult.NOTHING
    }

    private suspend fun acknowledge(purchases: List<PlayPurchase>) {
        purchases.filter { it.isLifetime && it.state == PlayState.PURCHASED && !it.acknowledged }
            .forEach { store.acknowledge(it.token) }
    }

    override suspend fun purchase(activity: Activity, plan: Premium): PurchaseResult =
        when (val answer = store.buyLifetime(activity)) {
            is PlayAnswer.Bought -> {
                acknowledge(answer.purchases)
                // Only what was just bought is added here; [check] then reads everything owned.
                repo.update { it.withPlayPurchases(answer.purchases, now(), complete = false) }
                check()
                val lifetime = answer.purchases.filter { it.isLifetime }
                when {
                    lifetime.any { it.state == PlayState.PURCHASED } -> PurchaseResult.SUCCESS
                    lifetime.any { it.state == PlayState.PENDING } -> PurchaseResult.PENDING
                    else -> PurchaseResult.UNAVAILABLE
                }
            }
            PlayAnswer.Cancelled -> PurchaseResult.CANCELLED
            // Bought before (maybe on another phone with this Play account): restore it.
            PlayAnswer.AlreadyOwned -> if (check() == RestoreResult.RESTORED || repo.data.first().premium >= LIFETIME_PLAN) PurchaseResult.SUCCESS else PurchaseResult.UNAVAILABLE
            PlayAnswer.Unavailable -> PurchaseResult.UNAVAILABLE
        }
}

/**
 * Packages bought by contacting the developer, then unlocked with a code. Works offline. No longer
 * what the app uses (see [createEntitlements]); kept for the code rules and their tests.
 */
class CodeEntitlementRepository(
    private val repo: MizuRepository,
    private val planFor: (String) -> Premium? = UnlockCodes::planFor,
    private val now: () -> Long = System::currentTimeMillis
) : EntitlementRepository, CodeRedeemer {

    override val plan: Flow<Premium> = repo.data.map { it.premium }.distinctUntilChanged()

    override suspend fun refresh() = Unit

    override suspend fun purchase(activity: Activity, plan: Premium): PurchaseResult = try {
        // The browser opens the page, so this also works for guests, who never use the cloud.
        activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_URL)))
        PurchaseResult.CONTACT_OPENED
    } catch (e: ActivityNotFoundException) {
        PurchaseResult.UNAVAILABLE
    }

    /** Checking and counting happen inside one update, so fast attempts can't skip the limit. */
    override suspend fun redeem(code: String): RedeemResult {
        var result: RedeemResult = RedeemResult.Invalid(0)
        repo.update { data ->
            val (next, outcome) = data.redeem(code, now(), planFor)
            result = outcome
            next
        }
        return result
    }
}
