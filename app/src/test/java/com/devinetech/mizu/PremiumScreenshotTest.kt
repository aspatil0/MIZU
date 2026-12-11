package com.devinetech.mizu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.dropState
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.drops.DropImages
import com.devinetech.mizu.ui.focus.FocusGoals
import com.devinetech.mizu.ui.focus.FocusInsights
import com.devinetech.mizu.ui.screens.LegendsWaitingContent
import com.devinetech.mizu.ui.screens.PremiumScreen
import com.devinetech.mizu.ui.screens.PremiumWelcomeContent
import com.devinetech.mizu.ui.screens.PromoCodeScreen
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Free and Premium: the "Hayate is waiting" card, the Premium page, the promo code page, "Welcome,
 * Legend.", a free user's Crew (avatar 21 locked with "Premium") and Stats. PNGs go to
 * build/screens/premium_*.png. Prices here are made up for the picture only: the app shows only
 * Google Play's.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class PremiumScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun preload() {
        val app = RuntimeEnvironment.getApplication()
        DropLegends.all.forEach { DropImages.loadNow(app, it, small = true) }
    }

    private fun shot(name: String, dark: Boolean = false, focus: Boolean = true, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MizuTheme(dark = dark, focus = focus) {
                Surface(Modifier.fillMaxSize().mizuBackdrop(), color = Color.Transparent, contentColor = MizuColors.Text, content = content)
            }
        }
        rule.mainClock.advanceTimeBy(2000)
        rule.onRoot().captureRoboImage("build/screens/premium_$name.png")
    }

    // ---------- The free 20, then "Premium" ----------

    @Test
    fun freeCrewLimit() {
        val d = dropSample(22, 0.4f, premium = Premium.NONE)
        val s = d.dropState()
        assertEquals(20, s.unlocked)
        assertTrue(s.needsPremium(DropLegends.all[20]))
        assertEquals("hayate", s.nextPremium?.id)
    }

    @Test @Config(qualifiers = "w411dp-h3200dp-xhdpi")
    fun crewFreeLight() = shot("crew_free_light") {
        Box(Modifier.statusBarsPadding()) { FocusGoals(dropSample(22, 0.4f, premium = Premium.NONE)) }
    }

    @Test @Config(qualifiers = "w411dp-h3200dp-xhdpi")
    fun crewFreeDark() = shot("crew_free_dark", dark = true) {
        Box(Modifier.statusBarsPadding()) { FocusGoals(dropSample(22, 0.4f, dark = true, premium = Premium.NONE)) }
    }

    @Test
    fun legendsCardLight() = shot("legends_card_light") {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            LegendsWaitingContent(DropLegends.all[20], "₹499.00", {}, {})
        }
    }

    @Test
    fun legendsCardDark() = shot("legends_card_dark", dark = true) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            LegendsWaitingContent(DropLegends.all[20], null, {}, {})
        }
    }

    // ---------- Premium and purchases, both styles ----------

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun premiumFreePro() = shot("page_free_pro") {
        PremiumScreen(Premium.NONE, usesCodes = false, onCode = {}, onPlans = {}, onBack = {})
    }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun premiumFreePlayful() = shot("page_free_playful", focus = false) {
        PremiumScreen(Premium.NONE, usesCodes = false, onCode = {}, onPlans = {}, onBack = {})
    }

    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun premiumLifetimeDark() = shot("page_lifetime_dark", dark = true) {
        PremiumScreen(Premium.LEGEND, usesCodes = false, onCode = {}, onPlans = {}, onBack = {})
    }

    @Test
    fun promoPro() = shot("promo_pro") { PromoCodeScreen(onBack = {}, startCode = "mizu legend 26") }

    @Test
    fun promoPlayfulDark() = shot("promo_playful_dark", dark = true, focus = false) { PromoCodeScreen(onBack = {}) }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun welcome() = shot("welcome_light") { PremiumWelcomeContent {} }

    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun welcomeDark() = shot("welcome_dark", dark = true) { PremiumWelcomeContent {} }

    // ---------- Stats: Month without Premium ----------

    @Test
    fun statsMonthFree() = shot("stats_month_free") {
        Box(Modifier.statusBarsPadding()) { FocusInsights(dropSample(12, 0.5f, premium = Premium.NONE), startRange = 2, onPro = {}) }
    }
}
