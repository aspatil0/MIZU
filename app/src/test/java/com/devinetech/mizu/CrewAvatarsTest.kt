package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CrewAvatar
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.CrewTier
import com.devinetech.mizu.data.STAND_IN_AVATAR
import com.devinetech.mizu.data.homeVessel
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.shownVessel
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.focus.CrewImages
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CrewAvatarsTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    @Test
    fun `sixty avatars, one for each buddy, in the buddies' order`() {
        val all = CrewAvatars.all
        assertEquals(60, all.size)
        assertEquals(Buddies.all.map { it.id }, all.map { it.buddyId })
        assertEquals("ids are unique", all.size, all.map { it.id }.toSet().size)
        assertEquals("cadet", all.first().id)
        assertEquals("ronin", all[30].id)
        assertEquals("mizu_god", all.last().id)
        Buddies.all.forEach { assertEquals(it.id, CrewAvatars.forBuddy(it.id).buddyId) }
        // The vessel and the avatar of a buddy are the same collectable.
        Vessels.all.forEach { assertEquals(it.buddyId, it.crew.buddyId) }
    }

    @Test
    fun `six tiers of ten, each with its rarity, and every avatar has its own lore`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        CrewTier.entries.forEachIndexed { i, tier ->
            assertEquals(tier.name, CrewAvatars.all.subList(i * 10, i * 10 + 10).map { it.tier }.toSet(), setOf(tier))
        }
        assertEquals(Rarity.EPIC, CrewAvatars.byId("ronin")!!.rarity)
        assertEquals(Rarity.LEGENDARY, CrewAvatars.byId("mizu_god")!!.rarity)
        assertEquals("The Ronin", CrewAvatars.byId("ronin")!!.name)
        val lore = CrewAvatars.all.map { app.getString(it.lore) }
        lore.forEach { assertTrue(it, it.isNotBlank() && it.length <= 90) }
        assertEquals("each line is its own", 60, lore.toSet().size)
    }

    @Test
    fun `ids can be file names, names are filled in, and colours are opaque`() {
        CrewAvatars.all.forEach {
            assertTrue(it.id, Regex("[a-z][a-z0-9_]*").matches(it.id))
            assertTrue(it.id, it.name.isNotBlank())
            assertEquals(it.id, 0xFFL, it.colour ushr 24)
        }
    }

    @Test
    fun `every crew picture has a known id and its original, and every original has a picture`() {
        val ids = CrewAvatars.all.map { it.id }.toSet()
        val pictures = File(root, "app/src/main/res/drawable-nodpi").list().orEmpty()
            .filter { it.startsWith("crew_") }.map { it.removePrefix("crew_").removeSuffix(".webp") }.toSet()
        val originals = File(root, "tools/art/crew").list().orEmpty()
            .filter { it.startsWith("crew_") }.map { it.removePrefix("crew_").removeSuffix(".png") }.toSet()
        assertTrue("the first avatars are here", pictures.containsAll(listOf("ronin", "shadow_oni", "storm_jarl")))
        assertTrue("the Ronin variants are set aside until replaced", listOf("shinobi", "sea_warden", "shogun").none { it in pictures })
        assertTrue("unknown ids: ${pictures - ids}", (pictures - ids).isEmpty())
        assertEquals("each picture is made from tools/art/crew", originals, pictures)
    }

    @Test
    fun `an avatar without a picture has none to load, so Pro draws its vessel`() {
        assertNotEquals(0, CrewImages.resourceFor(app, "ronin"))
        assertNotNull(CrewImages.loadNow(app, "ronin", 256))
        assertEquals(0, CrewImages.resourceFor(app, "cadet"))
        assertNull(CrewImages.loadNow(app, "cadet", 256))
    }

    @Test
    fun `Home shows the stand-in until the shown avatar has a picture, then switches back by itself`() {
        val d = AppData(profile = sampleProfile).withToday()
        val today = d.shownVessel()
        // No pictures yet except Ronin's: Home shows Ronin.
        val onlyRonin: (CrewAvatar) -> Boolean = { it.id == STAND_IN_AVATAR }
        assertEquals(STAND_IN_AVATAR, d.homeVessel(onlyRonin).crew.id)
        // Today's picture arrives: Home shows it again, with nothing saved in between.
        val both: (CrewAvatar) -> Boolean = { it.id == STAND_IN_AVATAR || it.id == today.crew.id }
        assertEquals(today, d.homeVessel(both))
        // Without the stand-in's picture either, it stays on today's (the crystal bust).
        assertEquals(today, d.homeVessel { false })
        assertTrue("nothing is collected by standing in", Vessels.forBuddy(CrewAvatars.byId(STAND_IN_AVATAR)!!.buddyId).buddyId !in d.collected)
    }

    @Test
    fun `a slot without a picture, or a locked one, gets the frosted bust`() {
        // A soft, frosted silhouette: see-through, but clearly there, in both themes.
        listOf(false, true).forEach { dark ->
            val bust = CrewImages.placeholder(256, dark)
            assertEquals(256, bust.width)
            assertTrue("the bust is drawn (dark: $dark)", bust.getPixel(128, 220) ushr 24 > 30)
            assertEquals("the corners stay clear", 0, bust.getPixel(2, 2) ushr 24)
        }
    }
}
