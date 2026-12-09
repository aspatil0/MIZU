package com.devinetech.mizu

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.DailyFill
import com.devinetech.mizu.data.DailyFills
import com.devinetech.mizu.data.FillKind
import com.devinetech.mizu.ui.focus.DailyFillArt
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.GoalMoment
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.focus.CrewFill
import com.devinetech.mizu.ui.focus.CrewImages
import com.devinetech.mizu.ui.focus.FocusGoals
import com.devinetech.mizu.ui.focus.FocusHome
import com.devinetech.mizu.ui.focus.ProGoalReachedContent
import com.devinetech.mizu.ui.focus.ShowroomContent
import com.devinetech.mizu.ui.focus.CrewCard
import com.devinetech.mizu.ui.focus.proName
import com.devinetech.mizu.ui.focus.rarityLabel
import com.devinetech.mizu.ui.screens.HomeActions
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The Mizu Crew's crystal avatars in Pro: Home at 0, 50 and 100 % in light and dark, the Crew grid,
 * the showroom, the celebration, a locked silhouette and the vessel an avatar without a picture
 * falls back to. Home shows the stand-in (Ronin) while the shown avatar has no picture yet; a slot
 * without one is a "coming soon" crystal bust. PNGs: build/screens/crew_*.png.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class CrewAvatarScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Loaded up front, so the first frame already has the picture (the app loads it in the background). */
    @Before
    fun preload() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        GALLERY.forEach { id -> listOf(256, 512, 1024).forEach { CrewImages.loadNow(app, id, it) } }
        // Locked tiles show a silhouette of the real picture, made in the background in the app.
        GALLERY.forEach { id -> listOf(true, false).forEach { dark -> CrewImages.silhouetteNow(app, id, 256, dark) } }
        DailyFills.PICTURES.forEach { id -> listOf(256, 512).forEach { CrewImages.loadNamedNow(app, "fill_$id", it) } }
    }

    private fun shot(name: String, dark: Boolean, millis: Long = 3000, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false // the water moves forever
        rule.setContent {
            MizuTheme(dark = dark, focus = true) {
                Surface(
                    Modifier.fillMaxSize().mizuBackdrop(),
                    color = Color.Transparent, contentColor = MizuColors.Text, content = content
                )
            }
        }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screens/crew_$name.png")
    }

    private fun home(level: Float): @Composable () -> Unit = {
        val d = focusSample(level = level)
        FocusHome(d, d.todayLog()!!, HomeActions())
    }

    // ---------- Home, Ronin at 0, 50 and 100 % ----------

    /** Someone new in Pro: their first avatar (Cadet) has no picture yet, so Ronin stands in. */
    @Test fun homeNewUserDark() = shot("home_new_user_dark", dark = true) {
        val d = focusSample(level = 0.3f, history = false).copy(collected = emptyList())
        FocusHome(d, d.todayLog()!!, HomeActions())
    }

    @Test fun home0Dark() = shot("home_0_dark", dark = true, content = home(0f))
    @Test fun home50Dark() = shot("home_50_dark", dark = true, content = home(0.5f))
    @Test fun home100Dark() = shot("home_100_dark", dark = true, content = home(1f))
    @Test fun home0Light() = shot("home_0_light", dark = false, content = home(0f))
    @Test fun home50Light() = shot("home_50_light", dark = false, content = home(0.5f))
    @Test fun home100Light() = shot("home_100_light", dark = false, content = home(1f))

    // ---------- The fill on its own, large, at each level and as a silhouette ----------

    @Composable
    private fun Levels() {
        val ronin = Vessels.forBuddy("ponpoko")
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CrewFill(ronin, level, null, Modifier.width(68.dp), live = false)
                        Text("${(level * 100).toInt()} %", color = MizuColors.Muted)
                    }
                }
            }
            // The showroom's size, live; then locked, and an avatar with no picture yet (the crystal bust).
            CrewFill(ronin, 0.62f, null, Modifier.width(220.dp).align(Alignment.CenterHorizontally))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                CrewFill(ronin, 0f, null, Modifier.width(120.dp), live = false, locked = true)
                CrewFill(Vessels.forBuddy("mizu"), 0.6f, null, Modifier.width(120.dp), live = false)
            }
        }
    }

    // ---------- Every avatar with a picture ----------

    @Composable
    private fun Gallery() {
        val vessels = GALLERY.map { id -> Vessels.forBuddy(CrewAvatars.byId(id)!!.buddyId) }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            vessels.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { v ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CrewFill(v, 0.7f, null, Modifier.width(115.dp), live = false)
                            Text(v.proName(), color = MizuColors.Text)
                            Text(v.rarityLabel(), color = MizuColors.Muted)
                        }
                    }
                }
            }
            // An avatar without a picture yet: the frosted bust, empty and half full.
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CrewFill(Vessels.forBuddy("mizu"), 0f, null, Modifier.width(115.dp), live = false)
                CrewFill(Vessels.forBuddy("mizu"), 0.5f, null, Modifier.width(115.dp), live = false)
            }
        }
    }

    // ---------- Today's daily fills: every kind, as on Today ----------

    @Composable
    private fun Fills() {
        val fills = listOf(
            DailyFill(FillKind.SWORD), DailyFill(FillKind.AQUARIUM), DailyFill(FillKind.TREE),
            DailyFill(FillKind.CAT), DailyFill(FillKind.DOG), DailyFill(FillKind.BODY),
            DailyFill(FillKind.PICTURE, "red_oni_a"), DailyFill(FillKind.VESSEL, Vessels.all.first().id),
            DailyFill(FillKind.AVATAR, "ronin")
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            fills.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEachIndexed { i, f ->
                        DailyFillArt(f, listOf(0.35f, 0.6f, 0.85f)[i], null, Modifier.width(115.dp))
                    }
                }
            }
        }
    }

    @Test fun fillsLight() = shot("fills_light", dark = false) { Fills() }
    @Test fun fillsDark() = shot("fills_dark", dark = true) { Fills() }

    @Test fun galleryDark() = shot("gallery_dark", dark = true) { Gallery() }
    @Test fun galleryLight() = shot("gallery_light", dark = false) { Gallery() }

    @Test fun levelsDark() = shot("levels_dark", dark = true) { Levels() }
    @Test fun levelsLight() = shot("levels_light", dark = false) { Levels() }

    // ---------- Crew grid, celebration ----------

    /** Ronin's buddy collected, so its tile shows the avatar; the next ones are locked silhouettes. */
    private fun crew(owned: Boolean): AppData {
        val ids = Vessels.all.take(26).map { it.buddyId } + if (owned) listOf("ponpoko", "yuki") else emptyList()
        return focusSample().copy(collected = ids)
    }

    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun crewGridDark() = shot("grid_dark", dark = true) { FocusGoals(crew(owned = true)) }

    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun crewGridLockedLight() = shot("grid_locked_light", dark = false) { FocusGoals(crew(owned = false)) }

    @Test fun celebrateDark() = shot("celebrate_dark", dark = true) {
        ProGoalReachedContent(GoalMoment(Vessels.forBuddy("ponpoko"), 140, 3, RANKS[1], null), {}, {})
    }

    @Test fun celebrateLight() = shot("celebrate_light", dark = false) {
        ProGoalReachedContent(GoalMoment(Vessels.forBuddy("ponpoko"), 140, 3, RANKS[1], null), {}, {})
    }

    private companion object {
        val GALLERY = listOf("ronin", "shadow_oni", "storm_jarl")
    }

    /** The unlock reveal names the avatar that was really collected, after its water rises. */
    @Test
    fun `the unlock reveal names the new avatar`() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MizuTheme(dark = true, focus = true) {
                ProGoalReachedContent(GoalMoment(Vessels.forBuddy("kenji"), 140, 3, RANKS[1], null), {}, {})
            }
        }
        rule.mainClock.advanceTimeBy(2500)
        val name = Vessels.forBuddy("kenji").crew.name
        assertTrue(rule.onAllNodesWithText(name, substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    // ---------- The showroom and its share card ----------

    @Composable
    private fun Showroom() {
        val d = crew(owned = true)
        val collected = CrewAvatars.all.filter { it.buddyId in d.collected }
        val ronin = collected.indexOfFirst { it.id == "ronin" }.coerceAtLeast(0)
        ShowroomContent(d.copy(crewDays = mapOf("ronin" to 9)), collected, ronin, {}, {}) { page -> page(collected[ronin]) }
    }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun showroomDark() = shot("showroom_dark", dark = true) { Showroom() }
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun showroomLight() = shot("showroom_light", dark = false) { Showroom() }

    @Test
    fun shareCard() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val bitmap = CrewCard.render(app, CrewAvatars.byId("ronin")!!, "Samurai · Epic", "12-day streak")
        assertTrue(bitmap.width == CrewCard.WIDTH && bitmap.height == CrewCard.HEIGHT)
        val file = java.io.File("build/screens/crew_share_card.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
