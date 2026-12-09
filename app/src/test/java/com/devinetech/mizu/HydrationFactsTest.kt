package com.devinetech.mizu

import com.devinetech.mizu.data.HydrationFacts
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Today's water fact: sourced, kind, the same for everyone on a day, and every one shown in turn. */
class HydrationFactsTest {

    @Test
    fun `every fact names a source and makes no health claim`() {
        val claims = listOf("cure", "prevent", "lose weight", "weight loss", "detox", "burn", "healthier", "skin glow", "should drink")
        assertTrue(HydrationFacts.all.size >= 25)
        HydrationFacts.all.forEach { f ->
            assertTrue(f.text, f.text.isNotBlank() && f.source.length > 5)
            claims.forEach { assertTrue("\"${f.text}\" sounds like a claim ($it)", it !in f.text.lowercase()) }
        }
        assertEquals("no repeats", HydrationFacts.all.size, HydrationFacts.all.map { it.text }.toSet().size)
    }

    @Test
    fun `the same day gives the same fact, the next day another, and all are shown before any repeats`() {
        val day = LocalDate.of(2027, 3, 14)
        assertEquals(HydrationFacts.forDate(day), HydrationFacts.forDate(day))
        assertNotEquals(HydrationFacts.forDate(day), HydrationFacts.forDate(day.plusDays(1)))
        val n = HydrationFacts.all.size
        val shown = (0 until n).map { HydrationFacts.forDate(day.plusDays(it.toLong())) }.toSet()
        assertEquals(n, shown.size)
    }
}
