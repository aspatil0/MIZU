package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.activeStyle
import com.devinetech.mizu.data.offersFocus
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.Mori
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.ReminderVoice
import com.devinetech.mizu.data.StartStep
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.startStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the most important rule in CLAUDE.md: never break saved user data. */
class SavedDataTest {

    /** The format version 1.0 wrote to disk. Never edit this string. */
    private val v1Save = """
        {"profile":{"name":"Asha","age":24,"sex":"FEMALE","heightCm":162,"weightKg":58.5,
        "targetWeightKg":55.0,"goal":"MAINTAIN","activity":"MODERATE","climate":"HOT"},
        "days":{"2025-03-01":{"date":"2025-03-01","characterId":"mizu","waterGoalMl":2000,"kcalGoal":1900,
        "water":[{"id":1,"time":1740800000000,"drinkId":"water","ml":2000,"hydrationMl":2000}],
        "meals":[{"id":2,"time":1740810000000,"type":"LUNCH","name":"Dal","kcal":180,"proteinG":9},
        {"id":3,"time":1740830000000,"type":"DINNER","name":"Roti","kcal":120,"proteinG":3}],
        "goalReachedAt":1740800000000}},"collected":["mizu","botto"],"dayOffset":0}
    """.trimIndent()

    @Test
    fun `a version 1 save still loads with nothing lost`() {
        val d = MizuJson.decodeOrNull(v1Save)
        assertNotNull(d)
        assertEquals("Asha", d!!.profile?.name)
        assertEquals(listOf("mizu", "botto"), d.collected)
        val day = d.days.getValue("2025-03-01")
        assertEquals(2000, day.hydrationMl)
        assertEquals(2, day.meals.size)
        assertTrue(day.isDone)
        // Fields added since then start at their defaults.
        assertEquals(Premium.NONE, d.premium)
        assertFalse(d.reminders.enabled)
        assertEquals(ReminderVoice.ENGLISH, d.reminders.voice)
        assertTrue(d.pendingReveals.isEmpty())
        assertFalse(d.introSeen)
        assertEquals(AppMode.NONE, d.mode)
        assertNull(d.account)
        assertNull(d.pendingSignUp)
        assertNull(d.unfinishedAccount)
        assertFalse(d.deletingAccount)
        assertTrue(d.buddyDates.isEmpty() && d.badgeDates.isEmpty())
        assertFalse(d.showBackedUp)
        assertTrue(d.dirtyDays.isEmpty() && !d.dirtyState)
        assertTrue(day.removed.isEmpty())
        assertEquals("", d.nickname)
        assertNull(d.board)
        assertFalse(d.removeEntry)
        assertEquals("the welcome guide is only for new users", StartStep.CHOOSE_MODE, d.startStep)
    }

    @Test
    fun `a version 1 save starts Mori with no choices, and its history becomes a forest`() {
        val d = MizuJson.decodeOrNull(v1Save)!!
        assertEquals(Mori(), d.mori)
        // Its one goal day is old history: it's planted as a seed on the first plot.
        val f = d.forest()
        assertEquals(1, f.plants.size)
        assertEquals("2025-03-01", f.plants.single().id)
    }

    @Test
    fun `a version 1 user keeps the Playful style and is offered Focus once`() {
        val d = MizuJson.decodeOrNull(v1Save)!!
        assertNull(d.style)
        assertEquals(AppStyle.PLAYFUL, d.activeStyle)
        assertTrue(d.offersFocus)
    }

    @Test
    fun `loading and saving again keeps everything`() {
        val first = MizuJson.decodeOrNull(v1Save)!!
        assertEquals(first, MizuJson.decodeOrNull(MizuJson.encode(first)))
    }

    @Test
    fun `a choice this version does not know falls back to the default`() {
        val d = MizuJson.decodeOrNull("""{"collected":["mizu"],"fillTheme":"VOLCANO"}""")
        assertEquals(listOf("mizu"), d?.collected)
        assertEquals(FillTheme.BUDDY, d?.fillTheme)
    }

    @Test
    fun `a save from the old Pro test switch loads without unlocking a package`() {
        val d = MizuJson.decodeOrNull("""{"collected":["mizu","chai"],"proUnlocked":true,"fillTheme":"TREE"}""")!!
        assertEquals(listOf("mizu", "chai"), d.collected)
        assertEquals(FillTheme.TREE, d.fillTheme)
        assertEquals(Premium.NONE, d.premium)
    }

    @Test
    fun `fields from a newer version are ignored`() {
        val d = MizuJson.decodeOrNull("""{"collected":["mizu"],"somethingNew":{"a":[1,2]}}""")
        assertEquals(listOf("mizu"), d?.collected)
    }

    @Test
    fun `an empty object is a fresh start`() {
        assertEquals(AppData(), MizuJson.decodeOrNull("{}"))
    }

    @Test
    fun `broken text is reported as unreadable instead of crashing`() {
        assertNull(MizuJson.decodeOrNull("{not json"))
    }
}
