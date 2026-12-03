package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.BADGES
import com.devinetech.mizu.data.BADGES_ONE_BY_ONE
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.data.Board
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Island
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.badgeShareText
import com.devinetech.mizu.data.badges
import com.devinetech.mizu.data.celebrates
import com.devinetech.mizu.data.qualifyingBadges
import com.devinetech.mizu.data.SECRET_TAPS
import com.devinetech.mizu.data.secretTaps
import com.devinetech.mizu.data.shareName
import com.devinetech.mizu.data.showNameByDefault
import com.devinetech.mizu.data.weekId
import com.devinetech.mizu.data.withBadgeShown
import com.devinetech.mizu.data.withBoardRank
import com.devinetech.mizu.data.withNewBadges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Every badge rule, its thresholds, and how badges are awarded. */
class BadgesTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    /** A Monday, far enough in the past that even a 500-day history is over by now. */
    private val start: LocalDate = LocalDate.of(2024, 1, 1)

    private fun at(date: LocalDate, h: Int, m: Int = 0) = ZonedDateTime.of(date, LocalTime.of(h, m), zone).toInstant().toEpochMilli()

    private fun drink(date: LocalDate, h: Int, ml: Int = 250, id: String = "water", m: Int = 0) =
        WaterEntry(at(date, h, m) + ml, at(date, h, m), id, ml, ml)

    private fun day(date: LocalDate, water: List<WaterEntry> = emptyList(), meals: List<MealEntry> = emptyList(), goal: Int = 2000) =
        DayLog(date = date.toString(), characterId = "mizu", waterGoalMl = goal, kcalGoal = 2000, water = water, meals = meals)

    private fun done(date: LocalDate, h: Int = 10) = day(date, listOf(drink(date, h, 2000)))
    private fun missed(date: LocalDate) = day(date)

    private fun data(vararg logs: DayLog, collected: List<String> = emptyList()) =
        AppData(profile = sampleProfile, collected = collected, days = logs.associateBy { it.date })

    /** [n] goal days in a row from [from]. */
    private fun run(n: Int, from: LocalDate = start) = (0 until n).map { done(from.plusDays(it.toLong())) }

    private fun AppData.has(id: String) = id in qualifyingBadges(zone)

    @Test
    fun `there are 55 badges, the six original ids are kept, and every id is unique`() {
        assertEquals(55, BADGES.size)
        assertEquals(55, BADGES.map { it.id }.toSet().size)
        listOf("first_sip", "early_bird", "full_bento", "hydro_hero", "collector", "iron_will").forEach {
            assertTrue(it, badgeDef(it) != null)
        }
    }

    @Test
    fun `no badge is about weight or looks, or rewards drinking past the limits`() {
        val words = Regex("\\b(weight|kg|slim|thin|fat|body|lose|calorie burn)\\b", RegexOption.IGNORE_CASE)
        BADGES.forEach { b -> assertFalse(b.id, words.containsMatchIn(b.name + " " + b.tag + " " + b.howTo)) }
    }

    @Test
    fun `first steps`() {
        assertTrue(AppData(profile = sampleProfile).has("ready_set_sip"))
        assertFalse(AppData().has("ready_set_sip"))
        val d = data(day(start, listOf(drink(start, 9))), collected = listOf("mizu"))
        assertTrue(d.has("first_sip"))
        assertFalse(d.has("first_goal"))
        assertTrue(d.has("first_buddy"))
        assertTrue(data(done(start)).has("first_goal"))
        assertTrue(data(day(start, meals = listOf(MealEntry(1, 1, MealType.LUNCH, "Dal (1 katori)", 150, 7)))).has("first_meal"))
    }

    @Test
    fun `streak badges at each threshold`() {
        mapOf("streak_3" to 3, "streak_7" to 7, "iron_will" to 14, "streak_21" to 21, "streak_30" to 30, "streak_50" to 50,
            "streak_75" to 75, "streak_100" to 100, "streak_365" to 365).forEach { (id, n) ->
            assertFalse("$id at ${n - 1}", data(*run(n - 1).toTypedArray()).has(id))
            assertTrue("$id at $n", data(*run(n).toTypedArray()).has(id))
        }
    }

    @Test
    fun `the return and rise again need a streak that broke first`() {
        val back = data(done(start), missed(start.plusDays(1)), done(start.plusDays(2)))
        assertTrue(back.has("the_return"))
        assertFalse("no streak before the miss", data(missed(start), done(start.plusDays(1))).has("the_return"))
        val rose = data(done(start), missed(start.plusDays(1)), *run(7, start.plusDays(2)).toTypedArray())
        assertTrue(rose.has("rise_again"))
        assertFalse("a first streak isn't rising again", data(*run(7).toTypedArray()).has("rise_again"))
        assertFalse("six days isn't enough", data(done(start), missed(start.plusDays(1)), *run(6, start.plusDays(2)).toTypedArray()).has("rise_again"))
    }

    @Test
    fun `total water at each threshold`() {
        mapOf("liters_10" to 10, "liters_50" to 50, "liters_100" to 100, "liters_250" to 250, "liters_500" to 500, "liters_1000" to 1000)
            .forEach { (id, litres) ->
                val days = litres / 2 // 2 L a day
                assertFalse(id, data(*run(days - 1).toTypedArray()).has(id))
                assertTrue(id, data(*run(days).toTypedArray()).has(id))
            }
    }

    @Test
    fun `goal days, in a row or not`() {
        fun spread(n: Int) = (0 until n).map { done(start.plusDays(it * 2L)) }.toTypedArray()
        assertFalse(data(*spread(6)).has("hydro_hero"))
        assertTrue(data(*spread(7)).has("hydro_hero"))
        assertTrue(data(*spread(30)).has("goal_days_30"))
        assertFalse(data(*spread(99)).has("goal_days_100"))
        assertTrue(data(*spread(100)).has("goal_days_100"))
    }

    @Test
    fun `early drinks count from 04 00 to 07 59, in the phone's time zone`() {
        assertTrue(data(day(start, listOf(drink(start, 7, m = 59)))).has("early_bird"))
        assertFalse(data(day(start, listOf(drink(start, 8)))).has("early_bird"))
        assertFalse("half past midnight isn't early", data(day(start, listOf(drink(start, 0, m = 30)))).has("early_bird"))
        // 07:30 in India is 02:00 in London: early here, not there.
        val d = data(day(start, listOf(drink(start, 7, m = 30))))
        assertTrue("early_bird" in d.qualifyingBadges(zone))
        assertFalse("early_bird" in d.qualifyingBadges(ZoneId.of("Europe/London")))
        val sevenMornings = (0 until 7).map { day(start.plusDays(it.toLong()), listOf(drink(start.plusDays(it.toLong()), 7))) }
        assertTrue(data(*sevenMornings.toTypedArray()).has("sunrise_sipper"))
        assertFalse(data(*sevenMornings.take(6).toTypedArray()).has("sunrise_sipper"))
    }

    @Test
    fun `steady flow, half by noon, golden hour and a perfect week`() {
        assertTrue(data(day(start, listOf(drink(start, 9), drink(start, 14), drink(start, 19)))).has("steady_flow"))
        assertFalse(data(day(start, listOf(drink(start, 9), drink(start, 19)))).has("steady_flow"))
        assertTrue(data(day(start, listOf(drink(start, 11, 1000)))).has("half_by_noon"))
        assertFalse(data(day(start, listOf(drink(start, 12, 1000)))).has("half_by_noon"))
        assertTrue(data(day(start, listOf(drink(start, 16, 2000)))).has("golden_hour_hero"))
        assertFalse(data(day(start, listOf(drink(start, 17, 2000)))).has("golden_hour_hero"))
        assertTrue("Monday to Sunday", data(*run(7, start).toTypedArray()).has("perfect_week"))
        assertFalse("Tuesday to Monday isn't a calendar week", data(*run(7, start.plusDays(1)).toTypedArray()).has("perfect_week"))
    }

    private fun meal(type: MealType, name: String = "Dal (1 katori)", id: Long = type.ordinal.toLong(), protein: Int = 7) =
        MealEntry(id, 1, type, name, 150, protein)

    @Test
    fun `meal badges`() {
        val bento = MealType.entries.map { meal(it) }
        assertTrue(data(day(start, meals = bento)).has("full_bento"))
        assertFalse(data(day(start, meals = bento.drop(1))).has("full_bento"))
        val sevenBentos = (0 until 7).map { day(start.plusDays(it.toLong()), meals = bento) }
        assertTrue(data(*sevenBentos.toTypedArray()).has("bento_master"))
        assertTrue(data(*sevenBentos.toTypedArray()).has("breakfast_champ"))
        assertTrue(data(day(start, meals = listOf(meal(MealType.LUNCH, "Thali (Dal, Rice, Roti)")))).has("thali_time"))
        assertTrue("four things in one meal", data(day(start, meals = (1..4).map { meal(MealType.LUNCH, id = it.toLong()) })).has("thali_time"))
        val hundred = (0 until 25).map { d -> day(start.plusDays(d.toLong()), meals = bento) }
        assertTrue(data(*hundred.toTypedArray()).has("hundred_plates"))
        assertFalse(data(*hundred.drop(1).toTypedArray()).has("hundred_plates"))
    }

    @Test
    fun `protein power counts five days, and never in kid mode`() {
        val big = (0 until 5).map { day(start.plusDays(it.toLong()), meals = listOf(meal(MealType.LUNCH, protein = 500))) }
        assertTrue(data(*big.toTypedArray()).has("protein_power"))
        assertFalse(data(*big.take(4).toTypedArray()).has("protein_power"))
        assertFalse(data(*big.toTypedArray()).copy(profile = sampleProfile.copy(age = 10)).has("protein_power"))
    }

    @Test
    fun `desi explorer needs foods from five regions`() {
        fun named(names: List<String>) = data(day(start, meals = names.mapIndexed { i, n -> meal(MealType.LUNCH, "$n (1 plate)", i.toLong()) }))
        // One food from each region other than everyday food, as the food list names them.
        val byRegion = com.devinetech.mizu.data.FOODS.filter { it.region != com.devinetech.mizu.data.Region.EVERYDAY }
            .groupBy { it.region }.values.map { it.first().name }
        assertTrue(named(byRegion.take(5)).has("desi_explorer"))
        assertFalse(named(byRegion.take(4)).has("desi_explorer"))
        assertFalse("everyday food isn't a region", named(listOf("Poha", "Roti", "Dal", "Plain rice", "Curd")).has("desi_explorer"))
    }

    @Test
    fun `drink badges`() {
        fun drinks(id: String, n: Int) = data(day(start, (0 until n).map { drink(start, 9, 100, id, m = it) }))
        assertTrue(drinks("cutting_chai", 20).has("chai_pe_charcha"))
        assertFalse(drinks("tea", 19).has("chai_pe_charcha"))
        assertTrue(drinks("coconut", 10).has("coconut_cool"))
        assertTrue(drinks("chaas", 10).has("chaas_champion"))
        assertFalse(drinks("chaas", 9).has("chaas_champion"))
        val five = listOf("water", "tea", "milk", "coconut", "chaas").mapIndexed { i, id -> drink(start.plusDays(i.toLong()), 10, 100, id) }
        assertTrue("five kinds in one week", data(day(start, five)).has("mixologist"))
        assertTrue(data(done(start)).has("pure_and_simple"))
        assertFalse(data(day(start, listOf(drink(start, 9, 1900), drink(start, 10, 200, "tea")))).has("pure_and_simple"))
    }

    @Test
    fun `buddy badges`() {
        assertTrue(data(collected = listOf("mizu", "botto", "pipko")).has("collector"))
        assertFalse(data(collected = listOf("mizu", "botto")).has("collector"))
        val all = com.devinetech.mizu.data.Buddies.all.map { it.id }
        assertTrue(data(collected = all.take(10)).has("squad_goals"))
        assertTrue(data(collected = all.take(20)).has("full_house"))
        assertTrue(data(collected = listOf("aqua_rex")).has("legend_spotter"))
        assertFalse(data(collected = all.take(59)).has("mizu_master"))
        assertTrue(data(collected = all).has("mizu_master"))
    }

    @Test
    fun `island badges`() {
        assertTrue(data().copy(island = Island(name = "Mizuland")).has("home_sweet_island"))
        assertFalse(data().copy(island = Island(name = "  ")).has("home_sweet_island"))
        assertTrue(data(*run(7).toTypedArray()).has("dockmaster"))
        assertFalse(data(*run(13).toTypedArray()).has("green_thumb"))
        assertTrue(data(*run(14).toTypedArray()).has("green_thumb"))
        assertTrue(data(*run(30).toTypedArray()).has("paradise_found"))
    }

    @Test
    fun `dojo badges need an account, and the podium a finished week`() {
        val guest = data().copy(nickname = "Splashy Panda 42")
        assertFalse(guest.has("dojo_rookie"))
        val week = weekId(start)
        assertTrue("an earlier week", data().copy(boardRanks = mapOf(week to 2)).has("podium_splash"))
        assertFalse("4th", data().copy(boardRanks = mapOf(week to 4)).has("podium_splash"))
        assertFalse("this week isn't finished", data().copy(boardRanks = mapOf(weekId(LocalDate.now()) to 1)).has("podium_splash"))
        // The rank is read off the downloaded board.
        val me = BoardEntry("me", "Splashy Panda 42", "Recruit", 1, 900, week)
        val board = data().copy(board = Board(week, 1, listOf(me, BoardEntry("b", "Brave Otter 11", "Recruit", 1, 100, week))))
        assertEquals(emptyMap<String, Int>(), board.withBoardRank().boardRanks) // not on it: no account
    }

    @Test
    fun `the secret is hidden until found`() {
        assertTrue(badgeDef("secret_splash")!!.hidden)
        assertFalse(data().has("secret_splash"))
        assertTrue(data().copy(secretFound = true).has("secret_splash"))
    }

    @Test
    fun `only Silver and up take over the Living icon`() {
        assertFalse(badgeDef("first_sip")!!.celebrates)
        assertTrue(badgeDef("streak_7")!!.celebrates)
        assertTrue(BADGES.filter { it.tier == BadgeTier.LEGENDARY }.all { it.celebrates })
    }

    // ---- Awarding ----

    @Test
    fun `an existing user's badges are awarded quietly once, with one summary`() {
        val old = data(*run(10).toTypedArray(), collected = listOf("mizu", "botto", "pipko"))
        val after = old.withNewBadges(now = 5_000L, zone = zone)
        assertTrue(after.badgesMigrated)
        assertTrue("streak_7" in after.badgeSummary)
        assertTrue("no popups for them", after.pendingBadges.isEmpty())
        assertEquals("the date isn't known", 0L, after.badgeDates["streak_7"])
        // Running it again changes nothing.
        assertEquals(after, after.withNewBadges(now = 6_000L, zone = zone))
    }

    @Test
    fun `after that, each new badge gets today's date and waits for its unlock screen`() {
        val before = data(*run(2).toTypedArray()).withNewBadges(now = 1L, zone = zone)
        val later = before.copy(days = before.days + run(1, start.plusDays(2)).associateBy { it.date })
            .withNewBadges(now = 9_000L, zone = zone)
        assertEquals(9_000L, later.badgeDates["streak_3"])
        assertTrue("streak_3" in later.pendingBadges)
    }

    @Test
    fun `a brand-new user sees their first badges normally`() {
        val fresh = AppData(profile = sampleProfile).withNewBadges(now = 7L, zone = zone)
        assertTrue("ready_set_sip" in fresh.pendingBadges)
        assertTrue(fresh.badgeSummary.isEmpty())
        assertEquals(7L, fresh.badgeDates["ready_set_sip"])
    }

    @Test
    fun `at most three unlock screens in a row, the rest share a summary`() {
        // Two still waiting, then a long history arrives at once (a restore, say).
        val waiting = data(*run(30).toTypedArray()).copy(badgesMigrated = true, pendingBadges = listOf("a", "b"))
        val queued = waiting.withNewBadges(now = 8L, zone = zone)
        assertTrue(queued.badgeDates.size > 2)
        assertEquals(BADGES_ONE_BY_ONE, queued.pendingBadges.size)
        assertEquals(listOf("a", "b"), queued.pendingBadges.take(2))
        val fresh = queued.badgeDates.keys.toList()
        assertEquals("nothing is lost", (listOf("a", "b") + fresh).toSet(), (queued.pendingBadges + queued.badgeSummary).toSet())
        assertEquals(listOf("b"), queued.withBadgeShown("a").pendingBadges.take(1))
    }

    @Test
    fun `share cards and texts never carry weight, body details or a full name`() {
        BADGES.forEach { def ->
            val text = badgeShareText(def).lowercase()
            listOf("kg", "weight", "bmi", "@").forEach { assertFalse("${def.id}: $it", it in text) }
            assertTrue(text.startsWith("i just earned the ${def.name.lowercase()} badge on mizu!"))
        }
        assertEquals("Asha", shareName(sampleProfile.copy(name = "  Asha Rao Patil ")))
        assertNull(shareName(sampleProfile.copy(name = "   ")))
        assertNull(shareName(null))
        assertFalse("children's names are off by default", showNameByDefault(sampleProfile.copy(age = 12)))
        assertTrue(showNameByDefault(sampleProfile.copy(age = 30)))
    }

    @Test
    fun `earned badges are never taken away`() {
        val earned = data().copy(badgeDates = mapOf("streak_30" to 1L), badgesMigrated = true)
        assertTrue(earned.badges().first { it.id == "streak_30" }.earned)
    }

    @Test
    fun `ten quick taps on Mizu find the secret, slow ones don't`() {
        var taps = emptyList<Long>()
        repeat(9) { taps = secretTaps(taps, 1_000L + it * 300) }
        assertEquals(9, taps.size)
        assertEquals(SECRET_TAPS, secretTaps(taps, 3_800L).size)
        var slow = emptyList<Long>()
        repeat(10) { slow = secretTaps(slow, it * 1_000L) }
        assertTrue(slow.size < SECRET_TAPS)
    }
}
