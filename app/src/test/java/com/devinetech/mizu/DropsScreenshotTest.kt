package com.devinetech.mizu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.Drops
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.dropState
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.drops.DropCard
import com.devinetech.mizu.ui.drops.DropImages
import com.devinetech.mizu.ui.drops.DropShowroomContent
import com.devinetech.mizu.ui.drops.DropUnlockContent
import com.devinetech.mizu.ui.drops.LegendDrop
import com.devinetech.mizu.ui.focus.FocusGoals
import com.devinetech.mizu.ui.focus.FocusHome
import com.devinetech.mizu.ui.screens.HomeActions
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A Pro user who has unlocked [unlocked] legends, one a day up to yesterday, with today [level] of
 * the way there (1 reaches today's goal, which unlocks the next).
 */
fun dropSample(unlocked: Int, level: Float, dark: Boolean = false, premium: Premium = Premium.PRO): AppData {
    val d = AppData(
        profile = sampleProfile, premium = premium, style = AppStyle.FOCUS,
        appTheme = if (dark) com.devinetech.mizu.data.AppTheme.DARK else com.devinetech.mizu.data.AppTheme.LIGHT
    ).withToday()
    val today = d.todayLog()!!
    val goal = today.waterGoalMl
    val zone = ZoneId.systemDefault()
    var id = 1L
    fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    val first = d.today().minusDays(unlocked.toLong())
    val past = (0 until unlocked).associate { i ->
        val date = first.plusDays(i.toLong())
        date.toString() to today.copy(date = date.toString(), water = listOf(WaterEntry(id++, at(date, 9), "water", goal, goal)), goalReachedAt = at(date, 20))
    }
    val ml = (goal * level).toInt()
    val now = today.copy(
        water = if (ml > 0) listOf(WaterEntry(id++, at(d.today(), 9), "water", ml, ml)) else emptyList(),
        goalReachedAt = if (level >= 1f) at(d.today(), 13) else null
    )
    return d.copy(
        days = past + (d.todayKey() to now),
        drops = Drops(startAt = at(first, 6), celebrated = unlocked + if (level >= 1f) 1 else 0)
    )
}

/** Drop Legends' screens and effects, light and dark. The PNGs go to build/screens/drops_*.png. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class DropsScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Every picture in the cache first, so the screens are drawn with them (they load off the main thread). */
    @Before
    fun preload() {
        val app = RuntimeEnvironment.getApplication()
        DropLegends.all.forEach { DropImages.loadNow(app, it, small = true); DropImages.loadNow(app, it, small = false) }
    }

    private fun shot(name: String, dark: Boolean, millis: Long = 2500, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false // the water moves forever
        rule.setContent {
            MizuTheme(dark = dark, focus = true) {
                Surface(Modifier.fillMaxSize().mizuBackdrop(), color = Color.Transparent, contentColor = MizuColors.Text, content = content)
            }
        }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screens/drops_$name.png")
    }

    // ---------- Today at 0, 50 and 100 % ----------

    @Composable
    private fun Today(d: AppData) = Box(Modifier.statusBarsPadding()) { FocusHome(d, d.todayLog()!!, HomeActions()) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun today0Light() = shot("today_0_light", dark = false) { Today(dropSample(11, 0f)) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun today50Light() = shot("today_50_light", dark = false) { Today(dropSample(11, 0.5f)) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun today100Light() = shot("today_100_light", dark = false) { Today(dropSample(11, 1f)) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun today0Dark() = shot("today_0_dark", dark = true) { Today(dropSample(11, 0f, dark = true)) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun today50Dark() = shot("today_50_dark", dark = true) { Today(dropSample(11, 0.5f, dark = true)) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun today100Dark() = shot("today_100_dark", dark = true) { Today(dropSample(11, 1f, dark = true)) }

    /** The drop on its own as it fills, and one without a picture yet (Ronin). */
    @Test
    fun fillSteps() = shot("fill_steps", dark = true) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                    LegendDrop(DropLegends.byId("kaizen")!!, level, description = null, modifier = Modifier.width(70.dp), live = false)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0f, 0.5f, 1f).forEach { level ->
                    LegendDrop(DropLegends.byId("ronin")!!, level, description = null, modifier = Modifier.width(110.dp), live = false)
                }
                LegendDrop(DropLegends.byId("renge")!!, 1f, description = null, modifier = Modifier.width(110.dp), live = false)
            }
        }
    }

    // ---------- Each rarity's unlock ----------

    private fun unlock(name: String, id: String, at: Float, dark: Boolean = true) =
        shot("unlock_$name", dark = dark, millis = 600) {
            DropUnlockContent(DropLegends.byId(id)!!, {}, {}, {}, freezeAt = at)
        }

    @Test fun unlockCommon() = unlock("common", "kaizen", 0.5f)
    @Test fun unlockRare() = unlock("rare", "mizuki", 0.5f)
    @Test fun unlockAdvanced() = unlock("advanced", "akuma", 0.6f)
    @Test fun unlockEliteCracks() = unlock("elite_cracks", "seiryu", 0.38f)
    @Test fun unlockEliteHealed() = unlock("elite", "seiryu", 0.62f)
    @Test fun unlockLegendaryShatter() = unlock("legendary_shatter", "raiken", 0.46f)
    @Test fun unlockLegendaryFrame() = unlock("legendary_frame", "raiken", 0.95f)
    @Test fun unlockMythicSpiral() = unlock("mythic_spiral", "renge", 0.3f)
    @Test fun unlockMythicPortrait() = unlock("mythic_portrait", "renge", 0.95f)
    @Test fun unlockCardLight() = unlock("card_light", "orion", 1f, dark = false)

    // ---------- Crew and the showroom ----------

    @Test @Config(qualifiers = "w411dp-h3200dp-xhdpi")
    fun crewLight() = shot("crew_light", dark = false) { Box(Modifier.statusBarsPadding()) { FocusGoals(dropSample(17, 0.4f)) } }

    @Test @Config(qualifiers = "w411dp-h3200dp-xhdpi")
    fun crewDark() = shot("crew_dark", dark = true) { Box(Modifier.statusBarsPadding()) { FocusGoals(dropSample(17, 0.4f, dark = true)) } }

    @Test @Config(qualifiers = "w411dp-h3200dp-xhdpi")
    fun crewAllAscended() = shot("crew_all_dark", dark = true) { Box(Modifier.statusBarsPadding()) { FocusGoals(dropSample(64, 0.4f, dark = true)) } }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun showroomLight() {
        val d = dropSample(17, 0.4f)
        shot("showroom_light", dark = false) { DropShowroomContent(d, d.dropState(), DropLegends.byId("auron")!!, {}, {}, {}) }
    }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun showroomDark() {
        val d = dropSample(17, 0.4f, dark = true)
        shot("showroom_dark", dark = true) { DropShowroomContent(d, d.dropState(), DropLegends.byId("nepta")!!, {}, {}, {}) }
    }

    /** Every legend unlocked, light: all six rarities down to the Mythic row. */
    @Test @Config(qualifiers = "w411dp-h6000dp-xhdpi")
    fun crewAllLight() = shot("crew_all_light", dark = false) { Box(Modifier.statusBarsPadding()) { FocusGoals(dropSample(60, 0.4f)) } }

    /** A brand-new user's Today: Ronin's first-day push-in under the moon, caught half-way. */
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun roninFirstDay() = shot("today_ronin_first_day", dark = true, millis = 1300) { Today(dropSample(0, 0.2f, dark = true)) }

    // ---------- Coins ----------

    @Test
    fun coinToasts() = shot("coin_toasts", dark = false) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            com.devinetech.mizu.ui.mori.CoinToast("+1 coin · Goal reached")
            com.devinetech.mizu.ui.mori.CoinToast("+5 coins · A tree grew")
            com.devinetech.mizu.ui.mori.CoinToast("You earned 42 coins from your past goal days")
        }
    }

    @Test @Config(qualifiers = "w411dp-h1600dp-xhdpi")
    fun coinHistoryLight() = shot("coin_history_light", dark = false) {
        com.devinetech.mizu.ui.coins.CoinHistoryScreen(coinSample(), onBack = {})
    }

    @Test @Config(qualifiers = "w411dp-h1600dp-xhdpi")
    fun coinHistoryDark() = shot("coin_history_dark", dark = true) {
        com.devinetech.mizu.ui.coins.CoinHistoryScreen(coinSample(), onBack = {})
    }

    /** 20 goal days and today's: 21 goal coins, the first 7 full trees, and banyan and pine bought. */
    private fun coinSample(): AppData {
        val d = dropSample(20, 1f)
        val zone = ZoneId.systemDefault()
        fun at(daysAgo: Long, hour: Int) = d.today().minusDays(daysAgo).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
        return d.copy(
            mori = d.mori.copy(
                bought = listOf(
                    com.devinetech.mizu.data.MoriBuy(com.devinetech.mizu.data.MoriSpecies.BANYAN.item, at(4, 21), com.devinetech.mizu.data.MoriSpecies.BANYAN.price),
                    com.devinetech.mizu.data.MoriBuy(com.devinetech.mizu.data.MoriSpecies.PINE.item, at(1, 21), com.devinetech.mizu.data.MoriSpecies.PINE.price)
                )
            )
        )
    }

    @Test
    fun shareCard() {
        val app = RuntimeEnvironment.getApplication()
        val bitmap = DropCard.render(app, DropLegends.byId("yukihime")!!, "Elite · Day 39 of 60", "Unlocked on 9 Dec 2026", null)
        assertEquals(DropCard.WIDTH, bitmap.width)
        assertEquals(DropCard.HEIGHT, bitmap.height)
        val file = java.io.File("build/screens/drops_share_card.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
