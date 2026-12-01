package com.devinetech.mizu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.LocalGoldenSkins
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.BottomBar
import com.devinetech.mizu.ui.components.BottomTab
import com.devinetech.mizu.ui.components.TodaySkeleton
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.screens.CardReveal
import com.devinetech.mizu.ui.screens.CodeEntryContent
import com.devinetech.mizu.ui.screens.CrewScreen
import com.devinetech.mizu.ui.screens.HistoryScreen
import com.devinetech.mizu.ui.screens.LeaderboardScreen
import com.devinetech.mizu.ui.screens.LegendaryReveal
import com.devinetech.mizu.ui.screens.OnboardingScreen
import com.devinetech.mizu.ui.screens.PaywallContent
import com.devinetech.mizu.ui.screens.PremiumCelebration
import com.devinetech.mizu.ui.screens.PremiumScreen
import com.devinetech.mizu.ui.screens.RanksScreen
import com.devinetech.mizu.ui.screens.ReminderIntroContent
import com.devinetech.mizu.ui.screens.RemindersScreen
import com.devinetech.mizu.ui.screens.SettingsScreen
import com.devinetech.mizu.ui.screens.SplashOverlay
import com.devinetech.mizu.ui.screens.TodayScreen
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Renders every screen. A crash or an unreadable drawable fails the build, and the PNGs
 * are attached to the GitHub release so the UI can be reviewed without Android Studio.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val vm by lazy { MizuViewModel(ApplicationProvider.getApplicationContext()) }

    /** Runs the animations for [millis], then saves build/screens/[name].png. */
    private fun shot(name: String, millis: Long = 2500, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false // some screens animate forever
        rule.setContent {
            MizuTheme {
                Surface(
                    Modifier.fillMaxSize().mizuBackdrop(),
                    color = Color.Transparent, contentColor = MizuColors.Text, content = content
                )
            }
        }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    private fun today(level: Float, name: String = "today_${(level * 100).toInt()}") {
        val d = sampleData(level)
        shot(name) { TodayScreen(d, d.todayLog()!!, vm, onSettings = {}) }
    }

    @Test fun todayEmpty() = today(0f)
    @Test fun todayHalf() = today(0.55f)
    @Test fun todayFull() = today(1f)
    @Test fun todayExtra() = today(1.17f)

    @Test fun treeSprout() = themed("tree_5", FillTheme.TREE, 0.05f)
    @Test fun treeHalf() = themed("tree_50", FillTheme.TREE, 0.5f)
    @Test fun treeLeafy() = themed("tree_80", FillTheme.TREE, 0.8f)
    @Test fun treeFull() = themed("tree_100", FillTheme.TREE, 1f)
    @Test fun body() = themed("body_60", FillTheme.BODY, 0.6f)

    private fun themed(name: String, theme: FillTheme, level: Float) {
        val d = sampleData(level).copy(fillTheme = theme)
        shot(name, 4000) { TodayScreen(d, d.todayLog()!!, vm, onSettings = {}) }
    }

    @Test fun reminderIntro() =
        shot("reminder_intro") { ReminderIntroContent(Buddies.byId("rexi"), {}, {}) }
    @Test fun reminders() = shot("reminders") {
        RemindersScreen(
            ReminderSettings(enabled = true, intervalMin = 45, quietDays = listOf(7), endMin = 18 * 60),
            Buddies.byId("rexi"), plan = Premium.PRO, onPro = {}, onChange = {}, onTest = {}, onBack = {}
        )
    }

    @Test fun splash() = shot("splash", 1500) { SplashOverlay {} }
    @Test fun loading() = shot("loading", 700) { TodaySkeleton() }
    @Test fun bottomBar() = shot("bottom_bar") {
        BottomBar(
            listOf("Today", "Crew", "Ranks", "Dojo", "History").map { BottomTab(it, Icons.Filled.Star) },
            selected = 2, onSelect = {}
        )
    }
    @Test fun historyEmpty() = shot("history_empty") { HistoryScreen(AppData(profile = sampleProfile).withToday()) }
    @Test fun dojo() = shot("dojo") { LeaderboardScreen(sampleData(1f)) }

    // Large text on a small phone: nothing may be cut off.
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallPhoneLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        today(0.7f, "small_large_text")
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallPhoneLargeTextRanks() {
        RuntimeEnvironment.setFontScale(1.3f)
        shot("small_large_text_ranks") { RanksScreen(sampleData(1f), {}) }
    }

    private val freeUser get() = sampleData(0.4f).copy(premium = Premium.NONE)

    @Test fun ranksFree() = shot("ranks_free") { RanksScreen(freeUser, {}) }
    @Test fun settingsFree() = shot("settings_free") { SettingsScreen(freeUser, vm, onBack = {}, onPro = {}, onCode = {}) }
    @Test fun crewFree() = shot("crew_free_detail") { CrewScreen(freeUser, {}, initialDetailId = "blaze") }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun paywall() = shot("paywall") {
        PaywallContent(
            current = Premium.STARTER, usesCodes = true, isKid = true, message = null,
            onBuy = {}, onCode = {}, onClose = {}
        )
    }

    private fun code(name: String, result: RedeemResult?, failures: Int = 0, waitMs: Long = 0) =
        shot(name) { CodeEntryContent(result, failures, waitMs, enabled = true, onCode = {}, onClose = {}) }

    @Test fun codeEmpty() = code("code_empty", null)
    @Test fun codeInvalid() = code("code_invalid", RedeemResult.Invalid(3), failures = 2)
    @Test fun codeLocked() = code("code_locked", RedeemResult.Locked(42_000), failures = 5, waitMs = 42_000)
    @Test fun codeCelebration() = shot("code_celebration", 1500) { PremiumCelebration(Premium.LEGEND) {} }

    @Test fun premiumFree() = shot("premium_free") {
        PremiumScreen(Premium.NONE, usesCodes = true, onCode = {}, onPlans = {}, onBack = {})
    }
    @Test fun premiumPro() = shot("premium_pro") {
        PremiumScreen(Premium.PRO, usesCodes = true, onCode = {}, onPlans = {}, onBack = {})
    }
    @Test fun dojoLegend() = shot("dojo_legend") {
        LeaderboardScreen(sampleData(1f).copy(premium = Premium.LEGEND))
    }

    @Test @Config(qualifiers = "w411dp-h300dp-xhdpi")
    fun goldenSkins() = shot("golden_skins") {
        CompositionLocalProvider(LocalGoldenSkins provides true) {
            Row {
                (Buddies.legendary + Buddies.byId("mizu")).forEach { b ->
                    Column(Modifier.weight(1f).padding(2.dp)) {
                        CharacterCanvas(b, 1f)
                        CharacterCanvas(b, 0.5f)
                    }
                }
            }
        }
    }

    @Test fun crew() = shot("crew") { CrewScreen(sampleData(0.4f), {}) }
    @Test fun crewOwned() = shot("crew_detail_owned") { CrewScreen(sampleData(0.4f), {}, initialDetailId = "kenji") }
    @Test fun crewLocked() = shot("crew_detail_locked") { CrewScreen(sampleData(0.4f), {}, initialDetailId = "blaze") }

    @Test fun revealCommon() = reveal("mochi")
    @Test fun revealEpic() = reveal("snowpuff")
    @Test fun revealLegendary() =
        shot("reveal_legendary", 4600) { LegendaryReveal(Buddies.byId("mizu_legend")) {} }
    @Test fun revealLegendaryCharging() =
        shot("reveal_legendary_charging", 1500) { LegendaryReveal(Buddies.byId("mizu_legend")) {} }

    private fun reveal(id: String) =
        shot("reveal_$id", 1300) { CardReveal(Buddies.byId(id), sampleData(1f)) {} }

    /** Loads all 60 drawings exactly the way the app does. */
    @Test fun allBuddies() = sheet("buddies", 1f, Mood.NORMAL)
    @Test fun allBuddiesHappy() = sheet("buddies_happy", 1f, Mood.HAPPY)
    @Test fun allBuddiesBlinking() = sheet("buddies_blink", 1f, Mood.BLINK)
    @Test fun allBuddiesLocked() = sheet("buddies_locked", 0f, Mood.NORMAL)

    private fun sheet(name: String, level: Float, mood: Mood) = shot(name, 100) {
        Column {
            Buddies.all.chunked(10).forEach { row ->
                Row {
                    row.forEach { b -> CharacterCanvas(b, level, Modifier.weight(1f).padding(1.dp), mood = mood) }
                }
            }
        }
    }
    @Test fun ranks() = shot("ranks") { RanksScreen(sampleData(1f), {}) }
    @Test fun ranksNewUser() = shot("ranks_new_user") { RanksScreen(AppData(profile = sampleProfile, premium = Premium.PRO), {}) }
    @Test fun history() = shot("history") { HistoryScreen(sampleData(0.4f)) }
    @Test fun settings() = shot("settings") { SettingsScreen(sampleData(0.4f), vm, onBack = {}, onPro = {}, onCode = {}) }
    @Test fun onboarding() = shot("onboarding") { OnboardingScreen(initial = null, onSave = {}) }
}

val sampleProfile = Profile(
    name = "Asha", age = 24, sex = Sex.FEMALE, heightCm = 162, weightKg = 58f, targetWeightKg = 56f,
    goal = Goal.MAINTAIN, activity = Activity.MODERATE, climate = Climate.HOT
)

/** A user with three finished days, part-way through today. */
fun sampleData(level: Float): AppData {
    var d = AppData(profile = sampleProfile, premium = Premium.PRO, collected = listOf("mizu", "botto", "pipko", "kenji", "hootini", "snowpuff"))
    val ids = listOf("mizu", "botto", "pipko")
    d = d.withToday()
    val today = d.todayLog()!!
    val goal = today.waterGoalMl
    fun water(ml: Int) = listOf(WaterEntry(1, 1_740_800_000_000, "water", ml, ml))
    fun meals(n: Int) = MealType.entries.take(n).mapIndexed { i, t ->
        MealEntry(100L + i, 1_740_800_000_000, t, "Dal (1 bowl)", 180, 9)
    }
    val past = ids.mapIndexed { i, id ->
        val date = java.time.LocalDate.parse(d.todayKey()).minusDays(3L - i).toString()
        date to today.copy(
            date = date, characterId = id, water = water(goal), meals = meals(3), goalReachedAt = 1L
        )
    }
    val now = today.copy(
        water = if (level > 0f) water((goal * level).toInt()) else emptyList(),
        meals = meals(2),
        goalReachedAt = if (level >= 1f) 1L else null
    )
    return d.copy(days = past.toMap() + (d.todayKey() to now))
}
