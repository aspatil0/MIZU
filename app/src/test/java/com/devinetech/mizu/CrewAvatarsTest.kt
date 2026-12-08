package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.shownVessel
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.focus.CrewImages
import com.devinetech.mizu.ui.focus.DEBUG_HERO_AVATAR
import com.devinetech.mizu.ui.focus.heroVessel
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
    fun `twelve are golden, every Legendary and then the last Epics`() {
        val golden = CrewAvatars.all.filter { it.golden }
        assertEquals(CrewAvatars.GOLDEN, golden.size)
        val rarity = Buddies.all.associate { it.id to it.rarity }
        Buddies.all.filter { it.rarity == Rarity.LEGENDARY }.forEach { assertTrue(it.id, CrewAvatars.forBuddy(it.id).golden) }
        assertTrue("only rare ones", golden.all { rarity[it.buddyId] == Rarity.LEGENDARY || rarity[it.buddyId] == Rarity.EPIC })
        assertTrue(CrewAvatars.byId("shogun")!!.golden)
        assertTrue(!CrewAvatars.byId("ronin")!!.golden)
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
        assertTrue("the first avatars are here", pictures.containsAll(listOf("ronin", "shadow_oni", "shinobi", "sea_warden", "shogun", "storm_jarl")))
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
    fun `the trial avatar is for debug builds only and changes nothing saved`() {
        val d = AppData(profile = sampleProfile).withToday()
        val hero = d.heroVessel()
        if (BuildConfig.DEBUG) {
            assertEquals("ronin", DEBUG_HERO_AVATAR)
            assertEquals("ronin", hero.crew.id)
            assertTrue("nothing is collected by showing it", hero.buddyId !in d.collected)
        } else {
            assertNull(DEBUG_HERO_AVATAR)
            assertEquals(d.shownVessel(), hero)
        }
    }
}
