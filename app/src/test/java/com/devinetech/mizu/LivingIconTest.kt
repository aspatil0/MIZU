package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppIcon
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.LivingRules
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.LivingState.BLOOM
import com.devinetech.mizu.data.LivingState.CELEBRATE
import com.devinetech.mizu.data.LivingState.JOYFUL
import com.devinetech.mizu.data.LivingState.TIRED
import com.devinetech.mizu.data.LivingState.WAKEUP
import com.devinetech.mizu.data.LivingState.WILT
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.badgeToAnnounce
import com.devinetech.mizu.data.celebratingBadge
import com.devinetech.mizu.data.icon
import com.devinetech.mizu.data.iconFor
import com.devinetech.mizu.data.livingOn
import com.devinetech.mizu.data.livingStateFor
import com.devinetech.mizu.data.nextLivingChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class LivingIconTest {

    private val india = ZoneId.of("Asia/Kolkata")
    private val today: LocalDate = LocalDate.of(2026, 3, 11)

    private fun at(h: Int, m: Int = 0, date: LocalDate = today, zone: ZoneId = india) =
        ZonedDateTime.of(date, LocalTime.of(h, m), zone)

    /** [ml] of water on [date]. The goal is [goal] ml. */
    private fun day(date: LocalDate, ml: Int, goal: Int = 2000) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = goal, kcalGoal = 2000,
        water = if (ml > 0) listOf(WaterEntry(date.toEpochDay(), 1, "water", ml, ml)) else emptyList()
    )

    private fun data(vararg logs: DayLog) = AppData(profile = sampleProfile, days = logs.associateBy { it.date })

    private fun AppData.state(time: ZonedDateTime) = livingStateFor(this, time)

    // ---- The daily cycle ----

    @Test
    fun `mornings are waking up, whatever was drunk`() {
        assertEquals(WAKEUP, data(day(today, 0)).state(at(5, 0)))
        assertEquals(WAKEUP, data(day(today, 2000)).state(at(11, 59)))
    }

    @Test
    fun `midday is joyful from 30 percent, or tired below it`() {
        assertEquals(TIRED, data(day(today, 500)).state(at(12, 0)))
        assertEquals(JOYFUL, data(day(today, 600)).state(at(12, 0)))
        assertEquals(TIRED, data(day(today, 0)).state(at(16, 59)))
        assertEquals("no log yet today", TIRED, data().state(at(13)))
    }

    @Test
    fun `evening and night bloom from 70 percent, or wilt below it`() {
        assertEquals(WILT, data(day(today, 1300)).state(at(17, 0)))
        assertEquals(BLOOM, data(day(today, 1400)).state(at(17, 0)))
        assertEquals(BLOOM, data(day(today, 1400)).state(at(23, 59)))
    }

    @Test
    fun `a reached goal always counts, even with extra water or a changed goal`() {
        val done = day(today, 1000, goal = 1000)
        assertEquals(JOYFUL, data(done).state(at(13)))
        assertEquals(BLOOM, data(done).state(at(20)))
        // Raising the goal later lowers the share: 1000 of 2500 is 40 %.
        assertEquals(WILT, data(day(today, 1000, goal = 2500)).state(at(20)))
        assertEquals(JOYFUL, data(day(today, 1000, goal = 2500)).state(at(13)))
    }

    @Test
    fun `the night until 05 00 still belongs to the evening before`() {
        val good = data(day(today, 1800))
        assertEquals(BLOOM, good.state(at(0, 30, today.plusDays(1))))
        assertEquals(BLOOM, good.state(at(4, 59, today.plusDays(1))))
        assertEquals(WAKEUP, good.state(at(5, 0, today.plusDays(1))))
        assertEquals("a dry evening wilts through the night", WILT, data(day(today, 200)).state(at(2, 0, today.plusDays(1))))
    }

    @Test
    fun `the hour comes from the phone's time zone`() {
        // 07:00 UTC is 12:30 in India and 07:00 in London.
        val moment = ZonedDateTime.of(today, LocalTime.of(7, 0), ZoneId.of("UTC"))
        val d = data(day(today, 0))
        assertEquals(TIRED, d.state(moment.withZoneSameInstant(india)))
        assertEquals(WAKEUP, d.state(moment.withZoneSameInstant(ZoneId.of("Europe/London"))))
    }

    // ---- Celebrations ----

    @Test
    fun `a new badge is celebrated for 24 hours, over everything else`() {
        val earned = at(18).toInstant().toEpochMilli()
        val d = data(day(today, 0)).copy(badgeDates = mapOf("streak_7" to earned))
        assertEquals(CELEBRATE, d.state(at(18)))
        assertEquals(CELEBRATE, d.state(at(9, 0, today.plusDays(1))))
        assertEquals(CELEBRATE, d.state(at(17, 59, today.plusDays(1))))
        assertEquals("24 hours later it's over", WILT, d.state(at(18, 0, today.plusDays(1))))
        assertEquals("not before it was earned", WILT, d.state(at(17, 59)))
    }

    @Test
    fun `badges with no known date are never celebrated`() {
        val d = data(day(today, 0)).copy(badgeDates = mapOf("streak_7" to 0L))
        assertNull(d.celebratingBadge(at(12).toInstant().toEpochMilli()))
    }

    @Test
    fun `the newest badge is the one celebrated, and each is announced once`() {
        val first = at(9).toInstant().toEpochMilli()
        val second = at(10).toInstant().toEpochMilli()
        val d = data().copy(badgeDates = mapOf("streak_7" to first, "iron_will" to second))
        val now = at(11).toInstant().toEpochMilli()
        assertEquals("iron_will", d.celebratingBadge(now))
        assertEquals("iron_will", d.badgeToAnnounce(now))
        assertNull(d.copy(celebratedBadge = "iron_will").badgeToAnnounce(now))
    }

    // ---- The launcher icon ----

    @Test
    fun `the Living icon is off unless turned on, and a fixed icon turns it off`() {
        val d = data(day(today, 0)).copy(livingIcon = null)
        assertFalse("off by default since Focus", LivingRules.ON_BY_DEFAULT)
        assertEquals(LivingRules.ON_BY_DEFAULT, d.livingOn)
        assertEquals(AppIcon.CLASSIC, d.iconFor(at(13)))
        val on = d.copy(livingIcon = true)
        assertEquals(AppIcon.LIVING_TIRED, on.iconFor(at(13)))
        assertFalse(on.copy(appIcon = AppIcon.SPARKLE).livingOn)
        assertFalse(on.copy(appIcon = AppIcon.MIZU).livingOn)
        assertFalse(on.copy(livingIcon = false).livingOn)
    }

    @Test
    fun `every state has its own launcher icon`() {
        assertEquals(LivingState.entries.size, LivingState.entries.map { it.icon() }.toSet().size)
    }

    @Test
    fun `the debug override shows one state whatever the time`() {
        assertEquals(CELEBRATE, data().copy(livingTest = CELEBRATE).state(at(3)))
    }

    // ---- When it next changes ----

    @Test
    fun `the next change is the next 05 00, 12 00 or 17 00`() {
        val d = data()
        assertEquals(at(12), nextLivingChange(d, at(9)))
        assertEquals(at(17), nextLivingChange(d, at(12)))
        assertEquals(at(5, 0, today.plusDays(1)), nextLivingChange(d, at(17)))
        assertEquals(at(5), nextLivingChange(d, at(1)))
    }

    @Test
    fun `a celebration's end is a change too`() {
        val earned = at(9, 30).toInstant().toEpochMilli()
        val d = data().copy(badgeDates = mapOf("streak_7" to earned))
        // 24 hours later is 09:30 tomorrow, before tomorrow's 12:00.
        assertEquals(at(5, 0, today.plusDays(1)), nextLivingChange(d, at(20)))
        assertEquals(at(9, 30, today.plusDays(1)), nextLivingChange(d, at(6, 0, today.plusDays(1))))
        assertTrue(nextLivingChange(d, at(20)).isAfter(at(20)))
    }
}
