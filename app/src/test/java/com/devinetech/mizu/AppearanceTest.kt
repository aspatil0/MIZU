package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.withoutTestTools
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppearanceTest {

    @Test
    fun `the old Testing tools are undone, and nothing else changes`() {
        val shifted = AppData(profile = sampleProfile, dayOffset = 3, livingTest = LivingState.entries.first())
        val back = shifted.withoutTestTools()
        assertEquals(0, back.dayOffset)
        assertNull(back.livingTest)
        assertEquals(shifted.copy(dayOffset = 0, livingTest = null), back)
        val normal = AppData(profile = sampleProfile)
        assertSame("no change, no write", normal, normal.withoutTestTools())
    }
}
