package com.devinetech.mizu.billing

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.redeem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Where people buy a package for now. */
const val CONTACT_URL = "https://patiladityaraj.netlify.app/#contact"

enum class PurchaseResult {
    SUCCESS, CANCELLED, UNAVAILABLE,

    /** The contact page opened. Nothing is unlocked until a code is entered. */
    CONTACT_OPENED
}

/**
 * The only way the app learns which package the user has.
 *
 * Implementations must save it with [com.devinetech.mizu.data.withPremium] through
 * [MizuRepository.update]. All the rules read that saved value (see data/PremiumRules.kt), so
 * they also work offline and in the background.
 *
 * TODO(billing): to use Google Play Billing instead of codes:
 *  1. Add `com.android.billingclient:billing-ktx`, and create the products in Play Console.
 *  2. Write `PlayEntitlementRepository`, and return it from [createEntitlements]. It isn't a
 *     [CodeRedeemer], so the app hides everything about codes by itself.
 *  3. [purchase]: call `launchBillingFlow(activity, …)`, wait for the purchases listener, check
 *     that the state is PURCHASED (not PENDING), then acknowledge the purchase within three
 *     days or Google refunds it. Show Google Play's own formatted prices.
 *  4. [refresh]: use `queryPurchasesAsync`. Remove a package only after Google Play answers
 *     successfully without a valid purchase, never because the phone is offline.
 *  5. Decide what happens to people who used a code, so they don't lose their package.
 *  6. Check every purchase on a trusted server, and let only that server change the package in
 *     Firestore. For now, users can edit their own data in users/{uid}, so someone technical
 *     could give themselves a package or false leaderboard points. firestore.rules can't
 *     prevent that. A server of your own, or Cloud Functions (which needs the Blaze plan), can.
 *
 * Google Play normally requires its own billing for digital features in apps it distributes.
 * Check its current payments policy before publishing a version that sells codes.
 */
interface EntitlementRepository {

    val plan: Flow<Premium>

    /** Checks for changes. Called each time the app opens. */
    suspend fun refresh()

    /** [activity] hosts the payment sheet, or opens the contact page. */
    suspend fun purchase(activity: Activity, plan: Premium): PurchaseResult
}

/** Implemented by repositories that accept unlock codes. */
interface CodeRedeemer {
    suspend fun redeem(code: String): RedeemResult
}

/** The single place that chooses the implementation. */
fun createEntitlements(repo: MizuRepository): EntitlementRepository = CodeEntitlementRepository(repo)

/** Packages bought by contacting the developer, then unlocked with a code. Works offline. */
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
