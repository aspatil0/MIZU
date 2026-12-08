package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.goalMoment
import com.devinetech.mizu.data.today
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProCelebrationsTest {

    private val today = AppData().today()

    private fun day(date: LocalDate) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
        water = listOf(WaterEntry(date.toEpochDay(), 1, "water", 2000, 2000))
    )

    /** Goal days on each of the [days] days up to today. */
    private fun streakOf(days: Int, earlierBest: Int = 0): AppData {
        val recent = (0 until days).map { day(today.minusDays(it.toLong())) }
        val old = (0 until earlierBest).map { day(today.minusDays(100L + it)) }
        return AppData(profile = sampleProfile, days = (recent + old).associateBy { it.date })
    }

    @Test
    fun `the moment shows the vessel collected and today's points`() {
        val m = streakOf(1).goalMoment("kenji")
        assertEquals(Vessels.forBuddy("kenji"), m.vessel)
        assertEquals(20, m.points) // one drink, doubled for the goal
        assertEquals(1, m.streak)
    }

    @Test
    fun `a rank up shows on the day it's reached, and only the first time`() {
        assertEquals("Warrior", streakOf(3).goalMoment("mizu").newRank?.name)
        assertEquals("Soldier", streakOf(7).goalMoment("mizu").newRank?.name)
        assertNull(streakOf(4).goalMoment("mizu").newRank)
        assertNull("reached before, with a longer streak", streakOf(3, earlierBest = 9).goalMoment("mizu").newRank)
    }

    @Test
    fun `streak milestones`() {
        assertEquals(7, streakOf(7).goalMoment("mizu").milestone)
        assertNull(streakOf(8).goalMoment("mizu").milestone)
    }
}
