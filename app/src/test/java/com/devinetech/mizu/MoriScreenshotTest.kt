package com.devinetech.mizu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.FULL_GOAL_DAYS
import com.devinetech.mizu.data.Mori
import com.devinetech.mizu.data.MoriBuy
import com.devinetech.mizu.data.MoriChoice
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriPlot
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.MoriStage
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.plotMoment
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.focus.FocusHome
import com.devinetech.mizu.ui.mori.MoriCard
import com.devinetech.mizu.ui.mori.MoriMomentContent
import com.devinetech.mizu.ui.mori.MoriScene
import com.devinetech.mizu.ui.mori.MoriScreen
import com.devinetech.mizu.ui.mori.MoriShopActions
import com.devinetech.mizu.ui.mori.MoriShopScreen
import com.devinetech.mizu.ui.mori.samplePlot
import com.devinetech.mizu.ui.screens.HomeActions
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A Pro user with [goalDays] goal days in a row, ending yesterday (or the day before, if
 * [thirsty]), and today [level] of the way there. Mori started on the first of them, and trees were
 * bought as the coins came in: banyan, then pine, then maple.
 */
fun moriSample(goalDays: Int, level: Float = 0.6f, thirsty: Boolean = false, dark: Boolean = false): AppData {
    val d = AppData(
        profile = sampleProfile, premium = Premium.PRO, style = AppStyle.FOCUS,
        appTheme = if (dark) com.devinetech.mizu.data.AppTheme.DARK else com.devinetech.mizu.data.AppTheme.LIGHT
    ).withToday()
    val today = d.todayLog()!!
    val goal = today.waterGoalMl
    val zone = ZoneId.systemDefault()
    var id = 1L
    fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    val last = d.today().minusDays(if (thirsty) 2 else 1)
    val dates = (goalDays - 1 downTo 0).map { last.minusDays(it.toLong()) }
    val past = dates.associate { date ->
        date.toString() to today.copy(
            date = date.toString(), water = listOf(WaterEntry(id++, at(date, 9), "water", goal, goal)), goalReachedAt = at(date, 20)
        )
    }
    val now = today.copy(
        water = if (level > 0f) listOf(WaterEntry(id++, at(d.today(), 9), "water", (goal * level).toInt(), (goal * level).toInt())) else emptyList(),
        goalReachedAt = if (level >= 1f) at(d.today(), 13) else null
    )
    // Each tree bought the evening its coins were there: (goal day, tree).
    val buys = listOf(17 to MoriSpecies.BANYAN, 21 to MoriSpecies.PINE, 26 to MoriSpecies.MAPLE).filter { it.first < goalDays }
    val start = dates.firstOrNull() ?: d.today()
    return d.copy(
        days = past + (d.todayKey() to now),
        mori = Mori(
            startDay = start.toString(),
            bought = buys.map { (i, s) -> MoriBuy(s.item, at(dates[i], 22), s.price) },
            choices = buys.map { (i, s) -> MoriChoice(at(dates[i], 22) + 1, species = s.id) }
        )
    )
}

/** [d] after buying [lands] the evening before today, in that order (the last is the Home land). */
fun withLands(d: AppData, vararg lands: MoriLand): AppData {
    val zone = ZoneId.systemDefault()
    val evening = d.today().minusDays(1).atTime(22, 0).atZone(zone).toInstant().toEpochMilli()
    return d.copy(mori = d.mori.copy(bought = d.mori.bought + lands.mapIndexed { i, land -> MoriBuy(land.item, evening + i, land.price) }))
}

/** Mori's screens and art, light and dark. The PNGs go to build/screens/mori_*.png. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class MoriScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Runs the animations for [millis] (the leaves sway forever), then saves build/screens/mori_[name].png. */
    private fun shot(name: String, dark: Boolean, millis: Long = 2500, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MizuTheme(dark = dark, focus = true) {
                Surface(Modifier.fillMaxSize().mizuBackdrop(), color = Color.Transparent, contentColor = MizuColors.Text, content = content)
            }
        }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screens/mori_$name.png")
    }

    @Composable
    private fun Forest(d: AppData, startPlant: String? = null, startPlot: MoriLand? = null) =
        androidx.compose.foundation.layout.Box(Modifier.statusBarsPadding()) { MoriScreen(d, startPlot = startPlot, startPlant = startPlant) }

    // ---------- One forest, many lands: the same 11 plants on Home Meadow and River Bank ----------

    private fun eleven(dark: Boolean = false) = withLands(moriSample(11, level = 0.6f, dark = dark), MoriLand.RIVER)

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun elevenHomeMeadow() = shot("eleven_home_meadow_light", dark = false) { Forest(eleven(), startPlot = MoriLand.HOME) }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun elevenRiverBank() = shot("eleven_river_bank_light", dark = false) { Forest(eleven(), startPlot = MoriLand.RIVER) }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun elevenRiverBankDark() = shot("eleven_river_bank_dark", dark = true) { Forest(eleven(dark = true), startPlot = MoriLand.RIVER) }

    @Test
    fun elevenSamePlants() {
        val f = eleven().forest()
        assertEquals(11, f.plot(MoriLand.HOME)!!.plants.size)
        assertEquals(f.plot(MoriLand.HOME)!!.plants, f.plot(MoriLand.RIVER)!!.plants)
    }

    /** Every land, each showing the same forest ([d]'s), with its name. */
    @Composable
    private fun SameForest(d: AppData) = Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val f = d.forest()
        f.plots.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { plot -> Labelled(stringResource(plot.land.nameRes), plot, Modifier.weight(1f)) }
            }
        }
    }

    private fun allLands(goalDays: Int, dark: Boolean = false) =
        withLands(moriSample(goalDays, dark = dark), MoriLand.RIVER, MoriLand.VALLEY, MoriLand.GARDEN, MoriLand.OASIS, MoriLand.SNOW)

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun sameForestLight() = shot("lands_same_forest_light", dark = false) { SameForest(allLands(11)) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun sameForestDark() = shot("lands_same_forest_dark", dark = true) { SameForest(allLands(11, dark = true)) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun sameForestGrown() = shot("lands_same_forest_grown_light", dark = false) { SameForest(allLands(44)) }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun grownTo70() = shot("grown_70_light", dark = false) { Forest(withLands(moriSample(60, level = 0.8f), MoriLand.OASIS)) }

    // ---------- The plot as it grows ----------

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun emptyLight() = shot("empty_light", dark = false) { Forest(moriSample(0, level = 0.2f)) }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun emptyDark() = shot("empty_dark", dark = true) { Forest(moriSample(0, level = 0.2f, dark = true)) }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun dayTwoLight() = shot("day2_light", dark = false) { Forest(moriSample(2, level = 0.4f)) }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun dayTwoDark() = shot("day2_dark", dark = true) { Forest(moriSample(2, level = 0.4f, dark = true)) }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun halfLight() = shot("half_light", dark = false) { Forest(moriSample(22)) }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun halfDark() = shot("half_dark", dark = true) { Forest(moriSample(22, dark = true)) }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun fullLight() = shot("full_light", dark = false) { Forest(moriSample(44, level = 0.75f)) }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun fullDark() = shot("full_dark", dark = true) { Forest(moriSample(44, level = 0.75f, dark = true)) }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun fullGoalReached() = shot("full_goal_light", dark = false) { Forest(moriSample(44, level = 1f)) }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun thirstyLight() = shot("thirsty_light", dark = false) { Forest(moriSample(12, level = 0.3f, thirsty = true)) }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun plantCard() {
        val d = moriSample(22)
        val sapling = d.forest().plants.first { it.stage == MoriStage.SAPLING }
        shot("plant_card_light", dark = false) { Forest(d, startPlant = sapling.id) }
    }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun largeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        shot("half_large_text", dark = false) { Forest(moriSample(22)) }
    }

    // ---------- The Grove shop ----------

    @Test @Config(qualifiers = "w411dp-h2200dp-xhdpi")
    fun shopLight() = shot("shop_light", dark = false) {
        androidx.compose.foundation.layout.Box { MoriShopScreen(moriSample(44), MoriShopActions()) }
    }

    @Test @Config(qualifiers = "w411dp-h2200dp-xhdpi")
    fun shopDark() = shot("shop_dark", dark = true) {
        androidx.compose.foundation.layout.Box { MoriShopScreen(moriSample(44, dark = true), MoriShopActions()) }
    }

    // ---------- Today's card, the milestone, and the share card ----------

    @Test @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    fun todayCard() = shot("today_light", dark = false, millis = 4000) {
        val d = moriSample(22)
        FocusHome(d, d.todayLog()!!, HomeActions())
    }

    @Test
    fun momentLight() = shot("moment_light", dark = false) { MoriMomentContent(moriSample(44), plotMoment(MoriLand.HOME)) {} }

    @Test
    fun momentDark() = shot("moment_dark", dark = true) { MoriMomentContent(moriSample(44, dark = true), "trees_10") {} }

    private fun saveCard(name: String, bitmap: android.graphics.Bitmap) {
        assertEquals(MoriCard.WIDTH, bitmap.width)
        assertEquals(MoriCard.HEIGHT, bitmap.height)
        val file = java.io.File("build/screens/mori_$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun shareCard() {
        // The Home land (River Bank, bought last) with the same 11 plants.
        val f = eleven().forest()
        assertEquals(MoriLand.RIVER, f.home)
        saveCard(
            "share_card",
            MoriCard.render(RuntimeEnvironment.getApplication(), f.homePlot, 0.6f, "River Bank", "My forest · 11 plants", "0 full trees · 11 growing", "11-day streak")
        )
    }

    @Test
    fun shareCardTrees() {
        val f = withLands(moriSample(44, level = 0.75f), MoriLand.GARDEN).forest()
        saveCard(
            "share_card_trees",
            MoriCard.render(
                RuntimeEnvironment.getApplication(), f.homePlot, 0.75f, "Sakura Garden",
                "My forest · ${f.plants.size} plants", "${f.trees} full trees · ${f.growing} growing", "44-day streak"
            )
        )
    }

    // ---------- The art on its own: every land, species and stage ----------

    @Composable
    private fun Labelled(label: String, plot: MoriPlot, modifier: Modifier) = Column(modifier) {
        MoriScene(plot, thirsty = false, level = 0.8f, description = "", modifier = Modifier.fillMaxWidth().aspectRatio(1f), interactive = false)
        Text(label, fontSize = 12.sp, color = MizuColors.Text)
    }

    @Composable
    private fun Lands() = Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MoriLand.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { land -> Labelled(stringResource(land.nameRes), samplePlot(land, trees = 16), Modifier.weight(1f)) }
            }
        }
    }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun landsLight() = shot("lands_light", dark = false) { Lands() }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun landsDark() = shot("lands_dark", dark = true) { Lands() }

    /** Five stages (rows: sprout to full tree) of all six species (columns). */
    private fun stagesPlot(): MoriPlot {
        val day = LocalDate.of(2026, 1, 1)
        val grown = listOf(3, 6, 10, 13, FULL_GOAL_DAYS)
        val plants = grown.flatMapIndexed { row, g ->
            MoriSpecies.entries.mapIndexed { col, s ->
                MoriPlant("stage_${row}_$col", s, (row + 1) * 10 + col + 2, day, 1, g, if (g >= FULL_GOAL_DAYS) day else null)
            }
        }
        return MoriPlot(MoriLand.HOME, null, plants, capacity = 30)
    }

    @Test
    fun stagesLight() = shot("stages_light", dark = false) {
        MoriScene(stagesPlot(), thirsty = false, level = 0f, description = "", modifier = Modifier.fillMaxSize(), interactive = false)
    }

    @Test
    fun stagesThirsty() = shot("stages_thirsty_light", dark = false) {
        MoriScene(stagesPlot(), thirsty = true, level = 0f, description = "", modifier = Modifier.fillMaxSize(), interactive = false)
    }

    @Test
    fun gardenDark() = shot("garden_dark", dark = true) {
        MoriScene(
            samplePlot(MoriLand.GARDEN, trees = 30) { MoriSpecies.entries[it % MoriSpecies.entries.size] }, thirsty = false, level = 1f,
            description = "", modifier = Modifier.fillMaxSize(), interactive = false
        )
    }
}
