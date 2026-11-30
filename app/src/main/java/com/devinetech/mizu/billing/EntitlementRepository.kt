package com.devinetech.mizu.billing

import android.app.Activity
import com.devinetech.mizu.BuildConfig
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.withPro
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

enum class ProPlan(val label: String, val sub: String) {
    YEARLY("Yearly", "Billed once a year"),
    MONTHLY("Monthly", "Billed every month"),
    LIFETIME("Lifetime", "Pay once, keep it")
}

/** @property price already formatted for the user's country, or null if it isn't available. */
data class ProOffer(val plan: ProPlan, val price: String?)

enum class PurchaseResult { SUCCESS, CANCELLED, NOTHING_TO_RESTORE, UNAVAILABLE }

/**
 * The only way the app learns about Mizu Pro.
 *
 * Implementations must save the result with [withPro] through [MizuRepository.update]. All the
 * rules read that saved value (see data/Pro.kt), so they also work offline and in the background.
 *
 * TODO(billing): add Google Play Billing as a second implementation:
 *  1. Add `com.android.billingclient:billing-ktx`, and create the subscriptions and the one-time
 *     product in Play Console.
 *  2. Write `PlayEntitlementRepository`, and return it from [createEntitlements].
 *  3. [offers]: use `queryProductDetails`, with Google Play's own formatted prices.
 *  4. [purchase]: call `launchBillingFlow(activity, …)`, wait for the purchases listener, check
 *     that the state is PURCHASED (not PENDING), then acknowledge the purchase within three
 *     days or Google refunds it.
 *  5. [refresh] and [restore]: use `queryPurchasesAsync` for both subscriptions and one-time
 *     products. Remove Pro only after Google Play answers successfully without a valid
 *     purchase, never because the phone is offline or the request failed.
 *  6. Consider verifying purchases on a server. A check on the phone alone can be bypassed.
 */
interface EntitlementRepository {

    val isPro: Flow<Boolean>

    /** The plans to show, in order. */
    val offers: Flow<List<ProOffer>>

    /** Checks for changes, such as a renewal or refund. Called each time the app opens. */
    suspend fun refresh()

    /** [activity] hosts Google Play's payment sheet. */
    suspend fun purchase(activity: Activity, plan: ProPlan): PurchaseResult

    suspend fun restore(): PurchaseResult
}

/** The single place that chooses the implementation. */
fun createEntitlements(repo: MizuRepository): EntitlementRepository = LocalEntitlementRepository(repo)

/**
 * A stand-in with no payments. Debug builds can unlock Pro for testing. Release builds can't,
 * so it can never be given away by accident.
 */
class LocalEntitlementRepository(
    private val repo: MizuRepository,
    private val testingAllowed: Boolean = BuildConfig.DEBUG
) : EntitlementRepository {

    override val isPro: Flow<Boolean> = repo.data.map { it.proUnlocked }.distinctUntilChanged()

    /** No prices: made-up ones could be mistaken for real ones. */
    override val offers: Flow<List<ProOffer>> = flowOf(ProPlan.entries.map { ProOffer(it, price = null) })

    override suspend fun refresh() = Unit

    override suspend fun purchase(activity: Activity, plan: ProPlan): PurchaseResult =
        if (setForTesting(true)) PurchaseResult.SUCCESS else PurchaseResult.UNAVAILABLE

    override suspend fun restore(): PurchaseResult = PurchaseResult.NOTHING_TO_RESTORE

    /** The switch in Settings > Testing. Returns false, and changes nothing, in release builds. */
    suspend fun setForTesting(unlocked: Boolean): Boolean {
        if (!testingAllowed) return false
        repo.update { it.withPro(unlocked) }
        return true
    }
}
