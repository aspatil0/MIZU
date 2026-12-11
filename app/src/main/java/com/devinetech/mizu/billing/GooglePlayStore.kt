package com.devinetech.mizu.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.devinetech.mizu.data.LIFETIME_PRODUCT
import com.devinetech.mizu.data.PlayPurchase
import com.devinetech.mizu.data.PlayState
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Google Play Billing, for the one lifetime product. Connects when first needed and reconnects by
 * itself. Every failure (no Play Store, offline, a timeout) answers null, false or Unavailable, so
 * the app never decides a purchase is gone because Google Play couldn't be asked.
 */
class GooglePlayStore(context: Context) : PlayStore {

    private val app = context.applicationContext
    private val connecting = Mutex()
    private var details: ProductDetails? = null
    @Volatile private var waiting: CompletableDeferred<PlayAnswer>? = null
    @Volatile private var handler: ((List<PlayPurchase>) -> Unit)? = null

    private val listener = PurchasesUpdatedListener { result, purchases ->
        val answer = when (result.responseCode) {
            BillingResponseCode.OK -> PlayAnswer.Bought(purchases.orEmpty().map(::toPlay))
            BillingResponseCode.USER_CANCELED -> PlayAnswer.Cancelled
            BillingResponseCode.ITEM_ALREADY_OWNED -> PlayAnswer.AlreadyOwned
            else -> PlayAnswer.Unavailable
        }
        val sheet = waiting
        if (sheet != null && !sheet.isCompleted) sheet.complete(answer)
        else if (answer is PlayAnswer.Bought) handler?.invoke(answer.purchases)
    }

    private val client: BillingClient? by lazy {
        runCatching {
            BillingClient.newBuilder(app)
                .setListener(listener)
                .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
                .enableAutoServiceReconnection()
                .build()
        }.getOrNull()
    }

    override fun onUpdates(handler: (List<PlayPurchase>) -> Unit) {
        this.handler = handler
    }

    /** The connected client, or null if Google Play isn't there or didn't answer in time. */
    private suspend fun ready(): BillingClient? = connecting.withLock {
        val c = client ?: return null
        if (c.isReady) return c
        val ok = withTimeoutOrNull(CONNECT_MS) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    c.startConnection(object : BillingClientStateListener {
                        override fun onBillingSetupFinished(result: BillingResult) {
                            if (cont.isActive) cont.resume(result.responseCode == BillingResponseCode.OK)
                        }

                        override fun onBillingServiceDisconnected() {
                            if (cont.isActive) cont.resume(false)
                        }
                    })
                }.onFailure { if (cont.isActive) cont.resume(false) }
            }
        }
        if (ok == true) c else null
    }

    /** Runs [block] safely: any failure but cancelling answers [fallback]. */
    private suspend fun <T> safely(fallback: T, block: suspend () -> T): T = try {
        withContext(Dispatchers.IO) { withTimeoutOrNull(CALL_MS) { block() } ?: fallback }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        fallback
    }

    override suspend fun ownedPurchases(): List<PlayPurchase>? = safely(null) {
        val c = ready() ?: return@safely null
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        suspendCancellableCoroutine { cont ->
            c.queryPurchasesAsync(params) { result, purchases ->
                if (cont.isActive) cont.resume(if (result.responseCode == BillingResponseCode.OK) purchases.map(::toPlay) else null)
            }
        }
    }

    override suspend fun acknowledge(token: String): Boolean = safely(false) {
        val c = ready() ?: return@safely false
        val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()
        suspendCancellableCoroutine { cont ->
            c.acknowledgePurchase(params) { result -> if (cont.isActive) cont.resume(result.responseCode == BillingResponseCode.OK) }
        }
    }

    private suspend fun lifetimeDetails(): ProductDetails? {
        details?.let { return it }
        val c = ready() ?: return null
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(LIFETIME_PRODUCT)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        val found = suspendCancellableCoroutine { cont ->
            c.queryProductDetailsAsync(params) { result, answer ->
                if (cont.isActive) {
                    cont.resume(
                        if (result.responseCode == BillingResponseCode.OK) answer.productDetailsList.firstOrNull { it.productId == LIFETIME_PRODUCT }
                        else null
                    )
                }
            }
        }
        details = found
        return found
    }

    override suspend fun lifetimePrice(): String? = safely(null) { lifetimeDetails()?.oneTimePurchaseOfferDetails?.formattedPrice }

    override suspend fun buyLifetime(activity: Activity): PlayAnswer {
        val product = safely(null) { lifetimeDetails() } ?: return PlayAnswer.Unavailable
        val c = client ?: return PlayAnswer.Unavailable
        val sheet = CompletableDeferred<PlayAnswer>()
        waiting = sheet
        try {
            val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(product)
                .apply { product.oneTimePurchaseOfferDetails?.offerToken?.let { setOfferToken(it) } }
                .build()
            val flow = BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(productParams)).build()
            // The payment sheet has to be opened from the main thread.
            val launched = withContext(Dispatchers.Main) { runCatching { c.launchBillingFlow(activity, flow).responseCode }.getOrNull() }
            when (launched) {
                BillingResponseCode.OK -> Unit
                BillingResponseCode.ITEM_ALREADY_OWNED -> return PlayAnswer.AlreadyOwned
                else -> return PlayAnswer.Unavailable
            }
            // People can take their time on the payment sheet.
            return withTimeoutOrNull(SHEET_MS) { sheet.await() } ?: PlayAnswer.Unavailable
        } finally {
            waiting = null
        }
    }

    private fun toPlay(p: Purchase) = PlayPurchase(
        products = p.products,
        token = p.purchaseToken,
        state = when (p.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> PlayState.PURCHASED
            Purchase.PurchaseState.PENDING -> PlayState.PENDING
            else -> PlayState.OTHER
        },
        acknowledged = p.isAcknowledged
    )

    private companion object {
        const val CONNECT_MS = 10_000L
        const val CALL_MS = 20_000L
        const val SHEET_MS = 15 * 60_000L
    }
}
