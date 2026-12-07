package com.devinetech.mizu

import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MizuMood
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.widgetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** What the home-screen widget shows. */
class WidgetTest {

    private val today = LocalDate.of(2026, 3, 11)
    private val now = ZonedDateTime.of(today, LocalTime.of(10, 0), ZoneId.of("Asia/Kolkata"))

    private fun day(date: LocalDate, ml: Int) = DayLog(
        date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
        water = if (ml > 0) listOf(WaterEntry(date.toEpochDay(), now.minusHours(1).toInstant().toEpochMilli(), "water", ml, ml))
        else emptyList()
    )

    @Test
    fun `Focus users get the Focus widget in their theme, and Playful keeps Mizu`() {
        val focus = AppData(profile = sampleProfile, style = AppStyle.FOCUS, appTheme = AppTheme.DARK)
        assertTrue(widgetState(focus, now).focus)
        assertEquals(AppTheme.DARK, widgetState(focus, now).theme)
        assertFalse(widgetState(focus.copy(style = AppStyle.PLAYFUL), now).focus)
        assertFalse("existing users stay Playful", widgetState(AppData(profile = sampleProfile), now).focus)
    }

    @Test
    fun `without a profile it only asks to open the app`() {
        assertFalse(widgetState(AppData(), now).ready)
    }

    @Test
    fun `it shows today's water, the percent, the streak and the mood`() {
        val d = AppData(profile = sampleProfile, days = listOf(day(today.minusDays(1), 2000), day(today, 1000)).associateBy { it.date })
        val w = widgetState(d, now)
        assertTrue(w.ready)
        assertEquals(1000, w.ml)
        assertEquals(2000, w.goalMl)
        assertEquals(50, w.percent)
        assertEquals(1, w.streak)
        assertEquals(MizuMood.FINE, w.mood)
        assertEquals("10:00 is the Living icon's morning", com.devinetech.mizu.data.LivingState.WAKEUP, w.living)
    }

    @Test
    fun `before the app is opened today the goal still shows`() {
        val w = widgetState(AppData(profile = sampleProfile), now)
        assertEquals(0, w.ml)
        assertEquals(Targets.waterMl(sampleProfile), w.goalMl)
        assertEquals(0, w.percent)
    }

    @Test
    fun `a reached goal shows a happy Mizu`() {
        val d = AppData(profile = sampleProfile, days = listOf(day(today, 2500)).associateBy { it.date })
        assertEquals(MizuMood.HAPPY, widgetState(d, now).mood)
        assertEquals(125, widgetState(d, now).percent)
    }
}
