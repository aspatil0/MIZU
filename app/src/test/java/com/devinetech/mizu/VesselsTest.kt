package com.devinetech.mizu

import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.VesselMaterial
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.hasVessel
import com.devinetech.mizu.data.shownVessel
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.withActiveVessel
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pro's vessels stand for the buddies one to one, so the collection is shared between the styles. */
class VesselsTest {

    @Test
    fun `every buddy has exactly one vessel, with the same rarity`() {
        assertEquals(Buddies.all.size, Vessels.all.size)
        assertEquals(Buddies.all.map { it.id }, Vessels.all.map { it.buddyId })
        Buddies.all.forEach { assertEquals(it.id, it.rarity, Vessels.forBuddy(it.id).rarity) }
        assertEquals("ids are unique", Vessels.all.size, Vessels.all.map { it.id }.toSet().size)
        assertEquals("names are unique", Vessels.all.size, Vessels.all.map { it.name }.toSet().size)
        Vessels.all.forEach { assertEquals(it, Vessels.byId(it.id)) }
    }

    @Test
    fun `materials follow the rarity tiers`() {
        val tiers = mapOf(
            Rarity.COMMON to setOf(
                VesselMaterial.GLASS, VesselMaterial.FROSTED, VesselMaterial.TINTED, VesselMaterial.PLASTIC,
                VesselMaterial.CLAY, VesselMaterial.BAMBOO
            ),
            Rarity.RARE to setOf(VesselMaterial.STEEL, VesselMaterial.COPPER, VesselMaterial.MATTE_BLACK),
            Rarity.EPIC to setOf(VesselMaterial.TITANIUM, VesselMaterial.BRASS),
            Rarity.LEGENDARY to setOf(VesselMaterial.CRYSTAL, VesselMaterial.DIAMOND)
        )
        Vessels.all.forEach { assertTrue(it.name, it.material in tiers.getValue(it.rarity)) }
    }

    private val start = AppData(profile = sampleProfile, collected = listOf("mizu", "kenji")).withToday()

    @Test
    fun `Home fills today's vessel unless a collected one is chosen`() {
        assertEquals(Vessels.forBuddy(start.todayBuddy().id), start.shownVessel())

        val lota = Vessels.forBuddy("kenji")
        val chosen = start.withActiveVessel(lota)
        assertTrue(chosen.hasVessel(lota))
        assertEquals(lota, chosen.shownVessel())
        assertEquals("back to today's", start.shownVessel(), chosen.withActiveVessel(null).shownVessel())

        val locked = Vessels.forBuddy("mizu_legend")
        assertFalse(start.hasVessel(locked))
        assertEquals("a vessel not collected can't be chosen", start, start.withActiveVessel(locked))
        // Even if one arrives from elsewhere, an uncollected vessel is never shown.
        assertEquals(start.shownVessel(), start.copy(activeVessel = locked.id).shownVessel())
    }

    @Test
    fun `saves from before vessels load with none chosen`() {
        val old = MizuJson.decodeOrNull("""{"collected":["mizu"]}""")!!
        assertNull(old.activeVessel)
        assertEquals("v_tumbler_glass", AppData().copy(activeVessel = "v_tumbler_glass").let {
            MizuJson.decodeOrNull(MizuJson.encode(it))!!.activeVessel
        })
    }

    @Test
    fun `the chosen vessel is backed up with the settings`() {
        val lota = Vessels.forBuddy("kenji")
        val chosen = start.withActiveVessel(lota)
        val settings = chosen.toCloudState(0)["settings"] as Map<*, *>
        assertEquals(lota.id, settings["activeVessel"])

        fun merged(local: AppData, cloud: Map<String, Any?>) =
            local.mergedWithCloud(mapOf("settings" to cloud, "settingsAt" to Long.MAX_VALUE), preferCloud = false).activeVessel
        assertEquals("restored on another phone", lota.id, merged(start, mapOf("activeVessel" to lota.id)))
        assertNull("chosen back to today's elsewhere", merged(chosen, mapOf("activeVessel" to null)))
        assertEquals("a copy from before vessels keeps it", lota.id, merged(chosen, mapOf("appTheme" to "DARK")))
        assertEquals("an unknown id keeps it", lota.id, merged(chosen, mapOf("activeVessel" to "v_space_cup")))
    }
}
