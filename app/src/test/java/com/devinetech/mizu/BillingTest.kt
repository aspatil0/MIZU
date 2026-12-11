package com.devinetech.mizu

import android.app.Activity
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.billing.PlayAnswer
import com.devinetech.mizu.billing.PlayEntitlementRepository
import com.devinetech.mizu.billing.PlayStore
import com.devinetech.mizu.billing.PurchaseResult
import com.devinetech.mizu.billing.RestoreResult
import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.GrantSource
import com.devinetech.mizu.data.LIFETIME_PLAN
import com.devinetech.mizu.data.LIFETIME_PRODUCT
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.PlayPurchase
import com.devinetech.mizu.data.PlayState
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.grants
import com.devinetech.mizu.data.purchaseKey
import com.devinetech.mizu.data.withCodeGrant
import com.devinetech.mizu.data.withPlayPurchases
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/**
 * Google Play Billing's lifetime purchase: it's never consumed, only PURCHASED unlocks, every
 * purchase is acknowledged (again on the next start if that failed), a refund ends it on every
 * phone, and a new phone unlocks from the cloud. Google Play itself is a fake here.
 */
@RunWith(RobolectricTestRunner::class)
class BillingTest {

    private val user = AppData(profile = sampleProfile)

    private fun bought(token: String = "token-1", acknowledged: Boolean = true) =
        PlayPurchase(listOf(LIFETIME_PRODUCT), token, PlayState.PURCHASED, acknowledged)

    private fun pending(token: String = "token-p") = PlayPurchase(listOf(LIFETIME_PRODUCT), token, PlayState.PENDING, false)

    /** Google Play, as far as the app can tell. */
    private class FakeStore : PlayStore {
        /** null: Google Play doesn't answer (offline, no Play Store). */
        var owned: List<PlayPurchase>? = emptyList()
        var acknowledging = true
        val acknowledged = mutableListOf<String>()
        var sheet: PlayAnswer = PlayAnswer.Cancelled

        override suspend fun ownedPurchases() = owned

        override suspend fun acknowledge(token: String): Boolean {
            if (!acknowledging) return false
            acknowledged += token
            owned = owned?.map { if (it.token == token) it.copy(acknowledged = true) else it }
            return true
        }

        override suspend fun lifetimePrice() = "₹499.00"
        override suspend fun buyLifetime(activity: Activity) = sheet
        override fun onUpdates(handler: (List<PlayPurchase>) -> Unit) = Unit
    }

    private val repo = MizuRepository(ApplicationProvider.getApplicationContext())
    private val store = FakeStore()
    private var clock = 1_000L
    private val play = PlayEntitlementRepository(repo, store, { clock })
    private fun saved() = runBlocking { repo.data.first() }

    @Before
    fun setUp() {
        runBlocking { repo.update { user } }
    }

    // ---------- Never consumed ----------

    @Test
    fun `the lifetime product is never consumed anywhere in the app`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
        val consuming = File(root, "app/src/main").walk()
            .filter { it.isFile && it.extension in setOf("kt", "java") }
            .filter { f -> listOf("consumeAsync", "ConsumeParams", "consumePurchase").any { it in f.readText() } }
            .map { it.name }.toList()
        assertEquals(emptyList<String>(), consuming)
        assertEquals("mizu_lifetime", LIFETIME_PRODUCT)
        assertEquals(Premium.LEGEND, LIFETIME_PLAN)
    }

    // ---------- Purchased, pending and acknowledged ----------

    @Test
    fun `a purchased lifetime unlocks everything, and a pending one never does`() {
        assertEquals(Premium.LEGEND, user.withPlayPurchases(listOf(bought()), 10L).premium)
        assertEquals(Premium.NONE, user.withPlayPurchases(listOf(pending()), 10L).premium)
        val other = PlayPurchase(listOf("something_else"), "t", PlayState.PURCHASED, true)
        assertEquals("only the lifetime product counts", Premium.NONE, user.withPlayPurchases(listOf(other), 10L).premium)
        assertEquals(PlayState.PENDING, pending().state)
    }

    @Test
    fun `every purchased purchase is acknowledged, again on the next start if it failed`() = runBlocking {
        store.owned = listOf(bought(acknowledged = false), pending())
        store.acknowledging = false
        assertEquals(RestoreResult.RESTORED, play.check())
        assertEquals("unlocked even before acknowledging works", Premium.LEGEND, saved().premium)
        assertTrue(store.acknowledged.isEmpty())

        store.acknowledging = true
        play.refresh() // the next app start
        assertEquals("only the purchased one, never the pending one", listOf("token-1"), store.acknowledged)
        play.refresh()
        assertEquals("acknowledged once", listOf("token-1"), store.acknowledged)
    }

    @Test
    fun `buying acknowledges and unlocks, pending waits, cancelling changes nothing`() = runBlocking {
        val activity = Robolectric.buildActivity(Activity::class.java).get()
        store.sheet = PlayAnswer.Cancelled
        assertEquals(PurchaseResult.CANCELLED, play.purchase(activity, Premium.LEGEND))
        assertEquals(Premium.NONE, saved().premium)

        store.sheet = PlayAnswer.Bought(listOf(pending()))
        store.owned = listOf(pending())
        assertEquals(PurchaseResult.PENDING, play.purchase(activity, Premium.LEGEND))
        assertEquals(Premium.NONE, saved().premium)
        assertTrue(store.acknowledged.isEmpty())

        store.sheet = PlayAnswer.Bought(listOf(bought(acknowledged = false)))
        store.owned = listOf(bought(acknowledged = false))
        assertEquals(PurchaseResult.SUCCESS, play.purchase(activity, Premium.LEGEND))
        assertEquals(Premium.LEGEND, saved().premium)
        assertEquals(listOf("token-1"), store.acknowledged)
    }

    @Test
    fun `already owned on this Play account restores instead`() = runBlocking {
        val activity = Robolectric.buildActivity(Activity::class.java).get()
        store.sheet = PlayAnswer.AlreadyOwned
        store.owned = listOf(bought())
        assertEquals(PurchaseResult.SUCCESS, play.purchase(activity, Premium.LEGEND))
        assertEquals(Premium.LEGEND, saved().premium)
    }

    // ---------- Restore, refunds and Google Play not answering ----------

    @Test
    fun `restore purchases finds what this Play account owns`() = runBlocking {
        store.owned = emptyList()
        assertEquals(RestoreResult.NOTHING, play.restore())
        assertEquals(Premium.NONE, saved().premium)
        store.owned = listOf(bought())
        assertEquals(RestoreResult.RESTORED, play.restore())
        assertEquals(Premium.LEGEND, saved().premium)
        assertEquals("₹499.00", play.lifetimePrice())
    }

    @Test
    fun `a refunded purchase removes Premium, and owning it again brings it back`() {
        val owned = user.withPlayPurchases(listOf(bought()), 10L)
        val refunded = owned.withPlayPurchases(emptyList(), 20L)
        assertEquals(Premium.NONE, refunded.premium)
        assertFalse(refunded.grants.single().active)
        assertEquals(Premium.LEGEND, refunded.withPlayPurchases(listOf(bought()), 30L).premium)
    }

    @Test
    fun `Google Play not answering never removes anything`() = runBlocking {
        store.owned = listOf(bought())
        play.check()
        store.owned = null
        assertEquals(RestoreResult.UNAVAILABLE, play.restore())
        play.refresh()
        assertEquals(Premium.LEGEND, saved().premium)
    }

    @Test
    fun `a refund keeps Premium that came from a code or another purchase`() {
        val fromCode = user.copy(premium = Premium.PRO) // unlocked with a code before Google Play
        val both = fromCode.withPlayPurchases(listOf(bought()), 10L)
        assertEquals(Premium.LEGEND, both.premium)
        assertEquals("back to the code's package", Premium.PRO, both.withPlayPurchases(emptyList(), 20L).premium)

        val legendCode = user.withCodeGrant(Premium.LEGEND, 5L).withPlayPurchases(listOf(bought()), 10L)
        assertEquals(Premium.LEGEND, legendCode.withPlayPurchases(emptyList(), 20L).premium)

        val two = user.withPlayPurchases(listOf(bought("a"), bought("b")), 10L)
        assertEquals("one of two refunded", Premium.LEGEND, two.withPlayPurchases(listOf(bought("b")), 20L).premium)
        assertEquals(Premium.NONE, two.withPlayPurchases(emptyList(), 30L).premium)
    }

    @Test
    fun `the same answer twice changes nothing, so it causes no upload`() {
        val once = user.withPlayPurchases(listOf(bought()), 10L)
        assertEquals(once, once.withPlayPurchases(listOf(bought()), 20L))
        assertEquals(user, user.withPlayPurchases(emptyList(), 20L))
        assertEquals("a pending purchase isn't taken for a refund", once, once.withPlayPurchases(listOf(bought().copy(state = PlayState.PENDING)), 30L))
    }

    // ---------- Accounts and other phones ----------

    @Test
    fun `a new phone unlocks from the cloud after login, even with another Play account`() {
        val phoneA = user.withPlayPurchases(listOf(bought()), 10L)
        val doc = phoneA.toCloudState(now = 50L)
        assertEquals("LEGEND", doc["premium"])
        assertTrue(doc["premiumGrants"] is List<*>)
        assertFalse("the token itself is never uploaded", doc.toString().contains("token-1"))
        assertTrue(doc.toString().contains(purchaseKey("token-1")))

        val phoneB = user.mergedWithCloud(doc, preferCloud = true)
        assertEquals(Premium.LEGEND, phoneB.premium)
        // Phone B's Play account owns nothing: that's not a refund, its Play account never had it.
        assertEquals(Premium.LEGEND, phoneB.withPlayPurchases(emptyList(), 60L).premium)
        assertTrue("which purchases this phone saw stays on this phone", "playSeen" !in doc)
    }

    @Test
    fun `a refund seen on one phone reaches the other phones`() {
        val phoneA = user.withPlayPurchases(listOf(bought()), 10L)
        val phoneB = user.mergedWithCloud(phoneA.toCloudState(now = 50L), preferCloud = true)
        val refunded = phoneA.withPlayPurchases(emptyList(), 100L)
        assertEquals(Premium.NONE, phoneB.mergedWithCloud(refunded.toCloudState(now = 110L), preferCloud = false).premium)
        // And joining the other way round doesn't bring it back.
        assertEquals(Premium.NONE, refunded.mergedWithCloud(phoneB.toCloudState(now = 120L), preferCloud = false).premium)
    }

    @Test
    fun `old saves and old cloud copies keep their package`() {
        val old = user.copy(premium = Premium.STARTER)
        assertEquals(GrantSource.CODE, old.grants.single().source)
        val oldDoc = user.toCloudState(now = 1L) - "premiumGrants" + ("premium" to "PRO")
        assertEquals(Premium.PRO, user.mergedWithCloud(oldDoc, preferCloud = true).premium)
        val d = user.withPlayPurchases(listOf(bought()), 10L)
        val back = MizuJson.decodeOrNull(MizuJson.encode(d))!!
        assertEquals(d.premiumGrants, back.premiumGrants)
        assertEquals(d.playSeen, back.playSeen)
    }
}
