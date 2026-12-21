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
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.PLAY_PRODUCTS
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.planForProducts
import com.devinetech.mizu.data.withPurchase
import kotlin.coroutines.resume
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Packages bought as one-time products on Google Play.
 *
 * A purchase only ever raises the package. People who unlocked one with a code keep it, and an
 * offline or signed-out Play Store can't take anything away. So a refund doesn't remove a package.
 */
class PlayEntitlementRepository(
    context: Context,
    private val repo: MizuRepository
) : EntitlementRepository {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val plan: Flow<Premium> = repo.data.map { it.premium }.distinctUntilChanged()
    override val prices = MutableStateFlow<Map<Premium, String>>(emptyMap())

    private var products: Map<Premium, ProductDetails> = emptyMap()
    private var waiting: CompletableDeferred<PurchaseResult>? = null

    private val client: BillingClient by lazy {
        BillingClient.newBuilder(appContext)
            .setListener { result, purchases -> scope.launch { onPurchases(result, purchases.orEmpty()) } }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
    }

    override suspend fun refresh() {
        if (!connect()) return
        loadProducts()
        restore()
    }

    override suspend fun purchase(activity: Activity, plan: Premium): PurchaseResult {
        if (!connect()) return PurchaseResult.UNAVAILABLE
        if (plan !in products) loadProducts()
        val details = products[plan] ?: return PurchaseResult.UNAVAILABLE
        val outcome = CompletableDeferred<PurchaseResult>()
        waiting = outcome
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build())
            )
            .build()
        val launched = client.launchBillingFlow(activity, params)
        return when (launched.responseCode) {
            BillingResponseCode.OK -> outcome.await()
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restore()
                PurchaseResult.SUCCESS
            }
            else -> PurchaseResult.UNAVAILABLE
        }
    }

    private suspend fun onPurchases(result: BillingResult, purchases: List<Purchase>) {
        val outcome = when (result.responseCode) {
            BillingResponseCode.OK -> {
                purchases.forEach { grant(it) }
                if (purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING }) PurchaseResult.PENDING
                else PurchaseResult.SUCCESS
            }
            BillingResponseCode.USER_CANCELED -> PurchaseResult.CANCELLED
            BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restore()
                PurchaseResult.SUCCESS
            }
            else -> PurchaseResult.UNAVAILABLE
        }
        waiting?.complete(outcome)
        waiting = null
    }

    /** Picks up purchases made on another phone, or finished while the app was closed. */
    private suspend fun restore() {
        val owned = client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        )
        if (owned.billingResult.responseCode == BillingResponseCode.OK) owned.purchasesList.forEach { grant(it) }
    }

    /** Saves the package, then acknowledges it. Google refunds purchases left unacknowledged for three days. */
    private suspend fun grant(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val bought = planForProducts(purchase.products)
        if (bought == Premium.NONE) return
        repo.update { it.withPurchase(bought) }
        if (!purchase.isAcknowledged) {
            // If this fails, the next refresh tries again.
            client.acknowledgePurchase(
                AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
            )
        }
    }

    private suspend fun loadProducts() {
        val wanted = PLAY_PRODUCTS.keys.map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val answer = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder().setProductList(wanted).build()
        )
        if (answer.billingResult.responseCode != BillingResponseCode.OK) return
        products = answer.productDetailsList.orEmpty()
            .mapNotNull { details -> PLAY_PRODUCTS[details.productId]?.let { it to details } }
            .toMap()
        prices.value = products.mapNotNull { (plan, details) ->
            details.oneTimePurchaseOfferDetails?.formattedPrice?.let { plan to it }
        }.toMap()
    }

    private suspend fun connect(): Boolean = client.isReady || withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
        suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    // Called again after a reconnection, so only answer once.
                    if (continuation.isActive) continuation.resume(result.responseCode == BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() = Unit
            })
        }
    } == true

    private companion object {
        const val CONNECT_TIMEOUT_MS = 10_000L
    }
}
