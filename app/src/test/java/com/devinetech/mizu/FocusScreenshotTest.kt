package com.devinetech.mizu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.focus.FocusHome
import com.devinetech.mizu.ui.focus.FocusInsights
import com.devinetech.mizu.ui.screens.HomeActions
import java.time.LocalDate
import java.time.ZoneId
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.MizuTheme
import com.devinetech.mizu.ui.theme.focusNumber
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * A Focus user with six weeks of history: most days reached, a lighter weekend, a missed day now
 * and then, and today [level] of the way there. Drinks are spread through the day.
 */
fun focusSample(level: Float = 0.62f, history: Boolean = true): AppData {
    var d = AppData(
        profile = sampleProfile, premium = Premium.PRO, style = AppStyle.FOCUS,
        collected = listOf("mizu", "botto"), appTheme = AppTheme.DARK
    ).withToday()
    val today = d.todayLog()!!
    val goal = today.waterGoalMl
    val zone = ZoneId.systemDefault()
    var id = 1L
    fun at(date: LocalDate, hour: Int, minute: Int = 15) = date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
    fun drinks(date: LocalDate, total: Int, hours: List<Int>) =
        if (total <= 0) emptyList() else hours.map { h -> WaterEntry(id++, at(date, h), "water", total / hours.size, total / hours.size) }
    fun meals(date: LocalDate, n: Int) = MealType.entries.take(n).mapIndexed { i, t ->
        MealEntry(id++, at(date, 8 + i * 5, 30), t, "Dal (1 bowl)", 180, 9)
    }

    val start = d.today()
    val past = if (!history) emptyMap() else (1L..45L).associate { back ->
        val date = start.minusDays(back)
        val share = when {
            back % 9 == 0L -> 0f
            back % 6 == 0L -> 0.45f
            date.dayOfWeek.value >= 6 -> 0.8f
            else -> 1.05f
        }
        val total = (goal * share).toInt()
        date.toString() to today.copy(
            date = date.toString(),
            water = drinks(date, total, listOf(7, 9, 11, 13, 15, 17, 20)),
            meals = if (total > 0) meals(date, 3) else emptyList(),
            goalReachedAt = if (share >= 1f) at(date, 20, 20) else null
        )
    }
    val now = today.copy(
        water = drinks(start, (goal * level).toInt(), listOf(7, 9, 11, 13)),
        meals = meals(start, 2),
        goalReachedAt = if (level >= 1f) at(start, 13, 20) else null
    )
    return d.copy(days = past + (d.todayKey() to now))
}

/**
 * The Focus style's screens, in dark and light, and with large text. The PNGs go to
 * build/screens/focus_*.png with the others.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class FocusScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Runs the animations for [millis], then saves build/screens/focus_[name].png. */
    private fun shot(name: String, dark: Boolean, millis: Long = 2500, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false // the water animates forever
        rule.setContent {
            MizuTheme(dark = dark, focus = true) {
                Surface(
                    Modifier.fillMaxSize().mizuBackdrop(),
                    color = Color.Transparent, contentColor = MizuColors.Text, content = content
                )
            }
        }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screens/focus_$name.png")
    }

    /** Twice the usual text size, for the large-text checks. */
    private fun largeText() = RuntimeEnvironment.setFontScale(2f)

    // ---------- The design system ----------

    @Composable
    private fun Specimen() {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("2,500 ml", style = focusNumber(44))
            Text("Hydration. Discipline. Streaks.", style = MaterialTheme.typography.titleLarge)
            Text("Secondary text for details and labels.", color = MizuColors.Muted)
            Text("Link and accent text", color = MizuColors.Link)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MizuColors.Bg, MizuColors.Card, MizuColors.CardHi, MizuColors.Line, MizuColors.Accent,
                    MizuColors.Accent2, MizuColors.Success, MizuColors.AmberText, MizuColors.Red
                ).forEach { c ->
                    Box(Modifier.size(32.dp).background(c, MizuShapes.Small).border(1.dp, MizuColors.Line, MizuShapes.Small))
                }
            }
            MizuCard {
                Text("A card: 16 dp corners, a 1 dp border, no shadow.")
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SYMBOLS.forEach { Icon(painterResource(it), null, tint = MizuColors.Text, modifier = Modifier.size(24.dp)) }
                }
            }
            Text("Success", color = MizuColors.Success, fontSize = 15.sp)
            Text("Warning", color = MizuColors.AmberText, fontSize = 15.sp)
            Text("Error", color = MizuColors.Red, fontSize = 15.sp)
        }
    }

    @Test fun specimenDark() = shot("specimen_dark", dark = true) { Specimen() }
    @Test fun specimenLight() = shot("specimen_light", dark = false) { Specimen() }
    @Test fun specimenLargeText() {
        largeText()
        shot("specimen_large_text", dark = true) { Specimen() }
    }

    // ---------- Home and Insights ----------

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun homeDark() = shot("home_dark", dark = true, millis = 4000) { Home(focusSample()) }
    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun homeLight() = shot("home_light", dark = false, millis = 4000) { Home(focusSample()) }
    @Test fun homeFirstDay() = shot("home_first_day", dark = true, millis = 4000) { Home(focusSample(level = 0f, history = false)) }
    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun homeDone() = shot("home_done", dark = true, millis = 4000) { Home(focusSample(level = 1.05f)) }
    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun homeLargeText() {
        largeText()
        shot("home_large_text", dark = true, millis = 4000) { Home(focusSample()) }
    }

    @Composable
    private fun Home(d: AppData) = FocusHome(d, d.todayLog()!!, HomeActions())

    @Test @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    fun insightsDark() = shot("insights_dark", dark = true) { FocusInsights(focusSample()) {} }
    @Test @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    fun insightsLight() = shot("insights_light", dark = false) { FocusInsights(focusSample()) {} }
    @Test @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    fun insightsFree() = shot("insights_free", dark = true) { FocusInsights(focusSample().copy(premium = Premium.NONE)) {} }
    @Test @Config(qualifiers = "w411dp-h3800dp-xhdpi")
    fun insightsLargeText() {
        largeText()
        shot("insights_large_text", dark = true) { FocusInsights(focusSample()) {} }
    }

    private companion object {
        val SYMBOLS = listOf(
            R.drawable.sym_home, R.drawable.sym_insights, R.drawable.sym_goals, R.drawable.sym_profile,
            R.drawable.sym_flame, R.drawable.sym_drop, R.drawable.sym_meals, R.drawable.sym_bell
        )
    }
}
