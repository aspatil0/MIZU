package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.BACKFILL_MAX
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.FULL_GOAL_DAYS
import com.devinetech.mizu.data.MORI_NAME_MAX
import com.devinetech.mizu.data.Mori
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.MoriStage
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.PLOT_COLUMNS
import com.devinetech.mizu.data.PLOT_SPOTS
import com.devinetech.mizu.data.SPOT_ORDER
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.buyMori
import com.devinetech.mizu.data.coinState
import com.devinetech.mizu.data.GOAL_COINS
import com.devinetech.mizu.data.TREE_COINS
import com.devinetech.mizu.data.cleanMoriName
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.joinedWith
import com.devinetech.mizu.data.moriMoment
import com.devinetech.mizu.data.moriStage
import com.devinetech.mizu.data.newMoriTrees
import com.devinetech.mizu.data.qualifyingBadges
import com.devinetech.mizu.data.treesMoment
import com.devinetech.mizu.data.withMoriMomentsSeen
import com.devinetech.mizu.data.withMoriSpecies
import com.devinetech.mizu.data.withMoriStart
import com.devinetech.mizu.data.withMoriTreesSeen
import com.devinetech.mizu.data.withPlotName
import com.devinetech.mizu.data.withSeedPlot
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mori's rules: growth, coins, full plots, the backfill, and joining two phones' copies. */
class MoriTest {

    private val zone = ZoneId.systemDefault()
    private val today: LocalDate = LocalDate.now()

    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    /** A day whose goal was reached at 08:00. */
    private fun done(date: LocalDate) = DayLog(
        date.toString(), "mizu", 2000, 2000,
        water = listOf(WaterEntry(at(date, 7), at(date, 7), "water", 2000, 2000)), goalReachedAt = at(date, 8)
    )

    private fun missed(date: LocalDate) = DayLog(date.toString(), "mizu", 2000, 2000)

    /**
     * A Pro user who started Mori [daysAgo] days ago. [goal] says which days, counted from that
     * first one (0) to today ([daysAgo]), reached the goal.
     */
    private fun pro(daysAgo: Int, goal: (Int) -> Boolean = { true }): AppData {
        val start = today.minusDays(daysAgo.toLong())
        val logs = (0..daysAgo).map { i -> start.plusDays(i.toLong()).let { if (goal(i)) done(it) else missed(it) } }
        return AppData(
            profile = sampleProfile, style = AppStyle.FOCUS,
            days = logs.associateBy { it.date }, mori = Mori(startDay = start.toString())
        )
    }

    /** Late in the evening [daysAgo] days ago, after that day's goal. */
    private fun evening(daysAgo: Int) = at(today.minusDays(daysAgo.toLong()), 22)

    // ---------- Growth ----------

    @Test
    fun `the stages come at 1, 3, 6, 10, 13 and 15 goal days`() {
        val expected = mapOf(
            1 to MoriStage.SEED, 2 to MoriStage.SEED, 3 to MoriStage.SPROUT, 5 to MoriStage.SPROUT,
            6 to MoriStage.SAPLING, 9 to MoriStage.SAPLING, 10 to MoriStage.YOUNG, 12 to MoriStage.YOUNG,
            13 to MoriStage.TREE, 14 to MoriStage.TREE, 15 to MoriStage.FULL, 60 to MoriStage.FULL
        )
        expected.forEach { (days, stage) -> assertEquals("$days goal days", stage, moriStage(days)) }
        assertEquals(15, FULL_GOAL_DAYS)
    }

    @Test
    fun `each goal day plants one seed and grows every plant by one`() {
        val first = pro(0).forest()
        assertEquals(1, first.plants.size)
        assertEquals(MoriStage.SEED, first.plants.single().stage)
        assertEquals(1, first.plants.single().plantedGoalDay)

        val six = pro(5).forest()
        assertEquals(6, six.plants.size)
        assertEquals(listOf(6, 5, 4, 3, 2, 1), six.plants.sortedBy { it.plantedOn }.map { it.goalDaysGrown })
        assertEquals(MoriStage.SAPLING, six.plants.maxBy { it.goalDaysGrown }.stage)
        assertEquals("six goal days: six coins, no trees yet", 6, pro(5).coinState().balance)
        assertEquals(6, six.growing)
        assertTrue("everything starts as neem on the first plot", six.plants.all { it.species == MoriSpecies.NEEM && it.land == MoriLand.HOME })
    }

    @Test
    fun `after 15 goal days a plant is a full tree, worth five coins`() {
        val f = pro(14).forest()
        assertEquals(1, f.trees)
        assertEquals("15 goal days and one tree", 15 * GOAL_COINS + TREE_COINS, pro(14).coinState().balance)
        val tree = f.plants.single { it.isFull }
        assertEquals(today, tree.fullOn)
        assertEquals(0, tree.toFull)
        assertEquals("the next is one goal day away", 1, f.plants.filter { !it.isFull }.minOf { it.toFull })
    }

    @Test
    fun `a missed day grows nothing and plants nothing`() {
        val f = pro(4) { it != 2 }.forest()
        assertEquals("four goal days, four seeds", 4, f.plants.size)
        assertEquals("the oldest grew on four goal days, not five calendar days", 4, f.plants.maxOf { it.goalDaysGrown })
    }

    @Test
    fun `plants are thirsty after a missed day, until the next goal day`() {
        val dry = pro(3) { it < 2 } // yesterday missed, today not reached yet
        assertTrue(dry.forest().thirsty)
        assertFalse("today's goal is still to come, and yesterday was fine", pro(3) { it < 3 }.forest().thirsty)
        val recovered = dry.copy(days = dry.days + (today.toString() to done(today)))
        assertFalse(recovered.forest().thirsty)
        assertFalse("a new user has nothing to be thirsty", AppData(profile = sampleProfile).forest().thirsty)
    }

    @Test
    fun `nothing ever disappears, and full trees stay full`() {
        val grown = pro(25) { it < 20 } // twenty goal days, then six missed
        val f = grown.forest()
        assertEquals(20, f.plants.size)
        assertEquals(20 - FULL_GOAL_DAYS + 1, f.trees)
        assertTrue(f.thirsty)
        assertTrue("the trees are still full", f.plants.filter { it.isFull }.all { it.stage == MoriStage.FULL })
    }

    // ---------- Plots, coins and the shop ----------

    @Test
    fun `a full plot makes new seeds wait, and new land takes them`() {
        val d = pro(34) // 35 goal days: 30 planted, 5 waiting
        val f = d.forest()
        assertEquals(PLOT_SPOTS, f.plot(MoriLand.HOME)!!.plants.size)
        assertEquals(5, f.waiting)
        assertEquals(21, f.trees)
        assertEquals(PLOT_SPOTS, f.plot(MoriLand.HOME)!!.plants.map { it.spot }.toSet().size)

        val bought = d.buyMori(MoriLand.RIVER, evening(0)).forest()
        assertTrue(bought.owns(MoriLand.RIVER))
        assertEquals("seeds go to the new land", MoriLand.RIVER, bought.seedPlot)
        assertEquals(0, bought.waiting)
        assertEquals(5, bought.plot(MoriLand.RIVER)!!.plants.size)
        assertTrue(bought.plot(MoriLand.RIVER)!!.plants.all { it.stage == MoriStage.SEED && it.plantedOn == today })
        assertEquals(35 * GOAL_COINS + 21 * TREE_COINS - MoriLand.RIVER.price, d.buyMori(MoriLand.RIVER, evening(0)).coinState().balance)
    }

    @Test
    fun `nothing is bought without enough coins`() {
        val young = pro(10) // 11 goal days, no trees: 11 coins
        assertEquals(11, young.coinState().balance)
        assertEquals(young, young.buyMori(MoriSpecies.BANYAN, evening(0)))
        assertEquals(young, young.buyMori(MoriLand.RIVER, evening(0)))
        assertEquals("only owned trees can be picked", young, young.withMoriSpecies(MoriSpecies.PINE, evening(0)))

        // 18 goal days and 4 trees: 38 coins, enough for banyan, which the next seeds become.
        val d = pro(17)
        val after = d.buyMori(MoriSpecies.BANYAN, evening(1)).forest()
        assertTrue(after.owns(MoriSpecies.BANYAN))
        assertEquals(MoriSpecies.BANYAN, after.species)
        assertEquals(38 - MoriSpecies.BANYAN.price, d.buyMori(MoriSpecies.BANYAN, evening(1)).coinState().balance)
        assertEquals("today's seed is banyan", MoriSpecies.BANYAN, after.plants.single { it.plantedOn == today }.species)
        assertTrue("what was already planted stays neem", after.plants.filter { it.plantedOn < today }.all { it.species == MoriSpecies.NEEM })
        assertEquals("owned twice is still bought once", after, d.buyMori(MoriSpecies.BANYAN, evening(1)).buyMori(MoriSpecies.BANYAN, evening(0)).forest())
    }

    @Test
    fun `new seeds can go to any owned plot`() {
        val d = pro(30).buyMori(MoriLand.RIVER, evening(5)) // 26 goal days by then: room is still left at home
        assertEquals(MoriLand.HOME, d.forest().seedPlot)
        val moved = d.withSeedPlot(MoriLand.RIVER, evening(1)).forest()
        assertEquals(MoriLand.RIVER, moved.seedPlot)
        assertEquals("today's seed went to the river", 1, moved.plot(MoriLand.RIVER)!!.plants.size)
        assertEquals("land not owned can't be picked", d, d.withSeedPlot(MoriLand.SNOW, evening(0)))
    }

    @Test
    fun `plots can be named, and a blank name goes back to the land's own`() {
        assertEquals("My happy grove", cleanMoriName("  My   happy\tgrove  "))
        assertEquals(MORI_NAME_MAX, cleanMoriName("x".repeat(60)).length)
        val named = pro(3).withPlotName(MoriLand.HOME, "Neem corner", 10L)
        assertEquals("Neem corner", named.forest().plot(MoriLand.HOME)!!.name)
        assertNull(named.withPlotName(MoriLand.HOME, "   ", 20L).forest().plot(MoriLand.HOME)!!.name)
        assertEquals("land not owned can't be named", named, named.withPlotName(MoriLand.OASIS, "Sandy", 30L))
    }

    @Test
    fun `spots fill from the middle outwards, each once`() {
        assertEquals((0 until PLOT_SPOTS).toSet(), SPOT_ORDER.toSet())
        val first = SPOT_ORDER.first()
        assertTrue(first % PLOT_COLUMNS in 2..3 && first / PLOT_COLUMNS == 2)
    }

    // ---------- Backfill ----------

    @Test
    fun `an existing user's past goal days become a forest, up to 30, without a fanfare`() {
        val history = (1..50).map { done(today.minusDays(it.toLong())) }
        val existing = AppData(profile = sampleProfile, style = AppStyle.FOCUS, days = history.associateBy { it.date })
        val started = existing.withMoriStart()
        assertEquals(today.toString(), started.mori.startDay)
        val f = started.forest()
        assertEquals(BACKFILL_MAX, f.plants.size)
        assertEquals("the most recent 30", history.take(30).map { it.date }.toSet(), f.plants.map { it.id }.toSet())
        assertEquals(30 - FULL_GOAL_DAYS + 1, f.trees)
        assertEquals("already announced", 0, started.newMoriTrees(f))
        assertNull("already celebrated", started.moriMoment(f))
        assertEquals("starting twice changes nothing", started, started.withMoriStart())

        val few = AppData(profile = sampleProfile, style = AppStyle.FOCUS, days = (1..10).map { done(today.minusDays(it.toLong())) }.associateBy { it.date })
        assertEquals(10, few.withMoriStart().forest().plants.size)
        assertEquals(0, few.withMoriStart().forest().trees)
        assertTrue("a brand-new user starts on dry land", AppData(profile = sampleProfile).withMoriStart().forest().plants.isEmpty())
        assertNull("no profile, no Mori yet", AppData().withMoriStart().mori.startDay)
    }

    // ---------- Celebrations ----------

    @Test
    fun `the first tree is celebrated once, and announced once`() {
        val d = pro(14)
        assertEquals(treesMoment(1), d.moriMoment())
        assertNull(d.withMoriMomentsSeen().moriMoment())
        assertEquals(1, d.newMoriTrees())
        assertEquals(0, d.withMoriTreesSeen(1).newMoriTrees())
        assertEquals("never goes down", 1, d.withMoriTreesSeen(1).withMoriTreesSeen(0).mori.treesSeen)
    }

    @Test
    fun `Mori badges are earned in Pro only`() {
        val pro = pro(14)
        assertTrue("mori_first_tree" in pro.qualifyingBadges(zone))
        assertFalse("mori_trees_10" in pro.qualifyingBadges(zone))
        assertFalse("mori_first_tree" in pro.copy(style = AppStyle.PLAYFUL).qualifyingBadges(zone))
    }

    // ---------- Saving and syncing ----------

    @Test
    fun `the same forest on every phone, and nothing is bought twice`() {
        val base = pro(34)
        val a = base.buyMori(MoriLand.RIVER, evening(0)).withPlotName(MoriLand.HOME, "Home grove", 1L)
        val b = base.buyMori(MoriLand.RIVER, evening(0) + 60_000).buyMori(MoriSpecies.BANYAN, evening(0) + 120_000)
            .withPlotName(MoriLand.HOME, "Old grove", 2L)
        val ab = a.mori.joinedWith(b.mori)
        val ba = b.mori.joinedWith(a.mori)
        assertEquals(base.copy(mori = ab).forest(), base.copy(mori = ba).forest())
        assertEquals("joining again changes nothing", ab, ab.joinedWith(b.mori))
        val joined = base.copy(mori = ab).forest()
        assertEquals("one river, paid for once", MoriLand.RIVER.price + MoriSpecies.BANYAN.price, joined.spent)
        assertEquals("the newest name wins", "Old grove", joined.plot(MoriLand.HOME)!!.name)
    }

    @Test
    fun `the cloud copy keeps every choice, and a restore grows the same forest`() {
        val d = pro(34).buyMori(MoriLand.RIVER, evening(0)).withPlotName(MoriLand.RIVER, "Riverside", 5L).withMoriStart()
        val doc = d.toCloudState(now = 99L)
        assertTrue(doc["mori"] is Map<*, *>)
        val restored = d.copy(mori = Mori()).mergedWithCloud(doc, preferCloud = true)
        assertEquals(d.mori, restored.mori)
        assertEquals(d.forest(), restored.forest())
        // The phone's own copy survives a JSON round trip too.
        assertEquals(d.mori, MizuJson.decodeOrNull(MizuJson.encode(d))!!.mori)
        // An old cloud copy without Mori leaves the phone's alone.
        assertEquals(d.mori, d.mergedWithCloud(doc - "mori", preferCloud = false).mori)
    }
}
