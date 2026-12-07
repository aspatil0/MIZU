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
import com.devinetech.mizu.ui.components.MizuCard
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

    private companion object {
        val SYMBOLS = listOf(
            R.drawable.sym_home, R.drawable.sym_insights, R.drawable.sym_goals, R.drawable.sym_profile,
            R.drawable.sym_flame, R.drawable.sym_drop, R.drawable.sym_meals, R.drawable.sym_bell
        )
    }
}
