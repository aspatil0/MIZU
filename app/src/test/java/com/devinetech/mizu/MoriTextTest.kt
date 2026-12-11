package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.describe
import com.devinetech.mizu.data.moriShareLine
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Mori's words: what TalkBack reads, the share line, and the tone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MoriTextTest {

    private fun plant(species: MoriSpecies, grown: Int) =
        MoriPlant("2026-01-01", species, 0, LocalDate.of(2026, 1, 1), 1, grown, null)

    @Test
    fun `TalkBack names the tree, its stage and when it'll be full`() {
        assertEquals("Neem sapling, full in 9 goal days", plant(MoriSpecies.NEEM, 6).describe().en())
        assertEquals("Pine tree, full in 1 goal day", plant(MoriSpecies.PINE, 14).describe().en())
        assertEquals("Sakura, a full tree", plant(MoriSpecies.SAKURA, 15).describe().en())
    }

    @Test
    fun `the share text says plants until a tree is full`() {
        assertEquals("My forest has 11 plants growing in Mizu · 11-day streak", moriShareLine(plants = 11, trees = 0, streak = 11).en())
        assertEquals("My forest has 1 plant growing in Mizu", moriShareLine(plants = 1, trees = 0, streak = 0).en())
        assertEquals("My forest is just starting in Mizu", moriShareLine(plants = 0, trees = 0, streak = 0).en())
    }

    @Test
    fun `the share text says trees grown and more growing once some are full`() {
        assertEquals(
            "I've grown 3 trees and 11 more are growing in Mizu · 11-day streak",
            moriShareLine(plants = 14, trees = 3, streak = 11).en()
        )
        assertEquals("I've grown 1 tree and 1 more is growing in Mizu", moriShareLine(plants = 2, trees = 1, streak = 0).en())
        assertEquals("I've grown 30 trees in Mizu · 2-day streak", moriShareLine(plants = 30, trees = 30, streak = 2).en())
    }

    @Test
    fun `the share link is built from the package name`() {
        assertEquals("https://play.google.com/store/apps/details?id=com.devinetech.mizu", com.devinetech.mizu.data.STORE_LINK)
        assertTrue(com.devinetech.mizu.data.STORE_LINK.endsWith(BuildConfig.APPLICATION_ID))
    }

    @Test
    fun `the land names and the words for plants and full trees`() {
        val res = ApplicationProvider.getApplicationContext<Application>().resources
        assertEquals("Home Meadow", res.getString(R.string.mori_land_home))
        assertEquals("My forest · 11 plants", res.getQuantityString(R.plurals.mori_header, 11, 11))
        assertEquals("0 full trees", res.getQuantityString(R.plurals.mori_full_trees, 0, 0))
        assertEquals("11 of 30 spots", res.getString(R.string.mori_plot_spots, 11, 30))
        assertEquals(
            "A plant becomes a full tree after 15 goal days and gives you 5 coins.",
            res.getString(R.string.mori_tip, com.devinetech.mizu.data.FULL_GOAL_DAYS, com.devinetech.mizu.data.TREE_COINS)
        )
    }

    @Test
    fun `Mori never talks about dying, and never shames`() {
        val res = ApplicationProvider.getApplicationContext<Application>().resources
        val strings = R.string::class.java.fields.filter { it.name.startsWith("mori_") }.map { res.getString(it.getInt(null)) }
        val plurals = R.plurals::class.java.fields.filter { it.name.startsWith("mori_") }.flatMap { f ->
            listOf(1, 2).map { n -> res.getQuantityText(f.getInt(null), n).toString() }
        }
        val forbidden = Regex(
            "\\b(dead|die|dies|dying|died|death|wither|withered|withering|grave|skull|rot|rotting|kill|killed|lazy|fail|failed|failure|shame)\\b",
            RegexOption.IGNORE_CASE
        )
        (strings + plurals).forEach { assertFalse(it, forbidden.containsMatchIn(it)) }
    }
}
