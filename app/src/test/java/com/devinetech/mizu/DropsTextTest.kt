package com.devinetech.mizu

import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.describe
import com.devinetech.mizu.data.shareText
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What TalkBack reads for a Drop Legend, and the shared line. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DropsTextTest {

    @Test
    fun `TalkBack names the legend, its title, rarity and whether it's unlocked`() {
        val ronin = DropLegends.byId("ronin")!!
        assertEquals("Ronin, The Samurai, Common, unlocked", ronin.describe(true).en())
        assertEquals("Locked: day 1, Common", ronin.describe(false).en())
        assertEquals("Locked: day 60, Mythic", DropLegends.last.describe(false).en())
    }

    @Test
    fun `the shared line carries the brand`() {
        assertEquals("Yukihime · The Fox Princess, unlocked on Mizu", DropLegends.byId("yukihime")!!.shareText().en())
    }
}
