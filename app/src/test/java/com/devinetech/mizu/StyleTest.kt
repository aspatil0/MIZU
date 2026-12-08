package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Nudge
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.nextNudge
import com.devinetech.mizu.data.ReminderVoice
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.activeStyle
import com.devinetech.mizu.data.isFocus
import com.devinetech.mizu.data.offersFocus
import com.devinetech.mizu.data.shownTheme
import com.devinetech.mizu.data.withStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Focus for new users, Playful kept for everyone from before, and nothing lost when switching. */
class StyleTest {

    private val profile = Profile(
        "Asha", 24, Sex.FEMALE, 162, 58f, 56f, Goal.MAINTAIN, Activity.MODERATE, Climate.HOT
    )
    private val existing = AppData(profile = profile, collected = listOf("mizu", "botto"))

    @Test
    fun `someone new starts in Pro, following the phone's theme`() {
        val fresh = AppData()
        assertEquals(AppStyle.FOCUS, fresh.activeStyle)
        assertTrue(fresh.isFocus)
        assertFalse("nothing to offer before there's a profile", fresh.offersFocus)
        assertEquals(AppTheme.SYSTEM, fresh.shownTheme)
    }

    @Test
    fun `choosing Pro while setting up follows the phone, and Playful keeps the light theme`() {
        val focus = AppData().withStyle(AppStyle.FOCUS, firstTime = true).copy(profile = profile)
        assertEquals(AppStyle.FOCUS, focus.activeStyle)
        assertEquals(AppTheme.SYSTEM, focus.shownTheme)
        assertFalse(focus.offersFocus)

        val playful = AppData().withStyle(AppStyle.PLAYFUL, firstTime = true).copy(profile = profile)
        assertEquals(AppStyle.PLAYFUL, playful.activeStyle)
        assertEquals(AppTheme.LIGHT, playful.shownTheme)
        assertFalse(playful.offersFocus)
    }

    @Test
    fun `existing users keep Playful and are offered Focus once`() {
        assertEquals(AppStyle.PLAYFUL, existing.activeStyle)
        assertTrue(existing.offersFocus)
        assertEquals("their theme isn't changed", AppTheme.LIGHT, existing.shownTheme)

        val tried = existing.withStyle(AppStyle.FOCUS)
        assertEquals(AppStyle.FOCUS, tried.activeStyle)
        assertFalse(tried.offersFocus)
        assertEquals("trying Focus later keeps their theme", AppTheme.LIGHT, tried.shownTheme)

        val kept = existing.withStyle(AppStyle.PLAYFUL)
        assertEquals(AppStyle.PLAYFUL, kept.activeStyle)
        assertFalse("answering Keep also hides the card", kept.offersFocus)
    }

    @Test
    fun `switching back and forth keeps everything`() {
        val there = existing.withStyle(AppStyle.FOCUS).withStyle(AppStyle.PLAYFUL)
        // Only the style changes, and both styles are now noted as tried (no more "Try …" note).
        assertEquals(existing.copy(style = AppStyle.PLAYFUL, triedStyles = listOf("PLAYFUL", "FOCUS")), there)
    }

    @Test
    fun `Focus brings the Coach voice and Playful the playful one`() {
        val newFocus = AppData().withStyle(AppStyle.FOCUS, firstTime = true)
        assertEquals(ReminderVoice.COACH, newFocus.reminders.voice)
        val newPlayful = AppData().withStyle(AppStyle.PLAYFUL, firstTime = true)
        assertEquals(ReminderVoice.ENGLISH, newPlayful.reminders.voice)

        val tried = existing.withStyle(AppStyle.FOCUS)
        assertEquals(ReminderVoice.COACH, tried.reminders.voice)
        assertEquals(ReminderVoice.ENGLISH, tried.withStyle(AppStyle.PLAYFUL).reminders.voice)
        assertEquals("keeping Playful changes nothing", ReminderVoice.ENGLISH, existing.withStyle(AppStyle.PLAYFUL).reminders.voice)
    }

    @Test
    fun `a voice someone picked stays when the style changes`() {
        val hindi = existing.copy(reminders = existing.reminders.copy(voice = ReminderVoice.HINDI))
        assertEquals(ReminderVoice.HINDI, hindi.withStyle(AppStyle.FOCUS).reminders.voice)
        assertEquals(ReminderVoice.HINDI, hindi.withStyle(AppStyle.FOCUS).withStyle(AppStyle.PLAYFUL).reminders.voice)

        // Coach chosen in Playful: answering "Keep this look" doesn't undo it.
        val coach = existing.copy(reminders = existing.reminders.copy(voice = ReminderVoice.COACH))
        assertEquals(ReminderVoice.COACH, coach.withStyle(AppStyle.PLAYFUL).reminders.voice)
        // English chosen in Focus stays too, as long as the style doesn't change.
        val english = existing.withStyle(AppStyle.FOCUS).let { it.copy(reminders = it.reminders.copy(voice = ReminderVoice.ENGLISH)) }
        assertEquals(ReminderVoice.ENGLISH, english.withStyle(AppStyle.FOCUS).reminders.voice)
    }

    @Test
    fun `Focus doesn't mention buddies when suggesting an account`() {
        val guest = existing.copy(mode = AppMode.GUEST)
        assertEquals(Nudge.FIRST_BUDDY, guest.withStyle(AppStyle.PLAYFUL).nextNudge())
        assertNull(guest.withStyle(AppStyle.FOCUS).nextNudge())
    }

    @Test
    fun `a save from before styles loads as Playful`() {
        val old = MizuJson.decodeOrNull(MizuJson.encode(existing).replace(",\"style\":null", ""))!!
        assertNull(old.style)
        assertEquals(AppStyle.PLAYFUL, old.activeStyle)
        assertTrue(old.offersFocus)
    }

    @Test
    fun `a style this version doesn't know falls back to unchosen`() {
        val d = MizuJson.decodeOrNull("""{"collected":["mizu"],"style":"NEON"}""")!!
        assertNull(d.style)
        assertEquals(listOf("mizu"), d.collected)
    }

    @Test
    fun `the style is backed up with the other settings`() {
        val focus = existing.withStyle(AppStyle.FOCUS)
        val settings = focus.toCloudState(0)["settings"] as Map<*, *>
        assertEquals("FOCUS", settings["style"])

        // Another phone, logging in to that account.
        val restored = existing.mergedWithCloud(mapOf("settings" to settings, "settingsAt" to 5L), preferCloud = true)
        assertEquals(AppStyle.FOCUS, restored.activeStyle)
    }

    @Test
    fun `a cloud copy from before styles keeps the phone's choice`() {
        val chosen = existing.withStyle(AppStyle.FOCUS)
        val old = mapOf("settings" to mapOf("appTheme" to "DARK"), "settingsAt" to Long.MAX_VALUE)
        val merged = chosen.mergedWithCloud(old, preferCloud = false)
        assertEquals(AppStyle.FOCUS, merged.style)
        assertEquals(AppTheme.DARK, merged.appTheme)
    }
}
