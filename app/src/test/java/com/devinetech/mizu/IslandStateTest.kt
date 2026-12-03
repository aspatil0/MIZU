package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Island
import com.devinetech.mizu.data.IslandItem
import com.devinetech.mizu.data.IslandMood.DEPARTED
import com.devinetech.mizu.data.IslandMood.RETURNING
import com.devinetech.mizu.data.IslandMood.SCARED
import com.devinetech.mizu.data.IslandMood.THRIVING
import com.devinetech.mizu.data.IslandMood.WAITING
import com.devinetech.mizu.data.IslandRules
import com.devinetech.mizu.data.IslandSky
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.Txt
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.crewSlots
import com.devinetech.mizu.data.islandCrew
import com.devinetech.mizu.data.islandItems
import com.devinetech.mizu.data.islandName
import com.devinetech.mizu.data.islandSkyAt
import com.devinetech.mizu.data.islandStateFor
import com.devinetech.mizu.data.newIslandItems
import com.devinetech.mizu.data.islandStage
import com.devinetech.mizu.data.islandStageFor
import com.devinetech.mizu.data.IslandNoticeKind
import com.devinetech.mizu.data.islandNotice
import com.devinetech.mizu.data.withIslandNoticeSent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class IslandStateTest {

    private val india = ZoneId.of("Asia/Kolkata")
    private val today: LocalDate = LocalDate.of(2026, 3, 11)
    private val crew5 = listOf("botto", "pipko", "kenji", "hootini")

    private fun at(h: Int, m: Int = 0, date: LocalDate = today, zone: ZoneId = india) =
        ZonedDateTime.of(date, LocalTime.of(h, m), zone)

    private fun day(date: LocalDate, done: Boolean, goalReached: Boolean = false) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
        water = if (done) listOf(WaterEntry(date.toEpochDay(), 1, "water", 2000, 2000)) else emptyList(),
        goalReachedAt = if (goalReached) 1L else null
    )

    /** Days counted back from today: true = goal reached, false = missed. The last one is today. */
    private fun history(vararg doneDays: Boolean, collected: List<String> = crew5): AppData {
        val logs = doneDays.mapIndexed { i, done -> day(today.minusDays((doneDays.size - 1 - i).toLong()), done) }
        return AppData(profile = sampleProfile, collected = collected, days = logs.associateBy { it.date })
    }

    private fun AppData.view(time: ZonedDateTime = at(10)) = islandStateFor(this, time)

    // ---- The five states ----

    @Test
    fun `a brand-new user's island is waiting, with the ocean full and Mizu home`() {
        val v = AppData(profile = sampleProfile).view()
        assertEquals(WAITING, v.mood)
        assertEquals(1f, v.waterLevel)
        assertEquals(listOf("mizu"), v.home)
        assertEquals(listOf(IslandItem.HUT, IslandItem.COCONUT_TREE), v.items)
        assertEquals("their first day, nothing drunk yet", WAITING, history(false).view().mood)
    }

    @Test
    fun `a streak with today's goal done is thriving`() {
        val v = history(true, true).view()
        assertEquals(THRIVING, v.mood)
        assertEquals(1f, v.waterLevel)
        assertEquals(5, v.home.size)
        assertFalse(v.waveToday)
    }

    @Test
    fun `waiting stays full until 17 00, then drops a little to 0 85 by midnight`() {
        val d = history(true, false)
        assertEquals(WAITING, d.view(at(16, 59)).mood)
        assertEquals(1f, d.view(at(17, 0)).waterLevel)
        val evening = d.view(at(20, 30)).waterLevel
        assertTrue(evening < 1f && evening > IslandRules.WAITING_LOWEST)
        assertEquals(IslandRules.WAITING_LOWEST, d.view(at(23, 59)).waterLevel, 0.01f)
    }

    @Test
    fun `missing yesterday makes the crew scared, with the ocean half gone`() {
        val v = history(true, false, false).view()
        assertEquals(SCARED, v.mood)
        assertEquals(0.5f, v.waterLevel)
        assertEquals("scared buddies huddle, they don't leave", 5, v.home.size)
        assertEquals("two missed days are still only scared", SCARED, history(true, false, false, false).view().mood)
    }

    @Test
    fun `three missed days in a row and the crew sails away`() {
        val v = history(true, false, false, false, false).view()
        assertEquals(DEPARTED, v.mood)
        assertEquals(0f, v.waterLevel)
        assertTrue(v.home.isEmpty())
        assertEquals("they keep their places in the crew", v.crew, v.away)
    }

    @Test
    fun `in gentle mode the crew never leaves`() {
        val d = history(true, false, false, false, false, false, false)
        val gentle = d.copy(island = Island(gentle = true)).view()
        assertEquals(SCARED, gentle.mood)
        assertEquals(5, gentle.home.size)
    }

    // ---- Coming back ----

    @Test
    fun `the first goal day after a departure brings the wave and the first buddy`() {
        val v = history(true, false, false, false, true).view()
        assertEquals(RETURNING, v.mood)
        assertEquals(1f, v.waterLevel)
        assertTrue(v.waveToday)
        assertEquals(listOf("mizu"), v.home)
        assertEquals("mizu", v.arrivingToday)
    }

    @Test
    fun `one buddy comes home for each goal day, then the island thrives`() {
        val left = booleanArrayOf(true, false, false, false)
        fun after(vararg goalDays: Boolean) = history(*left, *goalDays).view()
        assertEquals(2, after(true, true).home.size)
        assertEquals("botto", after(true, true).arrivingToday)
        assertFalse("only the first day has the wave", after(true, true).waveToday)
        val allBack = after(true, true, true, true, true)
        assertEquals(RETURNING, allBack.mood)
        assertEquals(5, allBack.home.size)
        assertEquals(THRIVING, after(true, true, true, true, true, true).mood)
    }

    @Test
    fun `before today's goal the returning crew waits, with only those already home`() {
        val v = history(true, false, false, false, true, true, false).view()
        assertEquals(WAITING, v.mood)
        assertEquals(2, v.home.size)
        assertNull(v.arrivingToday)
    }

    @Test
    fun `a scare ends with the wave, and everyone is already home`() {
        val v = history(true, false, true).view()
        assertEquals(RETURNING, v.mood)
        assertTrue(v.waveToday)
        assertEquals(5, v.home.size)
        assertEquals(THRIVING, history(true, false, true, true).view().mood)
    }

    @Test
    fun `changing the crew while some are away keeps the same number away`() {
        val d = history(true, false, false, false, true, true)
        val changed = d.copy(island = Island(crew = listOf("kenji", "mizu", "hootini", "botto", "pipko")))
        val v = changed.view()
        assertEquals(listOf("kenji", "mizu"), v.home)
        assertEquals(3, v.away.size)
    }

    @Test
    fun `days before the user started never count as missed`() {
        // One day of history, missed: just started, so not scared.
        assertEquals(WAITING, history(false, false).copy(days = mapOf(today.toString() to day(today, false))).view().mood)
    }

    // ---- Dates and times ----

    @Test
    fun `at midnight the new day starts waiting`() {
        val d = history(true, true)
        assertEquals(THRIVING, d.view(at(23, 59)).mood)
        assertEquals(WAITING, d.view(at(0, 0, today.plusDays(1))).mood)
    }

    @Test
    fun `the date follows the phone's time zone`() {
        // 20:00 UTC on the 11th is already the 12th in India.
        val moment = ZonedDateTime.of(today, LocalTime.of(20, 0), ZoneId.of("UTC"))
        val d = history(true, true)
        assertEquals(THRIVING, d.view(moment.withZoneSameInstant(ZoneId.of("Europe/London"))).mood)
        assertEquals(WAITING, d.view(moment.withZoneSameInstant(india)).mood)
    }

    @Test
    fun `raising the goal after reaching it keeps the day done`() {
        val reached = day(today, false, goalReached = true).copy(waterGoalMl = 3000)
        val d = history(true, true).let { it.copy(days = it.days + (today.toString() to reached)) }
        assertEquals(THRIVING, d.view().mood)
    }

    @Test
    fun `the debug date jump moves the island's day too`() {
        val d = history(true, true).copy(dayOffset = 1)
        assertEquals(WAITING, d.view().mood)
        assertEquals("two days on, yesterday was missed", SCARED, history(true, true).copy(dayOffset = 2).view().mood)
    }

    @Test
    fun `a restored backup shows the same island`() {
        val d = history(true, false, false, false, true, true).copy(island = Island(name = "Mizuland", crew = listOf("pipko", "mizu")))
        val restored = MizuJson.decodeOrNull(MizuJson.encode(d))!!
        assertEquals(d.view(), restored.view())
        assertEquals(d.island, restored.island)
    }

    @Test
    fun `the sky follows the local hour`() {
        assertEquals(IslandSky.MORNING, islandSkyAt(at(6)))
        assertEquals(IslandSky.DAY, islandSkyAt(at(13)))
        assertEquals(IslandSky.EVENING, islandSkyAt(at(18)))
        assertEquals(IslandSky.NIGHT, islandSkyAt(at(22)))
        assertEquals(IslandSky.NIGHT, islandSkyAt(at(3)))
    }

    // ---- Growth and the crew ----

    private fun bestStreakOf(days: Int) = history(*BooleanArray(days) { true }, false)

    @Test
    fun `the island grows with the best streak, and never shrinks`() {
        assertEquals(listOf(IslandItem.HUT, IslandItem.COCONUT_TREE), bestStreakOf(6).islandItems())
        assertTrue(IslandItem.PIER in bestStreakOf(7).islandItems())
        assertTrue(IslandItem.SECOND_TREE in bestStreakOf(7).islandItems())
        assertFalse(IslandItem.GARDEN in bestStreakOf(13).islandItems())
        assertTrue(IslandItem.GARDEN in bestStreakOf(14).islandItems())
        assertTrue(IslandItem.SECOND_HUT in bestStreakOf(14).islandItems())
        assertFalse(IslandItem.LIGHTHOUSE in bestStreakOf(29).islandItems())
        assertTrue(IslandItem.LIGHTHOUSE in bestStreakOf(30).islandItems())
        assertFalse(IslandItem.RAINBOW in bestStreakOf(59).islandItems())
        assertEquals(IslandItem.entries, bestStreakOf(60).islandItems())
        // A broken streak (today missed, after 7 missed days) keeps the pier.
        val broken = history(*BooleanArray(8) { true }, *BooleanArray(7) { false })
        assertTrue(IslandItem.PIER in broken.islandItems())
    }

    @Test
    fun `the painted stage follows the best streak, and never goes down`() {
        assertEquals(listOf(1, 1, 2, 2, 3, 3, 4, 4, 4), listOf(0, 6, 7, 13, 14, 29, 30, 59, 60).map { islandStageFor(it) })
        assertEquals(2, history(*BooleanArray(8) { true }, *BooleanArray(7) { false }).islandStage())
    }

    @Test
    fun `new growth plays once, with the level's headline last`() {
        val d = bestStreakOf(8)
        assertEquals(listOf(IslandItem.SECOND_TREE, IslandItem.PIER), d.newIslandItems())
        assertTrue(d.copy(island = Island(grownSeen = 1)).newIslandItems().isEmpty())
        assertEquals(IslandItem.GARDEN, bestStreakOf(14).copy(island = Island(grownSeen = 1)).newIslandItems().last())
        assertEquals(IslandItem.LIGHTHOUSE, bestStreakOf(30).copy(island = Island(grownSeen = 2)).newIslandItems().last())
        assertEquals(listOf(IslandItem.RAINBOW), bestStreakOf(60).copy(island = Island(grownSeen = 3)).newIslandItems())
    }

    @Test
    fun `five crew slots, and a sixth at a best streak of 21`() {
        assertEquals(5, bestStreakOf(20).crewSlots())
        assertEquals(6, bestStreakOf(21).crewSlots())
    }

    @Test
    fun `the default crew is Mizu and the first unlocked buddies`() {
        assertEquals(listOf("mizu"), AppData(profile = sampleProfile).islandCrew())
        val many = AppData(profile = sampleProfile, collected = listOf("botto", "pipko", "kenji", "hootini", "snowpuff", "rexi"))
        assertEquals(listOf("mizu", "botto", "pipko", "kenji", "hootini"), many.islandCrew())
        val chosen = many.copy(island = Island(crew = listOf("snowpuff", "blaze", "rexi")))
        assertEquals("a locked buddy can't be in the crew", listOf("snowpuff", "rexi"), chosen.islandCrew())
    }

    // ---- Notifications ----

    @Test
    fun `the scared notification comes once, from 10 00 the day after a miss`() {
        val d = history(true, false, false)
        assertNull(d.islandNotice(at(9, 59)))
        val n = d.islandNotice(at(10))!!
        assertEquals(IslandNoticeKind.SCARED, n.kind)
        assertNull("only once a day", d.withIslandNoticeSent(n).islandNotice(at(15)))
    }

    @Test
    fun `the sailed-off notification comes once each time the crew leaves`() {
        val d = history(true, false, false, false, false)
        val n = d.islandNotice(at(8))!!
        assertEquals(IslandNoticeKind.DEPARTED, n.kind)
        val sent = d.withIslandNoticeSent(n)
        assertNull(sent.islandNotice(at(11)))
        // A day later they're still away: no second message.
        val later = sent.copy(dayOffset = 1)
        assertNull(later.islandNotice(at(11)))
    }

    @Test
    fun `each buddy coming home is announced once`() {
        val d = history(true, false, false, false, true)
        val n = d.islandNotice(at(20))!!
        assertEquals(IslandNoticeKind.RETURN, n.kind)
        assertEquals("mizu", n.buddy)
        assertNull(d.withIslandNoticeSent(n).islandNotice(at(21)))
    }

    @Test
    fun `growth is announced once`() {
        val d = bestStreakOf(7)
        val n = d.islandNotice(at(12))!!
        assertEquals(IslandNoticeKind.GREW, n.kind)
        assertEquals(IslandItem.PIER, n.item)
        assertNull(d.withIslandNoticeSent(n).islandNotice(at(12)))
    }

    @Test
    fun `no island notifications when they're off, or before there's a profile`() {
        val d = history(true, false, false)
        assertNull(d.copy(island = Island(notify = false)).islandNotice(at(12)))
        assertNull(d.copy(profile = null).islandNotice(at(12)))
    }

    @Test
    fun `the island is named after the user's first name, or what they chose`() {
        val d = AppData(profile = sampleProfile.copy(name = "Aditya Raj"))
        assertEquals(Txt(R.string.island_title, "Aditya"), d.islandName())
        assertEquals(Txt(R.string.island_custom_name, "Mizuland"), d.copy(island = Island(name = "  Mizuland ")).islandName())
        assertEquals(IslandRules.NAME_MAX, (d.copy(island = Island(name = "x".repeat(40))).islandName().args[0] as String).length)
    }
}
