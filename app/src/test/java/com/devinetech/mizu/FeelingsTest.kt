package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.FEELING_SKIPPED
import com.devinetech.mizu.data.Feeling
import com.devinetech.mizu.data.asksFeeling
import com.devinetech.mizu.data.feelingOn
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.withFeeling
import com.devinetech.mizu.data.withStyle
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Pro's optional mood check-in: when it asks, what it saves, and that it never leaves the phone. */
@RunWith(RobolectricTestRunner::class)
class FeelingsTest {

    private fun pro(drinks: Int, on: Boolean = true): AppData {
        var d = AppData(profile = sampleProfile).withStyle(AppStyle.FOCUS, firstTime = true).withToday().copy(feelingCheckIn = on)
        // Ten minutes apart, so no drink is taken for a double tap.
        repeat(drinks) { i -> d = d.logWater(DRINKS.first(), 250, 1_000_000L + i * 600_000L) }
        return d
    }

    @Test
    fun `it's off until turned on`() {
        assertFalse(AppData().feelingCheckIn)
        assertFalse(pro(drinks = 5, on = false).asksFeeling())
    }

    @Test
    fun `it asks after the third drink, once a day, and only in Pro`() {
        assertFalse(pro(drinks = 2).asksFeeling())
        assertTrue(pro(drinks = 3).asksFeeling())
        val answered = pro(drinks = 3).withFeeling(Feeling.GOOD)
        assertFalse("once a day", answered.asksFeeling())
        assertEquals(Feeling.GOOD, answered.feelingOn(answered.today()))
        assertFalse("not in Playful", pro(drinks = 3).withStyle(AppStyle.PLAYFUL).asksFeeling())
    }

    @Test
    fun `closing the sheet counts as asked, with no feeling saved`() {
        val skipped = pro(drinks = 3).withFeeling(null)
        assertFalse(skipped.asksFeeling())
        assertEquals(FEELING_SKIPPED, skipped.feelings[skipped.todayKey()])
        assertNull(skipped.feelingOn(skipped.today()))
    }

    @Test
    fun `feelings stay on the phone, never in the cloud copy, and survive a merge`() {
        val answered = pro(drinks = 3).withFeeling(Feeling.LOW)
        val cloud = answered.toCloudState(0)
        val text = cloud.toString()
        assertFalse("no feelings in the cloud copy", "feelings" in text || "feelingCheckIn" in text)
        val merged = answered.mergedWithCloud(cloud, preferCloud = true)
        assertEquals(answered.feelings, merged.feelings)
        assertTrue(merged.feelingCheckIn)
    }
}
