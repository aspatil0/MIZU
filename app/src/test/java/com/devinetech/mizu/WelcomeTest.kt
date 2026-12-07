package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.GuidePage
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.StartStep
import com.devinetech.mizu.data.afterReset
import com.devinetech.mizu.data.asGuest
import com.devinetech.mizu.data.backToWelcome
import com.devinetech.mizu.data.startStep
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Who sees the welcome guide, and what it's allowed to say. */
class WelcomeTest {

    @Test
    fun `a new user chooses on the Welcome screen, and a guest then sets up a profile`() {
        val new = AppData()
        assertEquals(StartStep.WELCOME, new.startStep)
        assertEquals("the guide alone isn't a choice", StartStep.WELCOME, new.copy(introSeen = true).startStep)

        val guest = new.copy(introSeen = true).asGuest()
        assertEquals(AppMode.GUEST, guest.mode)
        assertEquals(StartStep.PROFILE, guest.startStep)
        assertEquals(StartStep.HOME, guest.copy(profile = sampleProfile).startStep)
    }

    @Test
    fun `going back to the Welcome screen never touches existing data`() {
        assertEquals(StartStep.WELCOME, AppData().asGuest().backToWelcome().startStep)
        val used = AppData(profile = sampleProfile, collected = listOf("mizu")).withToday().asGuest()
        assertEquals(used, used.backToWelcome())
    }

    @Test
    fun `users from before accounts choose how to keep their progress, and lose nothing`() {
        val used = AppData(profile = sampleProfile, collected = listOf("mizu")).withToday()
        assertEquals(AppMode.NONE, used.mode)
        assertEquals(StartStep.CHOOSE_MODE, used.startStep)
        assertEquals(StartStep.HOME, used.asGuest().startStep)
        assertEquals("choosing guest changes nothing else", used, used.asGuest().copy(mode = AppMode.NONE))
    }

    @Test
    fun `someone who already uses Mizu never sees it`() {
        // Saves from before the guide don't have the new field.
        val old = MizuJson.encode(AppData(profile = sampleProfile)).replace(Regex(""","introSeen":false"""), "")
        assertFalse("introSeen" in old)
        val loaded = MizuJson.decodeOrNull(old)!!
        assertFalse(loaded.introSeen)
        assertEquals(StartStep.CHOOSE_MODE, loaded.startStep)
    }

    @Test
    fun `finishing the guide is remembered`() {
        val saved = MizuJson.encode(AppData(introSeen = true).asGuest())
        val loaded = MizuJson.decodeOrNull(saved)!!
        assertTrue(loaded.introSeen)
        assertEquals(StartStep.PROFILE, loaded.startStep)
    }

    @Test
    fun `a reset goes to the Welcome screen and keeps a package`() {
        val used = AppData(profile = sampleProfile, collected = listOf("mizu")).asGuest()
        assertEquals(AppData(introSeen = true), used.afterReset())
        assertEquals(StartStep.WELCOME, used.afterReset().startStep)

        val paid = used.copy(premium = Premium.PRO, codeFails = 2, codeLockedUntil = 99).afterReset()
        assertEquals(AppData(premium = Premium.PRO, codeFails = 2, codeLockedUntil = 99, introSeen = true), paid)
    }

    @Test
    fun `the guide says how many buddies are free`() {
        assertTrue("${Premium.NONE.buddies} buddies are free" in GuidePage.STREAKS.text)
    }

    /** It's shown before we know the user's age, and there's no trial or price to mention. */
    @Test
    fun `the guide never mentions calories, weight, trials, prices or health`() {
        val words = listOf("calorie", "kcal", "weight", "trial", "₹", "$", "kidney", "disease", "cure", "doctor")
        val text = GuidePage.entries.joinToString(" ") { "${it.title} ${it.text} ${it.focusTitle} ${it.focusText}" }.lowercase()
        words.forEach { assertFalse("mentions $it", it in text) }
    }
}
