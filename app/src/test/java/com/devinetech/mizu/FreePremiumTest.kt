package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.LIFETIME_PRODUCT
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.PLAY_REDEEM_URL
import com.devinetech.mizu.data.PlayPurchase
import com.devinetech.mizu.data.PlayState
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.allMori
import com.devinetech.mizu.data.allWidgets
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.buyMori
import com.devinetech.mizu.data.canBuyMori
import com.devinetech.mizu.data.canCollect
import com.devinetech.mizu.data.cleanPromoCode
import com.devinetech.mizu.data.dropState
import com.devinetech.mizu.data.dropToCelebrate
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.frozenDays
import com.devinetech.mizu.data.iconPacks
import com.devinetech.mizu.data.isPremium
import com.devinetech.mizu.data.legends
import com.devinetech.mizu.data.legendsCardToShow
import com.devinetech.mizu.data.longStats
import com.devinetech.mizu.data.promoRedeemUrl
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.streakFreezes
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.withCodeGrant
import com.devinetech.mizu.data.withFreezeStart
import com.devinetech.mizu.data.withLegendsCardShown
import com.devinetech.mizu.data.withLegendsKept
import com.devinetech.mizu.data.withPlayPurchases
import com.devinetech.mizu.data.withPremiumWelcomeSeen
import com.devinetech.mizu.data.widgetState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Free and Premium (PremiumRules.kt): what each includes, legends 1 to 20 for free (and nothing
 * already unlocked taken away), the "Hayate is waiting" card, Mori's lands, streak freezes, promo
 * code links and "Welcome, Legend.".
 */
class FreePremiumTest {

    private val zone = ZoneId.systemDefault()
    private val today: LocalDate = LocalDate.now()
    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    private fun done(date: LocalDate) = DayLog(
        date.toString(), "mizu", 2000, 2000,
        water = listOf(WaterEntry(at(date, 7), at(date, 7), "water", 2000, 2000)), goalReachedAt = at(date, 8)
    )

    // ---------- What's free ----------

    @Test
    fun `free has the basics, and every code package counts as Premium`() {
        assertFalse(Premium.NONE.isPremium)
        Premium.entries.drop(1).forEach { assertTrue("$it", it.isPremium) }
        listOf<(Premium) -> Boolean>({ it.longStats }, { it.allMori }, { it.allWidgets }, { it.iconPacks }, { it.streakFreezes }).forEach { rule ->
            assertFalse(rule(Premium.NONE))
            assertTrue(rule(Premium.LEGEND))
            assertTrue("a code package keeps it", rule(Premium.STARTER))
        }
        assertEquals("legends 1 to 20 free", 20, Premium.NONE.legends)
        assertEquals("every code package had all 60", 60, Premium.STARTER.legends)
        assertEquals("buddies 1 to 20 free", 20, Buddies.all.count { AppData(premium = Premium.NONE).canCollect(it) })
        assertEquals("Starter keeps its 40", 40, Buddies.all.count { AppData(premium = Premium.STARTER).canCollect(it) })
    }

    @Test
    fun `the wide widget is Premium, the small one free`() {
        val now = ZonedDateTime.now()
        assertFalse(widgetState(AppData(profile = sampleProfile), now).allWidgets)
        assertTrue(widgetState(AppData(profile = sampleProfile, premium = Premium.LEGEND), now).allWidgets)
    }

    // ---------- Drop Legends: 20 free ----------

    @Test
    fun `without Premium only the first 20 legends unlock, and Premium brings in the rest earned`() {
        val free = dropSample(30, 0.4f, premium = Premium.NONE).let { it.copy(drops = it.drops.copy(celebrated = 20)) }
        val s = free.dropState()
        assertEquals(20, s.unlocked)
        assertTrue(s.waitingForPremium)
        assertEquals(DropLegends.all[19], s.today)
        assertEquals("Hayate is next", "hayate", s.next?.id)
        assertNull("nothing past 20 is celebrated", free.dropToCelebrate(s))

        val bought = free.withCodeGrant(Premium.LEGEND, 1L)
        assertEquals("every legend already earned", 30, bought.dropState().unlocked)
        assertEquals("only the newest is celebrated", DropLegends.all[29], bought.dropToCelebrate())
    }

    @Test
    fun `legends unlocked before the limit arrived stay unlocked`() {
        val before = dropSample(30, 0.4f, premium = Premium.NONE)
        val kept = before.withLegendsKept()
        assertEquals(30, kept.drops.kept)
        assertEquals(30, kept.dropState().unlocked)
        assertEquals("only once", kept, kept.withLegendsKept())
        val newUser = AppData(profile = sampleProfile)
        assertEquals("nothing to keep before Drop Legends starts", newUser, newUser.withLegendsKept())
    }

    @Test
    fun `Hayate is waiting shows on the goal day the 20th unlocks, at most once a day, never with Premium`() {
        val twentieth = dropSample(19, 1f, premium = Premium.NONE)
        assertEquals(20, twentieth.dropState().unlocked)
        assertEquals("hayate", twentieth.legendsCardToShow()?.id)
        assertNull("once a day", twentieth.withLegendsCardShown().legendsCardToShow())
        assertNull("not before the 20th", dropSample(18, 1f, premium = Premium.NONE).legendsCardToShow())
        assertNull("not on a day without the goal", dropSample(25, 0.4f, premium = Premium.NONE).legendsCardToShow())
        assertEquals("later goal days too", "hayate", dropSample(25, 1f, premium = Premium.NONE).legendsCardToShow()?.id)
        assertNull(dropSample(19, 1f, premium = Premium.LEGEND).legendsCardToShow())
    }

    // ---------- Mori: one land free ----------

    @Test
    fun `without Premium Mori has Home Meadow and neem, and keeps whatever was bought`() {
        val rich = moriSample(44)
        assertTrue(rich.canBuyMori(MoriLand.RIVER))
        val free = rich.copy(premium = Premium.NONE)
        assertFalse("coins aren't enough without Premium", free.canBuyMori(MoriLand.RIVER))
        assertFalse(free.canBuyMori(MoriSpecies.SAKURA))
        assertEquals(free, free.buyMori(MoriLand.RIVER, 1L))
        val owned = withLands(moriSample(11), MoriLand.RIVER).copy(premium = Premium.NONE)
        assertTrue("bought before stays", owned.forest().owns(MoriLand.RIVER))
    }

    // ---------- Streak freezes ----------

    /** Goal days on [doneDays] (days after a Monday three weeks ago), Premium from [since]. */
    private fun freezer(doneDays: List<Int>, premium: Premium = Premium.LEGEND, sinceOffset: Int = -1): Pair<AppData, LocalDate> {
        val monday = today.with(DayOfWeek.MONDAY).minusWeeks(3)
        val d = AppData(
            profile = sampleProfile, premium = premium, freezeSince = monday.plusDays(sinceOffset.toLong()).toString(),
            days = doneDays.map { done(monday.plusDays(it.toLong())) }.associateBy { it.date }
        )
        return d to monday
    }

    @Test
    fun `a streak freeze keeps the streak over one missed day a week`() {
        val (one, monday) = freezer(listOf(0, 1, 2, 4, 5, 6))
        assertEquals(setOf(monday.plusDays(3)), one.frozenDays())
        assertEquals("six goal days, the frozen one not counted", 6, one.bestStreak())
        assertEquals("without Premium it breaks", 3, one.copy(premium = Premium.NONE).bestStreak())

        val (two, _) = freezer(listOf(0, 1, 2, 4, 6))
        assertEquals("one freeze a week", 4, two.bestStreak())

        val (row, _) = freezer(listOf(0, 1, 2, 5, 6))
        assertTrue("two missed days in a row aren't kept", row.frozenDays().isEmpty())
        assertEquals(3, row.bestStreak())

        val (late, _) = freezer(listOf(0, 1, 2, 4, 5, 6), sinceOffset = 5)
        assertEquals("never before Premium started here", 3, late.bestStreak())
    }

    @Test
    fun `a freeze on yesterday keeps today's streak alive, and says so`() {
        val d = AppData(
            profile = sampleProfile, premium = Premium.LEGEND, freezeSince = today.minusDays(10).toString(),
            days = listOf(today.minusDays(3), today.minusDays(2)).map(::done).associateBy { it.date }
        )
        val s = d.streak()
        assertEquals(2, s.days)
        assertTrue(s.frozeYesterday)
        assertEquals(0, d.copy(premium = Premium.NONE).streak().days)
    }

    @Test
    fun `freezes start the first day Premium is seen, and the earliest wins between phones`() {
        val free = AppData(profile = sampleProfile)
        assertNull(free.withFreezeStart().freezeSince)
        val premium = free.copy(premium = Premium.LEGEND).withFreezeStart()
        assertEquals(premium.todayKey(), premium.freezeSince)
        assertEquals("never moves later", premium, premium.withFreezeStart())
        val older = premium.copy(freezeSince = "2026-01-05")
        assertEquals("2026-01-05", premium.mergedWithCloud(older.toCloudState(now = 1L), preferCloud = false).freezeSince)
    }

    // ---------- Promo codes and the welcome ----------

    @Test
    fun `promo codes go to Google Play's redeem page, tidied but never checked`() {
        assertEquals("MIZULEGEND26", cleanPromoCode("  mizu legend 26 "))
        assertEquals("$PLAY_REDEEM_URL?code=MIZULEGEND26", promoRedeemUrl(" mizu legend 26"))
        assertEquals("https://play.google.com/redeem", promoRedeemUrl("   "))
        assertEquals("$PLAY_REDEEM_URL?code=AB%2BC%26D", promoRedeemUrl("ab+c&d"))
    }

    @Test
    fun `a redeemed promo code unlocks like a purchase and says Welcome, Legend once`() {
        val redeemed = PlayPurchase(listOf(LIFETIME_PRODUCT), "promo-token", PlayState.PURCHASED, false)
        val d = AppData(profile = sampleProfile).withPlayPurchases(listOf(redeemed), 10L)
        assertEquals(Premium.LEGEND, d.premium)
        assertTrue(d.premiumWelcome)
        val seen = d.withPremiumWelcomeSeen()
        assertFalse(seen.premiumWelcome)
        assertFalse("the next check doesn't welcome again", seen.withPlayPurchases(listOf(redeemed), 20L).premiumWelcome)
        val otherPhone = AppData(profile = sampleProfile).mergedWithCloud(d.toCloudState(now = 30L), preferCloud = true)
        assertEquals(Premium.LEGEND, otherPhone.premium)
        assertFalse("a package from the cloud isn't a new purchase here", otherPhone.premiumWelcome)
        assertTrue("redeeming starts streak freezes", d.freezeSince != null)
    }
}
