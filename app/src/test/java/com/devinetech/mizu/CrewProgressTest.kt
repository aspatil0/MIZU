package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.CrewUnlock
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.crewDaysOf
import com.devinetech.mizu.data.crewUnlock
import com.devinetech.mizu.data.isNewCrew
import com.devinetech.mizu.data.joinCrewDays
import com.devinetech.mizu.data.shownVessel
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.withCrewDay
import com.devinetech.mizu.data.withCrewSeen
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CrewProgressTest {

    private val start = AppData(profile = sampleProfile, collected = listOf("mizu", "botto")).withToday()

    @Test
    fun `a day counts once for the active avatar, and an existing crew isn't all New`() {
        val counted = start.withCrewDay()
        val active = counted.shownVessel().crew
        assertEquals(1, counted.crewDaysOf(active))
        assertEquals("once a day", counted, counted.withCrewDay())
        CrewAvatars.all.filter { it.buddyId in start.collected }.forEach { assertFalse(it.id, counted.isNewCrew(it)) }
    }

    @Test
    fun `a newly collected avatar is New until it's seen`() {
        val counted = start.withCrewDay()
        val pipko = CrewAvatars.forBuddy("pipko")
        val collected = counted.copy(collected = counted.collected + "pipko")
        assertTrue(collected.isNewCrew(pipko))
        assertFalse(collected.withCrewSeen(pipko).isNewCrew(pipko))
    }

    @Test
    fun `each slot says how it unlocks, from the same rules as Playful`() {
        assertEquals(CrewUnlock.Collected, start.crewUnlock(CrewAvatars.forBuddy("mizu")))
        val todays = Buddies.byId(start.todayLog()!!.characterId)
        assertEquals(CrewUnlock.Today, start.crewUnlock(CrewAvatars.forBuddy(todays.id)))
        val line = Buddies.daily.filter { it.id !in start.collected }
        assertEquals(CrewUnlock.GoalDay(2), start.crewUnlock(CrewAvatars.forBuddy(line[1].id)))
        val legendary = Buddies.all.first { it.streakDays != null }
        assertEquals(CrewUnlock.Streak(legendary.streakDays!!), start.crewUnlock(CrewAvatars.forBuddy(legendary.id)))
        val paid = Buddies.daily.last()
        val unlock = start.copy(premium = Premium.NONE).crewUnlock(CrewAvatars.forBuddy(paid.id))
        assertTrue("a later slot needs a package: $unlock", unlock is CrewUnlock.Plan)
    }

    @Test
    fun `crew progress is backed up and joined, never lost`() {
        val mine = start.copy(crewDays = mapOf("ronin" to 9, "cadet" to 2), crewSeen = listOf("cadet"))
        val crew = mine.toCloudState(0)["crew"] as Map<*, *>
        assertEquals(mapOf("ronin" to 9, "cadet" to 2), crew["days"])
        val other = mapOf("crew" to mapOf("days" to mapOf("ronin" to 4, "scout" to 3), "seen" to listOf("scout")))
        val joined = mine.mergedWithCloud(other, preferCloud = true)
        assertEquals(mapOf("ronin" to 9, "cadet" to 2, "scout" to 3), joined.crewDays)
        assertEquals(setOf("cadet", "scout"), joined.crewSeen.toSet())
        assertEquals(mapOf("a" to 3), joinCrewDays(mapOf("a" to 3), mapOf("a" to 1)))
    }
}
