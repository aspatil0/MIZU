package com.devinetech.mizu.billing

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.redeem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The contact page used by codes. */
const val CONTACT_URL = "https://patiladityaraj.netlify.app/#contact"

enum class PurchaseResult {
    SUCCESS, CANCELLED, UNAVAILABLE,

    /** Google Play is still waiting for the money. The package arrives when it's paid. */
    PENDING,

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
 * TODO(billing): check every purchase on a trusted server, and let only that server change the
 * package in Firestore. For now, users can edit their own data in users/{uid}, so someone
 * technical could give themselves a package or false leaderboard points. firestore.rules can't
 * prevent that. A server of your own, or Cloud Functions (which needs the Blaze plan), can.
 */
interface EntitlementRepository {

    val plan: Flow<Premium>

    /** Prices as the store words them, for the packages it sells. Empty until it answers. */
    val prices: Flow<Map<Premium, String>> get() = flowOf(emptyMap())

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
fun createEntitlements(context: Context, repo: MizuRepository): EntitlementRepository =
    PlayEntitlementRepository(context, repo)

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
