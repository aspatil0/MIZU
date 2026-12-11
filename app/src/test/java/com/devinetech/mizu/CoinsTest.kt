package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.CoinReason
import com.devinetech.mizu.data.Coins
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.GOAL_COINS
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.MoriBuy
import com.devinetech.mizu.data.paid
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.TREE_COINS
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.buyMori
import com.devinetech.mizu.data.canBuyMori
import com.devinetech.mizu.data.coinBackfillToShow
import com.devinetech.mizu.data.coinNews
import com.devinetech.mizu.data.coinState
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.joinedWith
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.mergedWith
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withCoinsSeen
import com.devinetech.mizu.data.withCoinsStart
import com.devinetech.mizu.data.withToday
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Coins: +1 a goal day, +5 a full tree, never twice, an undo takes back an unspent coin, and the backfill. */
class CoinsTest {

    private val zone = ZoneId.systemDefault()
    private val today: LocalDate = LocalDate.now()
    private val water = drinkById("water")

    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun done(date: LocalDate, id: Long = at(date, 7)) = DayLog(
        date.toString(), "mizu", 2000, 2000,
        water = listOf(WaterEntry(id, at(date, 7), "water", 2000, 2000)), goalReachedAt = at(date, 8)
    )

    /** A Pro user with [past] goal days up to yesterday, and today started but not reached. */
    private fun user(past: Int): AppData {
        val days = (1..past).map { done(today.minusDays(it.toLong())) }
        return AppData(profile = sampleProfile, style = AppStyle.FOCUS, premium = Premium.LEGEND, days = days.associateBy { it.date }).withToday()
    }

    /** Today's goal reached with drinks (so they can be undone). */
    private fun AppData.reachToday(): AppData = logWater(water, todayLog()!!.waterGoalMl, at(today, 9))

    @Test
    fun `a goal day is one coin, once, however much more is drunk`() {
        val d = user(0).reachToday()
        assertEquals(GOAL_COINS, d.coinState().balance)
        val more = d.logWater(water, 250, at(today, 11)).logWater(water, 250, at(today, 12))
        assertEquals("still one coin for today", GOAL_COINS, more.coinState().balance)
        assertEquals(1, more.coinState().history.count { it.reason == CoinReason.GOAL })
    }

    @Test
    fun `two phones reaching the same day still make one coin`() {
        val a = done(today, id = 1L)
        val b = done(today, id = 2L)
        val joined = AppData(profile = sampleProfile, days = mapOf(today.toString() to a.mergedWith(b)))
        assertEquals(GOAL_COINS, joined.coinState().goalCoins)
        // Joining the saved part changes nothing either.
        val coins = Coins(kept = listOf(today.toString()), goalsSeen = 1)
        assertEquals(coins, coins.joinedWith(coins))
        assertEquals(GOAL_COINS, joined.copy(coins = coins).coinState().balance)
    }

    @Test
    fun `undoing below the goal takes the day's coin back`() {
        val reached = user(3).reachToday()
        assertEquals(4, reached.coinState().balance)
        val undone = reached.undoWater(at(today, 10))
        assertFalse(undone.todayLog()!!.goalReachedAt != null)
        assertEquals("the coin went back", 3, undone.coinState().balance)
        assertTrue(undone.coins.kept.isEmpty())
        assertEquals("reaching it again earns it again, once", 4, undone.reachToday().coinState().balance)
    }

    @Test
    fun `an undo never takes back a coin already spent, and the balance never goes below 0`() {
        // 19 past goal days and today: 20 goal coins and 6 full trees (30): 50 coins, all spent.
        val reached = user(19).reachToday()
        assertEquals(50, reached.coinState().balance)
        // River Bank, Mountain Valley and Desert Oasis: 10 + 15 + 25.
        val spent = reached.buyMori(MoriLand.RIVER, at(today, 9) + 1).buyMori(MoriLand.VALLEY, at(today, 9) + 2)
            .buyMori(MoriLand.OASIS, at(today, 9) + 3)
        assertEquals(0, spent.coinState().balance)
        val undone = spent.undoWater(at(today, 10))
        assertTrue("today's coin is kept: it was spent", today.toString() in undone.coins.kept)
        assertEquals(0, undone.coinState().balance)
        assertTrue(undone.coinState().balance >= 0)
    }

    @Test
    fun `a tree that becomes full is five coins`() {
        val before = user(13).reachToday() // 14 goal days: no full tree yet
        assertEquals(0, before.forest().trees)
        assertEquals(14, before.coinState().balance)
        val after = user(14).reachToday() // 15 goal days: the first full tree
        assertEquals(1, after.forest().trees)
        assertEquals(15 * GOAL_COINS + TREE_COINS, after.coinState().balance)
        val history = after.coinState().history
        assertEquals(CoinReason.TREE, history.last().reason)
        assertEquals("the tree comes just after the goal that grew it", CoinReason.GOAL, history[history.size - 2].reason)
        assertEquals(after.coinState().balance, history.last().balance)
    }

    @Test
    fun `existing users get their past goal days and trees, announced once`() {
        // 30 past goal days: 30 coins, and Mori's 30 plants of which 16 are full: 80 more.
        val existing = user(30)
        val started = existing.withCoinsStart()
        assertEquals(30 + 16 * TREE_COINS, started.coinState().balance)
        assertEquals(110, started.coinBackfillToShow)
        assertTrue("nothing else to announce", started.coinNews().isEmpty)
        val seen = started.withCoinsSeen(started.coinState())
        assertEquals(0, seen.coinBackfillToShow)
        assertEquals("starting twice changes nothing", started, started.withCoinsStart())
        assertEquals("a new user has nothing to announce", 0, AppData(profile = sampleProfile).withToday().withCoinsStart().coinBackfillToShow)

        // Then today's goal: one goal coin, and it grows the oldest plant into a full tree (+5).
        val news = seen.reachToday().coinNews()
        assertEquals(1, news.goals)
        assertEquals(1, news.trees)
        assertEquals(GOAL_COINS + TREE_COINS, news.coins)
    }

    @Test
    fun `the shop costs coins, and can't be bought without enough`() {
        val d = user(1).reachToday() // 2 coins
        assertFalse(d.canBuyMori(MoriSpecies.BANYAN))
        assertEquals(d, d.buyMori(MoriLand.RIVER, at(today, 22)))
        assertEquals(listOf(10, 15, 20, 25, 29), MoriLand.entries.drop(1).map { it.price })
        assertEquals(listOf(0, 4, 6, 8, 10, 14), MoriSpecies.entries.map { it.price })
        assertTrue("land under 30", MoriLand.entries.all { it.price < 30 })
        assertTrue("trees under 15", MoriSpecies.entries.all { it.price < 15 })
    }

    @Test
    fun `a purchase keeps costing what it cost, so a price change refunds nothing and charges nothing`() {
        val d = user(19).reachToday() // 50 coins
        val bought = d.buyMori(MoriLand.RIVER, at(today, 9) + 1)
        assertEquals("the price is recorded", MoriLand.RIVER.price, bought.mori.bought.single().price)
        assertEquals(50 - MoriLand.RIVER.price, bought.coinState().balance)
        // A purchase saved before prices were recorded costs what that version charged (60), not today's 10.
        val older = d.copy(mori = d.mori.copy(bought = listOf(MoriBuy(MoriLand.RIVER.item, at(today, 9) + 1))))
        assertEquals(60, older.mori.bought.single().paid())
        assertEquals(50 - 60 + 0, older.coinState().earned - older.coinState().spent)
        assertEquals("never below 0", 0, older.coinState().balance)
        assertTrue("and it's still owned", older.forest().owns(MoriLand.RIVER))
    }

    @Test
    fun `the cloud copy keeps what's saved, and a join never adds coins`() {
        val d = user(3).reachToday().withCoinsStart().copy(coins = Coins(kept = listOf("2020-01-01"), started = true, goalsSeen = 4))
        val doc = d.toCloudState(now = 1L)
        val cloud = doc["coins"] as Map<*, *>
        assertEquals(d.coinState().balance.toLong(), cloud["balance"])
        val restored = d.copy(coins = Coins()).mergedWithCloud(doc, preferCloud = true)
        assertEquals(d.coins, restored.coins)
        assertEquals(d.coinState().balance, restored.coinState().balance)
        assertEquals(d.todayKey(), today.toString())
    }
}
