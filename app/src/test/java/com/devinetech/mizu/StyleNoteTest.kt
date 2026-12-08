package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.keepingPlayful
import com.devinetech.mizu.data.styleToTry
import com.devinetech.mizu.data.withStyle
import com.devinetech.mizu.data.withStylesTried
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Home's small "Try our Pro / Playful style" note, and the saved list of styles tried. */
@RunWith(RobolectricTestRunner::class)
class StyleNoteTest {

    private val pro = AppData(profile = sampleProfile).withStyle(AppStyle.FOCUS, firstTime = true)

    @Test
    fun `Pro users are offered Playful, and Playful users Pro`() {
        assertEquals(AppStyle.PLAYFUL, pro.styleToTry())
        val playful = AppData(profile = sampleProfile).withStyle(AppStyle.PLAYFUL, firstTime = true)
        assertEquals(AppStyle.FOCUS, playful.styleToTry())
    }

    @Test
    fun `once both have been tried, the note never comes back`() {
        val tried = pro.withStyle(AppStyle.PLAYFUL)
        assertNull(tried.styleToTry())
        assertNull("switching back doesn't bring it back", tried.withStyle(AppStyle.FOCUS).styleToTry())
    }

    @Test
    fun `answering the one-time Pro offer either way means no note`() {
        val before = AppData(profile = sampleProfile) // from before styles: Playful, style not chosen
        assertNull("tried Pro after using Playful", before.withStyle(AppStyle.FOCUS).styleToTry())
        assertNull("kept Playful: that's a no to Pro", before.keepingPlayful().styleToTry())
    }

    @Test
    fun `closing the note counts as an answer`() {
        assertNull(pro.withStylesTried(listOf(AppStyle.PLAYFUL)).styleToTry())
    }

    @Test
    fun `nothing is suggested before a profile or a chosen style`() {
        assertNull(AppData().styleToTry())
        assertNull("the one-time Pro offer asks those first", AppData(profile = sampleProfile).styleToTry())
    }

    @Test
    fun `the list is backed up and joined with the cloud's, and an unknown style is harmless`() {
        val tried = pro.withStyle(AppStyle.PLAYFUL)
        val settings = tried.toCloudState(0)["settings"] as Map<*, *>
        assertEquals(listOf("FOCUS", "PLAYFUL"), settings["triedStyles"])
        // An older cloud copy still adds what it knows.
        val older = mapOf("settings" to mapOf("triedStyles" to listOf("PLAYFUL", "FUTURE_STYLE")), "settingsAt" to 0L)
        val joined = pro.mergedWithCloud(older, preferCloud = false)
        assertEquals(listOf("FOCUS", "PLAYFUL", "FUTURE_STYLE"), joined.triedStyles)
        assertNull(joined.styleToTry())
        // A save with a style name from a newer version still loads.
        assertEquals(joined.triedStyles, MizuJson.decodeOrNull(MizuJson.encode(joined))?.triedStyles)
    }
}
