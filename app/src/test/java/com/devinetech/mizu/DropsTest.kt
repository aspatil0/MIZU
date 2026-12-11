package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.DropRarity
import com.devinetech.mizu.data.Drops
import com.devinetech.mizu.data.MAX_STARS
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.dropState
import com.devinetech.mizu.data.dropToCelebrate
import com.devinetech.mizu.data.isNewDrop
import com.devinetech.mizu.data.joinedWith
import com.devinetech.mizu.data.unlockDay
import com.devinetech.mizu.data.withActiveDrop
import com.devinetech.mizu.data.withDropCelebrated
import com.devinetech.mizu.data.withDropSeen
import com.devinetech.mizu.data.withDropsStart
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Drop Legends: the roster, one unlock per goal day, the carry-over, ascension and syncing. */
class DropsTest {

    private val zone = ZoneId.systemDefault()
    private val today: LocalDate = LocalDate.now()

    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun done(date: LocalDate) = DayLog(
        date.toString(), "mizu", 2000, 2000,
        water = listOf(WaterEntry(at(date, 7), at(date, 7), "water", 2000, 2000)), goalReachedAt = at(date, 8)
    )

    private fun part(date: LocalDate, ml: Int) = DayLog(
        date.toString(), "mizu", 2000, 2000, water = if (ml > 0) listOf(WaterEntry(at(date, 7), at(date, 7), "water", ml, ml)) else emptyList()
    )

    /**
     * A Pro user who started Drop Legends [daysAgo] days ago, at 06:00 (before that day's goal).
     * [goal] says which days, from the first (0) to today, reached the goal.
     */
    private fun pro(daysAgo: Int, collected: List<String> = emptyList(), goal: (Int) -> Boolean = { true }): AppData {
        val start = today.minusDays(daysAgo.toLong())
        val logs = (0..daysAgo).map { i -> start.plusDays(i.toLong()).let { if (goal(i)) done(it) else part(it, 600) } }
        return AppData(profile = sampleProfile, style = AppStyle.FOCUS, premium = Premium.LEGEND, collected = collected, days = logs.associateBy { it.date })
            .withDropsStart(at(start, 6))
    }

    @Test
    fun `there are 60 legends, ten of each rarity, from Ronin to Mizu`() {
        val all = DropLegends.all
        assertEquals(60, all.size)
        assertEquals(60, all.map { it.id }.toSet().size)
        assertEquals((1..60).toList(), all.map { it.day })
        DropRarity.entries.forEach { r -> assertEquals(r.name, 10, all.count { it.rarity == r }) }
        assertEquals("ronin", all.first().id)
        assertEquals("mizu", all.last().id)
        assertEquals(DropRarity.ADVANCED, DropLegends.byId("hayate")!!.rarity)
        assertEquals(DropRarity.MYTHIC, DropLegends.byId("renge")!!.rarity)
        assertTrue(all.all { it.id.matches(Regex("[a-z]+")) })
    }

    @Test
    fun `each goal day unlocks the next legend, in order`() {
        val first = pro(0) { false }.dropState()
        assertEquals(0, first.unlocked)
        assertEquals("ronin", first.today.id)
        assertFalse(first.filledToday)

        val three = pro(2).dropState()
        assertEquals(3, three.unlocked)
        assertTrue(three.filledToday)
        assertEquals("today's is full: the third, Sora", "sora", three.today.id)
        assertEquals("tomorrow's waits as a teaser", "zenro", three.next?.id)
        assertEquals(today, three.unlockDay(DropLegends.byId("sora")!!))
    }

    @Test
    fun `a missed day loses nothing, and the same legend waits`() {
        val d = pro(3) { it != 1 && it != 3 } // goal days 0 and 2; today (3) isn't reached yet
        val s = d.dropState()
        assertEquals(2, s.unlocked)
        assertFalse(s.filledToday)
        assertEquals("the third waits for today", "sora", s.today.id)
    }

    @Test
    fun `the old crew carries over, already seen and celebrated, and today isn't counted twice`() {
        val five = CrewAvatars.all.take(5).map { it.buddyId }
        // Today's goal was reached at 08:00; Drop Legends arrives at 09:00.
        val existing = AppData(
            profile = sampleProfile, style = AppStyle.FOCUS, collected = five,
            days = mapOf(today.toString() to done(today))
        )
        val started = existing.withDropsStart(at(today, 9))
        assertEquals(5, started.drops.carried)
        val s = started.dropState()
        assertEquals("only what was collected", 5, s.unlocked)
        assertNull("nothing to celebrate", started.dropToCelebrate(s))
        assertFalse(started.isNewDrop(DropLegends.all[4], s))
        assertTrue("today is done: the last carried one shows full", s.filledToday)
        assertEquals(DropLegends.all[4], s.today)
        assertEquals(DropLegends.all[5], s.next)
        assertNull("carried over: the date isn't known", s.unlockDay(DropLegends.all[0]))
        assertEquals("starting again changes nothing", started, started.withDropsStart(at(today, 10)))
        assertNull("no profile, no start", AppData().withDropsStart(1L).drops.startAt)
    }

    @Test
    fun `unlocks are celebrated once, in order`() {
        val d = pro(1)
        assertEquals(DropLegends.all[0], d.dropToCelebrate())
        val once = d.withDropCelebrated(DropLegends.all[0])
        assertEquals(DropLegends.all[1], once.dropToCelebrate())
        assertNull(once.withDropCelebrated(DropLegends.all[1]).dropToCelebrate())
        assertFalse("celebrated means seen", once.isNewDrop(DropLegends.all[0]))
        assertTrue(once.isNewDrop(DropLegends.all[1]))
        assertFalse(once.withDropSeen(DropLegends.all[1]).isNewDrop(DropLegends.all[1]))
    }

    @Test
    fun `after all 60, the active legend ascends, up to three stars`() {
        val d = pro(65) // 66 goal days: 60 unlocks, then 6 more
        val s = d.dropState()
        assertTrue(s.allCollected)
        assertEquals("Mizu fills until another is picked", MAX_STARS, s.stars(DropLegends.last))
        assertEquals(DropLegends.last, s.today)

        // Picking Ronin the evening after the 63rd goal day: the last three goal days are Ronin's.
        val ronin = DropLegends.all[0]
        val picked = d.withActiveDrop(ronin, at(today.minusDays(3), 22)).dropState()
        assertEquals(ronin, picked.active)
        assertEquals(3, picked.stars(ronin))
        assertEquals(3, picked.stars(DropLegends.last))
        assertEquals("today fills the active one", ronin, picked.today)
        assertEquals("a locked legend can't be picked", pro(2), pro(2).withActiveDrop(DropLegends.all[30], 1L))
    }

    @Test
    fun `two phones agree, and a restore brings everything back`() {
        val a = pro(10).withDropCelebrated(DropLegends.all[3]).withActiveDrop(DropLegends.all[2], 5L)
        val b = pro(10).copy(drops = pro(10).drops.copy(startAt = pro(10).drops.startAt!! + 1000, carried = 0))
            .withDropSeen(DropLegends.all[7])
        val ab = a.drops.joinedWith(b.drops)
        assertEquals(ab, b.drops.joinedWith(a.drops))
        assertEquals("the earlier start wins", a.drops.startAt, ab.startAt)
        assertEquals(4, ab.celebrated)
        assertTrue("seen on either phone", DropLegends.all[7].id in ab.seen)
        assertEquals("joining again changes nothing", ab, ab.joinedWith(b.drops))

        val doc = a.toCloudState(now = 1L)
        assertTrue(doc["drops"] is Map<*, *>)
        val restored = a.copy(drops = Drops()).mergedWithCloud(doc, preferCloud = true)
        assertEquals(a.drops, restored.drops)
        assertEquals(a.dropState(), restored.dropState())
        assertEquals(a.drops, MizuJson.decodeOrNull(MizuJson.encode(a))!!.drops)
        assertEquals("an older copy without drops leaves the phone's alone", a.drops, a.mergedWithCloud(doc - "drops", preferCloud = false).drops)
    }
}
