package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.describe
import com.devinetech.mizu.data.moriShareLine
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Mori's words: what TalkBack reads, the share line, and the tone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MoriTextTest {

    private fun plant(species: MoriSpecies, grown: Int) =
        MoriPlant("2026-01-01", MoriLand.HOME, species, 0, LocalDate.of(2026, 1, 1), 1, grown, null)

    @Test
    fun `TalkBack names the tree, its stage and when it'll be full`() {
        assertEquals("Neem sapling, full in 9 goal days", plant(MoriSpecies.NEEM, 6).describe().en())
        assertEquals("Pine tree, full in 1 goal day", plant(MoriSpecies.PINE, 14).describe().en())
        assertEquals("Sakura, a full tree", plant(MoriSpecies.SAKURA, 15).describe().en())
    }

    @Test
    fun `the share line counts trees and the streak`() {
        assertEquals("37 trees grown with Mizu · 42-day streak", moriShareLine(37, 42).en())
        assertEquals("1 tree grown with Mizu", moriShareLine(1, 0).en())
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
