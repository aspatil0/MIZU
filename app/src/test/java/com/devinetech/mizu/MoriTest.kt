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
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.MoriStage
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.GRID_COLUMNS
import com.devinetech.mizu.data.GRID_ROWS
import com.devinetech.mizu.data.MAX_SPOTS
import com.devinetech.mizu.data.MoriName
import com.devinetech.mizu.data.PLOT_SPOTS
import com.devinetech.mizu.data.moriBlock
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
import com.devinetech.mizu.data.withHomeLand
import com.devinetech.mizu.data.withMoriTipSeen
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mori's rules: growth, coins, one forest on every land, the backfill, and joining two phones' copies. */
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
            profile = sampleProfile, style = AppStyle.FOCUS, premium = Premium.LEGEND,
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
        assertTrue("everything starts as neem", six.plants.all { it.species == MoriSpecies.NEEM })
        assertEquals("on Home Meadow", listOf(MoriLand.HOME), six.plots.map { it.land })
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
    fun `buying a land shows the plants already grown, in the same spots`() {
        val d = pro(10) // 11 goal days: 11 plants, 11 coins
        val before = d.forest()
        assertEquals(11, before.plants.size)
        val bought = d.buyMori(MoriLand.RIVER, evening(0)).forest()
        assertTrue(bought.owns(MoriLand.RIVER))
        val river = bought.plot(MoriLand.RIVER)!!
        val home = bought.plot(MoriLand.HOME)!!
        assertEquals("never an empty field", 11, river.plants.size)
        assertEquals("the same plants, spots and growth", before.plants, river.plants)
        assertEquals(home.plants, river.plants)
        assertEquals("plants are counted once, not once per land", 11, bought.plants.size)
        assertEquals("the new land becomes Home", MoriLand.RIVER, bought.home)
        assertEquals(11 * GOAL_COINS - MoriLand.RIVER.price, d.buyMori(MoriLand.RIVER, evening(0)).coinState().balance)
    }

    @Test
    fun `growth applies to every land at once`() {
        val d = pro(16).buyMori(MoriLand.RIVER, evening(5)).buyMori(MoriLand.VALLEY, evening(1))
        val yesterday = d.forest(today.minusDays(1))
        val now = d.forest()
        assertEquals(listOf(MoriLand.HOME, MoriLand.RIVER, MoriLand.VALLEY), now.plots.map { it.land })
        now.plots.forEach { assertEquals("${it.land}", now.plants, it.plants) }
        // Today's goal day grew every plant on every land by one, and planted one more everywhere.
        assertEquals(yesterday.plants.size + 1, now.plot(MoriLand.RIVER)!!.plants.size)
        yesterday.plants.forEach { p ->
            now.plots.forEach { plot -> assertEquals(p.goalDaysGrown + 1, plot.plants.single { it.id == p.id }.goalDaysGrown) }
        }
        assertEquals("full trees are counted once", 3, now.trees)
        assertTrue(now.plots.all { it.trees == 3 })
    }

    @Test
    fun `when all 30 spots are planted, every land grows to 48, then 70`() {
        assertEquals(PLOT_SPOTS, pro(28).forest().capacity) // 29 plants
        val thirty = pro(29).forest()
        assertEquals(30, thirty.plants.size)
        assertEquals("all 30 used: room for 48", 48, thirty.capacity)
        assertEquals(0, thirty.waiting)
        val more = pro(40).buyMori(MoriLand.RIVER, evening(20)).forest()
        assertEquals(41, more.plants.size)
        assertTrue("every land grows together", more.plots.all { it.capacity == 48 })
        assertEquals(70, pro(47).forest().capacity) // 48 plants
        val full = pro(74).forest()
        assertEquals(MAX_SPOTS, full.plants.size)
        assertEquals(70, full.capacity)
        assertEquals("only after 70 does a seed wait", 5, full.waiting)
        assertEquals("each spot once", MAX_SPOTS, full.plants.map { it.spot }.toSet().size)
        // The first 30 never move when the forest grows.
        assertEquals(pro(29).forest().plants.map { it.spot }, full.plants.take(30).map { it.spot })
    }

    @Test
    fun `the Home land is the newest bought, until another is picked`() {
        val d = pro(30).buyMori(MoriLand.RIVER, evening(10)) // 21 coins by then
        assertEquals(MoriLand.RIVER, d.forest().home)
        val meadow = d.withHomeLand(MoriLand.HOME, evening(5))
        assertEquals(MoriLand.HOME, meadow.forest().home)
        assertEquals("land not owned can't be Home", meadow, meadow.withHomeLand(MoriLand.SNOW, evening(4)))
        assertEquals("picking it again changes nothing", meadow, meadow.withHomeLand(MoriLand.HOME, evening(3)))
        val valley = meadow.buyMori(MoriLand.VALLEY, evening(2)).forest()
        assertEquals("a newer land becomes Home", MoriLand.VALLEY, valley.home)
        assertEquals(MoriLand.VALLEY, valley.homePlot.land)
        assertEquals("Home's plants are the forest", valley.plants, valley.homePlot.plants)
        assertEquals("a new user's Home is Home Meadow", MoriLand.HOME, AppData(profile = sampleProfile).forest().home)
    }

    @Test
    fun `a land bought before this kept its typed name, and a default name shows the land's own`() {
        val d = pro(20).buyMori(MoriLand.RIVER, evening(2))
        val named = d.copy(
            mori = d.mori.copy(
                names = listOf(MoriName("home", "My Own", 1L), MoriName("river", "Sunny bend", 2L))
            )
        ).forest()
        assertNull("still the default", named.plot(MoriLand.HOME)!!.name)
        assertEquals("typed by the user", "Sunny bend", named.plot(MoriLand.RIVER)!!.name)
        assertTrue(MoriLand.HOME.isDefaultName("First plot"))
        assertTrue(MoriLand.RIVER.isDefaultName(" river  bank "))
        assertFalse(MoriLand.HOME.isDefaultName("River Bank"))
    }

    @Test
    fun `River Bank always has its river, other lands get a stream at 10 trees`() {
        val d = pro(10).buyMori(MoriLand.RIVER, evening(0)).forest()
        assertTrue(d.plot(MoriLand.RIVER)!!.hasStream)
        assertFalse(d.plot(MoriLand.HOME)!!.hasStream)
        assertTrue(pro(23).forest().plot(MoriLand.HOME)!!.hasStream) // 10 trees
    }

    @Test
    fun `the first-visit tip is closed once, on every phone`() {
        val d = pro(3)
        assertFalse(d.mori.tipSeen)
        val seen = d.withMoriTipSeen()
        assertTrue(seen.mori.tipSeen)
        assertEquals(seen, seen.withMoriTipSeen())
        assertTrue(d.mori.joinedWith(seen.mori).tipSeen)
        assertTrue(seen.mori.joinedWith(d.mori).tipSeen)
    }

    @Test
    fun `nothing is bought without enough coins`() {
        val young = pro(1) // 2 goal days, no trees: 2 coins
        assertEquals(2, young.coinState().balance)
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
    fun `plots can be named, and a blank name goes back to the land's own`() {
        assertEquals("My happy grove", cleanMoriName("  My   happy\tgrove  "))
        assertEquals(MORI_NAME_MAX, cleanMoriName("x".repeat(60)).length)
        val named = pro(3).withPlotName(MoriLand.HOME, "Neem corner", 10L)
        assertEquals("Neem corner", named.forest().plot(MoriLand.HOME)!!.name)
        assertNull(named.withPlotName(MoriLand.HOME, "   ", 20L).forest().plot(MoriLand.HOME)!!.name)
        assertEquals("land not owned can't be named", named, named.withPlotName(MoriLand.OASIS, "Sandy", 30L))
    }

    @Test
    fun `spots fill from the middle outwards, each once, the middle 6 by 5 first`() {
        assertEquals((0 until GRID_COLUMNS * GRID_ROWS).toSet(), SPOT_ORDER.toSet())
        assertEquals(MAX_SPOTS, SPOT_ORDER.size)
        // Where the forest has always planted: the middle of the old 6 x 5 plot.
        assertEquals(3 * GRID_COLUMNS + 4, SPOT_ORDER.first())
        val b = moriBlock(PLOT_SPOTS)
        assertTrue(SPOT_ORDER.take(PLOT_SPOTS).all { it % GRID_COLUMNS in b.col0..b.col1 && it / GRID_COLUMNS in b.row0..b.row1 })
        val b48 = moriBlock(48)
        assertTrue(SPOT_ORDER.take(48).all { it % GRID_COLUMNS in b48.col0..b48.col1 && it / GRID_COLUMNS in b48.row0..b48.row1 })
        assertEquals(30, b.columns * b.rows)
        assertEquals(48, b48.columns * b48.rows)
        assertEquals(70, moriBlock(70).columns * moriBlock(70).rows)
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
        assertEquals("one forest, however many lands", base.forest().plants.size, base.copy(mori = ab).forest().plants.size)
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
