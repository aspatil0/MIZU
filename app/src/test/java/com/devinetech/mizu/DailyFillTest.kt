package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.CrewAvatar
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.DailyFill
import com.devinetech.mizu.data.DailyFills
import com.devinetech.mizu.data.FillKind
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.shownVessel
import com.devinetech.mizu.data.todayFill
import com.devinetech.mizu.data.withToday
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Pro's Today fills with something different each day until the avatar's own picture arrives. */
@RunWith(RobolectricTestRunner::class)
class DailyFillTest {

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    @Test
    fun `the rotation uses every kind, and no two days in a row look alike`() {
        val cycle = DailyFills.cycle
        assertEquals(FillKind.entries.toSet(), cycle.map { it.kind }.toSet())
        cycle.indices.forEach { i ->
            val next = cycle[(i + 1) % cycle.size]
            assertNotEquals("days $i and ${i + 1}", cycle[i].kind, next.kind)
        }
        val day = LocalDate.of(2027, 1, 1)
        assertEquals(DailyFills.forDate(day), DailyFills.forDate(day))
        assertNotEquals(DailyFills.forDate(day), DailyFills.forDate(day.plusDays(1)))
    }

    @Test
    fun `every fill points at something that exists`() {
        DailyFills.cycle.forEach { f ->
            when (f.kind) {
                FillKind.AVATAR -> assertNotNull(f.id, CrewAvatars.byId(f.id))
                FillKind.VESSEL -> assertNotNull(f.id, Vessels.byId(f.id))
                FillKind.PICTURE -> assertTrue(f.id, File(root, "app/src/main/res/drawable-nodpi/fill_${f.id}.webp").exists())
                else -> Unit
            }
        }
    }

    @Test
    fun `the avatar being collected wins once it has its picture, otherwise the day's fill`() {
        val d = AppData(profile = sampleProfile).withToday()
        val today = d.shownVessel().crew
        val all: (CrewAvatar) -> Boolean = { it.id != today.id }
        assertEquals("the day's fill", DailyFills.forDate(java.time.LocalDate.now()), d.todayFill(all))
        assertEquals(DailyFill(FillKind.AVATAR, today.id), d.todayFill { it.id == today.id })
        // An avatar in the rotation without its picture is skipped: never an empty bust on Today.
        val none: (CrewAvatar) -> Boolean = { false }
        assertNotEquals(FillKind.AVATAR, d.todayFill(none).kind)
    }
}
