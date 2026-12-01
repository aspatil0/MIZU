package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.FREE_FEATURES
import com.devinetech.mizu.data.GuidePage
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.StartStep
import com.devinetech.mizu.data.afterReset
import com.devinetech.mizu.data.startStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Who sees the welcome guide, and what it's allowed to say. */
class WelcomeTest {

    @Test
    fun `a new user sees the guide, then sets up a profile, then Home`() {
        val new = AppData()
        assertEquals(StartStep.WELCOME, new.startStep)
        val ready = new.copy(introSeen = true)
        assertEquals(StartStep.PROFILE, ready.startStep)
        assertEquals(StartStep.HOME, ready.copy(profile = sampleProfile).startStep)
    }

    @Test
    fun `someone who already uses Mizu never sees it`() {
        // Saves from before the guide don't have the new field.
        val old = MizuJson.encode(AppData(profile = sampleProfile)).replace(Regex(""","introSeen":false"""), "")
        assertFalse("introSeen" in old)
        val loaded = MizuJson.decodeOrNull(old)!!
        assertFalse(loaded.introSeen)
        assertEquals(StartStep.HOME, loaded.startStep)
    }

    @Test
    fun `finishing the guide is remembered`() {
        val saved = MizuJson.encode(AppData(introSeen = true))
        assertEquals(StartStep.PROFILE, MizuJson.decodeOrNull(saved)!!.startStep)
    }

    @Test
    fun `after a reset, only free users see the guide again`() {
        val used = AppData(profile = sampleProfile, introSeen = true, collected = listOf("mizu"))
        assertEquals(AppData(), used.afterReset())
        assertEquals(StartStep.WELCOME, used.afterReset().startStep)

        val paid = used.copy(premium = Premium.PRO, codeFails = 2, codeLockedUntil = 99).afterReset()
        assertEquals(AppData(premium = Premium.PRO, codeFails = 2, codeLockedUntil = 99, introSeen = true), paid)
        assertEquals(StartStep.PROFILE, paid.startStep)
    }

    @Test
    fun `the free page lists everything in the Free package`() {
        assertTrue(FREE_FEATURES.containsAll(Premium.NONE.perks))
        assertEquals(FREE_FEATURES.distinct(), FREE_FEATURES)
        assertTrue("${Premium.NONE.buddies} buddies are free" in GuidePage.STREAKS.text)
    }

    /** It's shown before we know the user's age, and there's no trial or price to mention. */
    @Test
    fun `the guide never mentions calories, weight, trials, prices or health`() {
        val words = listOf("calorie", "kcal", "weight", "trial", "₹", "$", "kidney", "disease", "cure", "doctor")
        val text = (GuidePage.entries.flatMap { listOf(it.title, it.text) } + FREE_FEATURES).joinToString(" ").lowercase()
        words.forEach { assertFalse("mentions $it", it in text) }
    }
}
