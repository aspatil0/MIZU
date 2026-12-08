package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppIcon
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.LookChoice
import com.devinetech.mizu.data.StartIcon
import com.devinetech.mizu.data.withLook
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
    fun `the look picked while signing up sets the style, the theme and the icon`() {
        val dark = AppData().withLook(LookChoice(AppStyle.PLAYFUL, AppTheme.DARK, StartIcon.MIZU))
        assertEquals(AppStyle.PLAYFUL, dark.style)
        assertEquals(AppTheme.DARK, dark.appTheme)
        assertEquals(AppIcon.MIZU, dark.appIcon)
        assertEquals(false, dark.livingIcon)
        assertEquals(listOf("PLAYFUL"), dark.triedStyles)

        val living = AppData().withLook(LookChoice(icon = StartIcon.LIVING))
        assertEquals(AppStyle.FOCUS, living.style)
        assertEquals("Pro follows the phone unless they pick", AppTheme.SYSTEM, living.appTheme)
        assertEquals(true, living.livingIcon)
        assertEquals("the default icon stays underneath", AppIcon.CLASSIC, living.appIcon)
    }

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
