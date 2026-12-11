package com.devinetech.mizu.data

import java.security.MessageDigest
import kotlinx.serialization.Serializable

/*
 * Where the package comes from. Mizu sells one Google Play product, [LIFETIME_PRODUCT]: a one-time
 * purchase that's never consumed, so it stays owned for good and unlocks [LIFETIME_PLAN].
 *
 * AppData.premium stays the one field every rule reads. It's worked out here from
 * AppData.premiumGrants: each Play purchase (by a hash of its token) and each package from a code
 * (including every package from before purchases were recorded). A grant is active while Google
 * Play's latest answer about it was "owned". So a refund removes only that purchase, and a package
 * from another purchase or a code stays.
 *
 * Only a phone whose own Play account has shown a purchase can decide it's gone (AppData.playSeen,
 * which never leaves the phone). Another phone, perhaps with a different Play account, keeps a
 * purchase it learnt about from the cloud.
 *
 * Nothing here can stop someone technical from editing their own users/{uid}: there's no server on
 * the Spark plan to check purchases (see EntitlementRepository).
 */

/** The Google Play product id. Never change it: it's in Play Console and in people's purchases. */
const val LIFETIME_PRODUCT = "mizu_lifetime"

/** What the lifetime purchase unlocks: everything. */
val LIFETIME_PLAN: Premium = Premium.LEGEND

object GrantSource {
    const val PLAY = "play"
    const val CODE = "code"
}

/**
 * One reason for having a package. Saved and synced as users/{uid}.premiumGrants. Only add fields.
 *
 * @property purchase a Play purchase's token, hashed ([purchaseKey]); empty for codes.
 * @property confirmedAt when Google Play (or a code) last said it's owned, after any refund.
 * @property revokedAt when Google Play last said it's gone (refunded or cancelled); 0 if never.
 */
@Serializable
data class PremiumGrant(
    val source: String,
    val plan: Premium,
    val purchase: String = "",
    val confirmedAt: Long = 0,
    val revokedAt: Long = 0
) {
    val active: Boolean get() = confirmedAt > revokedAt
    internal val key: String get() = if (source == GrantSource.PLAY) "$source/$purchase" else "$source/${plan.name}"
}

/** What Google Play says about one purchase, as the app needs it. The raw token never gets saved. */
data class PlayPurchase(
    val products: List<String>,
    val token: String,
    val state: PlayState,
    val acknowledged: Boolean
) {
    val isLifetime: Boolean get() = LIFETIME_PRODUCT in products
    val key: String get() = purchaseKey(token)
}

enum class PlayState { PURCHASED, PENDING, OTHER }

/** A purchase token, hashed: the same purchase is recognised on every phone, and the token isn't stored. */
fun purchaseKey(token: String): String =
    MessageDigest.getInstance("SHA-256").digest(token.toByteArray()).joinToString("") { "%02x".format(it) }

/** The package the active grants give. */
fun List<PremiumGrant>.plan(): Premium = filter { it.active }.maxOfOrNull { it.plan } ?: Premium.NONE

/**
 * The grants, counting a package the grants don't explain (one saved before grants existed, or by
 * an older version of the app) as from a code, the only way to get one before Google Play, so
 * nobody loses it.
 */
val AppData.grants: List<PremiumGrant> get() = withUnexplained(premiumGrants, premium)

/** [grants], plus a code grant for [premium] if it's more than they give. */
fun withUnexplained(grants: List<PremiumGrant>, premium: Premium): List<PremiumGrant> =
    if (premium > grants.plan()) joinGrants(grants, listOf(PremiumGrant(GrantSource.CODE, premium, confirmedAt = 1))) else grants

/** Saves [grants], and the package they give. Legendary buddies already earned join, as with any upgrade. */
fun AppData.withGrants(grants: List<PremiumGrant>, now: Long = System.currentTimeMillis()): AppData {
    val plan = grants.plan()
    if (grants == premiumGrants && plan == premium) return this
    // Legends held back without Premium come in together: only the newest gets the full celebration.
    val before = if (plan > premium && drops.startAt != null) dropState() else null
    return copy(premiumGrants = grants).let { if (plan != premium) it.withPremium(plan, now).withFreezeStart() else it }
        .let { next -> before?.let { next.withLegendsReleased(it) } ?: next }
}

/** A package from a code. It never expires, and a Play refund never touches it. */
fun AppData.withCodeGrant(plan: Premium, now: Long): AppData {
    val others = grants.filterNot { it.source == GrantSource.CODE && it.plan == plan }
    return withGrants(others + PremiumGrant(GrantSource.CODE, plan, confirmedAt = now), now)
}

/**
 * What Google Play answered when asked which one-time purchases this phone's Play account owns
 * ([owned]). Call it only with a successful answer: never because the phone is offline.
 *
 * - A PURCHASED lifetime purchase unlocks, and is remembered as seen on this phone. PENDING never unlocks.
 * - A purchase this phone has seen before, but that Google Play no longer lists, was refunded or
 *   cancelled: its grant ends. Grants this phone never saw (another phone, maybe another Play
 *   account) are left alone.
 * - Nothing changes when the answer is the same as last time, so it doesn't cause an upload.
 *
 * [complete] is false for a payment sheet's answer, which lists only what was just bought: then
 * nothing is ended.
 */
fun AppData.withPlayPurchases(owned: List<PlayPurchase>, now: Long, complete: Boolean = true): AppData {
    val bought = owned.filter { it.isLifetime && it.state == PlayState.PURCHASED }.map { it.key }.toSet()
    // Pending purchases are being paid for: they're not gone, but they don't unlock either.
    val pending = owned.filter { it.isLifetime && it.state == PlayState.PENDING }.map { it.key }.toSet()
    val seen = (playSeen + bought).distinct()
    val byKey = grants.associateBy { it.key }.toMutableMap()
    // A purchase never seen before (bought, or a promo code redeemed in the Play Store): "Welcome, Legend."
    var fresh = false
    bought.forEach { key ->
        val g = byKey["${GrantSource.PLAY}/$key"]
        if (g == null) {
            byKey["${GrantSource.PLAY}/$key"] = PremiumGrant(GrantSource.PLAY, LIFETIME_PLAN, key, confirmedAt = now)
            fresh = true
        }
        else if (!g.active) byKey[g.key] = g.copy(confirmedAt = maxOf(now, g.revokedAt + 1))
    }
    byKey.values.toList().forEach { g ->
        if (complete && g.source == GrantSource.PLAY && g.active && g.purchase in playSeen && g.purchase !in bought && g.purchase !in pending) {
            byKey[g.key] = g.copy(revokedAt = maxOf(now, g.confirmedAt))
        }
    }
    val next = byKey.values.sortedBy { it.key }
    val withSeen = if (seen == playSeen) this else copy(playSeen = seen)
    val welcomed = if (fresh) withSeen.copy(premiumWelcome = true) else withSeen
    return welcomed.withGrants(if (next == grants.sortedBy { it.key }) grants else next, now)
}

/** Joins two copies' grants: each purchase once, with the latest "owned" and the latest "gone". */
fun joinGrants(a: List<PremiumGrant>, b: List<PremiumGrant>): List<PremiumGrant> =
    (a + b).groupBy { it.key }.map { (_, same) ->
        same.reduce { x, y ->
            x.copy(plan = maxOf(x.plan, y.plan), confirmedAt = maxOf(x.confirmedAt, y.confirmedAt), revokedAt = maxOf(x.revokedAt, y.revokedAt))
        }
    }.sortedBy { it.key }

/** True if the package comes from a Google Play purchase this phone's Play account owns. */
val AppData.ownsPlayPurchaseHere: Boolean
    get() = premiumGrants.any { it.source == GrantSource.PLAY && it.active && it.purchase in playSeen }

/** "Welcome, Legend." has been shown. */
fun AppData.withPremiumWelcomeSeen(): AppData = if (!premiumWelcome) this else copy(premiumWelcome = false)

// ---------- Promo codes ----------

/*
 * Google Play's promo codes for mizu_lifetime. Mizu never checks a code itself: it only tidies what
 * was typed and opens Google Play's own redeem page, which checks it. Once redeemed, the purchase
 * shows up like any other (withPlayPurchases), on the next check or straight away.
 */

/** Google Play's redeem page. */
const val PLAY_REDEEM_URL = "https://play.google.com/redeem"

/** Promo codes are short; this only stops a paste of something else. */
const val PROMO_MAX = 32

/** What was typed, without spaces and in capitals. */
fun cleanPromoCode(input: String): String = input.filterNot { it.isWhitespace() }.uppercase().take(PROMO_MAX)

/** Google Play's redeem page with [code] filled in, or the empty page if there's no code. */
fun promoRedeemUrl(code: String): String {
    val clean = cleanPromoCode(code)
    return if (clean.isEmpty()) PLAY_REDEEM_URL else "$PLAY_REDEEM_URL?code=" + java.net.URLEncoder.encode(clean, "UTF-8")
}
