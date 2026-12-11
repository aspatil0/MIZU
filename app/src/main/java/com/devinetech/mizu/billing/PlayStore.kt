package com.devinetech.mizu.billing

import android.app.Activity
import com.devinetech.mizu.data.PlayPurchase

/**
 * What Mizu needs from Google Play. [GooglePlayStore] is the real one; tests use a fake. Every
 * call answers null or false when Google Play can't be reached, never an empty "nothing owned".
 *
 * There's deliberately no way to consume a purchase here: the lifetime product is bought once and
 * owned for good (BillingTest checks that nothing in the app consumes one).
 */
interface PlayStore {

    /** The one-time purchases this phone's Play account owns, or null if Google Play didn't answer. */
    suspend fun ownedPurchases(): List<PlayPurchase>?

    /** Acknowledges a purchase, or Google refunds it after three days. False if it didn't work. */
    suspend fun acknowledge(token: String): Boolean

    /** The lifetime product's price, formatted by Google Play for this phone, or null. */
    suspend fun lifetimePrice(): String?

    /** Opens Google Play's payment sheet for the lifetime product, and waits for the answer. */
    suspend fun buyLifetime(activity: Activity): PlayAnswer

    /** Called with purchases Google Play reports outside [buyLifetime], such as a pending one finishing. */
    fun onUpdates(handler: (List<PlayPurchase>) -> Unit)
}

/** How a payment sheet ended. */
sealed interface PlayAnswer {
    data class Bought(val purchases: List<PlayPurchase>) : PlayAnswer
    data object Cancelled : PlayAnswer
    data object AlreadyOwned : PlayAnswer
    data object Unavailable : PlayAnswer
}
