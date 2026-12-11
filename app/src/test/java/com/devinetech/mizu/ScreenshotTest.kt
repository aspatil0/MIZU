package com.devinetech.mizu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Board
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.NICKNAME_FIRST
import com.devinetech.mizu.data.NICKNAME_SECOND
import com.devinetech.mizu.data.PasswordStrength
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.ProfileDraft
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.ReminderVoice
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.THALI_START
import com.devinetech.mizu.data.ThaliPart
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.updates
import com.devinetech.mizu.data.weekId
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.AccountWork
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.characters.BuddyImages
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.FillingCharacter
import com.devinetech.mizu.ui.characters.LocalGoldenSkins
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.BottomBar
import com.devinetech.mizu.ui.components.BottomTab
import com.devinetech.mizu.ui.components.DrinkGuide
import com.devinetech.mizu.ui.components.HomeSkeleton
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.QuickAddCard
import com.devinetech.mizu.ui.components.StrengthMeter
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.fill.ThemedFill
import com.devinetech.mizu.ui.screens.AccountActions
import com.devinetech.mizu.ui.screens.AccountScreen
import com.devinetech.mizu.ui.screens.AddMealContent
import com.devinetech.mizu.ui.screens.AddWaterContent
import com.devinetech.mizu.ui.screens.BackUpPromptScreen
import com.devinetech.mizu.ui.screens.BackedUpScreen
import com.devinetech.mizu.ui.screens.BoardActions
import com.devinetech.mizu.ui.screens.CardReveal
import com.devinetech.mizu.ui.screens.ChangePasswordPage
import com.devinetech.mizu.ui.screens.CodeEntryContent
import com.devinetech.mizu.ui.screens.FoodMenuContent
import com.devinetech.mizu.data.islandSkyAt
import com.devinetech.mizu.data.islandStateFor
import com.devinetech.mizu.ui.island.IslandActions
import com.devinetech.mizu.ui.island.IslandScreen
import com.devinetech.mizu.ui.island.StoryPage
import com.devinetech.mizu.ui.island.CrewPickerContent
import com.devinetech.mizu.ui.components.MoodAvatar
import com.devinetech.mizu.ui.components.LivingImage
import com.devinetech.mizu.data.LivingState
import com.devinetech.mizu.data.line
import com.devinetech.mizu.data.MizuMood
import com.devinetech.mizu.ui.screens.CrewScreen
import com.devinetech.mizu.ui.screens.DeleteAccountPage
import com.devinetech.mizu.ui.screens.FinishSignUpScreen
import com.devinetech.mizu.ui.screens.GuideScreen
import com.devinetech.mizu.ui.screens.HistoryScreen
import com.devinetech.mizu.ui.screens.HomeActions
import com.devinetech.mizu.ui.screens.HomeScreen
import com.devinetech.mizu.ui.screens.LeaderboardScreen
import com.devinetech.mizu.ui.screens.LegendaryReveal
import com.devinetech.mizu.ui.screens.LockedDojo
import com.devinetech.mizu.ui.screens.LoginScreen
import com.devinetech.mizu.ui.screens.MealsScreen
import com.devinetech.mizu.ui.screens.MenuDrawer
import com.devinetech.mizu.ui.screens.OnboardingScreen
import com.devinetech.mizu.ui.screens.PaywallContent
import com.devinetech.mizu.ui.screens.PremiumCelebration
import com.devinetech.mizu.ui.screens.PremiumScreen
import com.devinetech.mizu.ui.screens.ProfileFlow
import com.devinetech.mizu.ui.screens.ProfileScreen
import com.devinetech.mizu.ui.screens.RanksScreen
import com.devinetech.mizu.ui.screens.ReconnectPage
import com.devinetech.mizu.ui.screens.ReminderIntroContent
import com.devinetech.mizu.ui.screens.RemindersScreen
import com.devinetech.mizu.ui.screens.RestoringScreen
import com.devinetech.mizu.ui.screens.SettingsScreen
import com.devinetech.mizu.ui.screens.SignUpFlow
import com.devinetech.mizu.ui.screens.SplashOverlay
import com.devinetech.mizu.ui.screens.SyncRow
import com.devinetech.mizu.ui.screens.ThaliBuilder
import com.devinetech.mizu.ui.screens.UpdatesContent
import com.devinetech.mizu.ui.screens.UpgradeFlow
import com.devinetech.mizu.ui.screens.WelcomeScreen
import com.devinetech.mizu.ui.screens.rememberGuidePager
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.devinetech.mizu.data.BADGES
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.ui.badges.BadgeCard
import com.devinetech.mizu.ui.badges.BadgeSummaryContent
import com.devinetech.mizu.ui.badges.BadgeUnlockContent
import com.devinetech.mizu.ui.badges.badgeGallery
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import java.time.LocalDate
import org.junit.Assert.assertEquals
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
    private fun shot(
        name: String, millis: Long = 2500, dark: Boolean = false, content: @Composable () -> Unit
    ) {
        rule.mainClock.autoAdvance = false // some screens animate forever
        rule.setContent {
            MizuTheme(dark) {
                Surface(
                    Modifier.fillMaxSize().mizuBackdrop(),
                    color = Color.Transparent, contentColor = MizuColors.Text, content = content
                )
            }
        }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screens/$name.png")
    }

    private fun home(name: String, d: AppData, dark: Boolean = false) =
        shot(name, 4000, dark) { HomeScreen(d, d.todayLog()!!, HomeActions()) }

    @Test fun homeHalf() = home("home_55", sampleData(0.56f))
    @Test @Config(qualifiers = "hi-w411dp-h2000dp-xhdpi") fun homeHindi() = home("home_hindi", sampleData(0.56f))
    @Test @Config(qualifiers = "mr-w411dp-h2000dp-xhdpi") fun homeMarathi() = home("home_marathi", sampleData(1f), dark = true)
    @Test fun homeTree() = home("home_tree", sampleData(0.8f).copy(fillTheme = FillTheme.TREE))
    @Test fun homeBody() = home("home_body", sampleData(0.6f).copy(fillTheme = FillTheme.BODY))

    // Tall enough to show the whole scrolling page.
    @Test @Config(qualifiers = "w411dp-h1560dp-xhdpi")
    fun homeWholeEmpty() = home("home_whole_0", sampleData(0f))
    @Test @Config(qualifiers = "w411dp-h1560dp-xhdpi")
    fun homeWhole() = home("home_whole_55", sampleData(0.56f))
    @Test @Config(qualifiers = "w411dp-h1660dp-xhdpi")
    fun homeWholeDone() = home("home_whole_done", sampleData(1.17f))
    @Test @Config(qualifiers = "w411dp-h1560dp-xhdpi")
    fun homeWholeDark() = home("home_whole_dark", sampleData(0.56f), dark = true)

    // The island in each state. A fixed day, so the pictures don't change with the clock.
    private val isleDay = java.time.LocalDate.of(2026, 3, 11)
    private fun isleData(vararg done: Boolean, best: Int = 0): AppData {
        val days = (done.toList().reversed().mapIndexed { i, d -> isleDay.minusDays(i.toLong()) to d } +
            (1..best).map { isleDay.minusDays((done.size + 30 + it).toLong()) to true })
            .associate { (date, d) ->
                date.toString() to com.devinetech.mizu.data.DayLog(
                    date = date.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
                    water = if (d) listOf(WaterEntry(date.toEpochDay(), 1, "water", 2000, 2000)) else emptyList()
                )
            }
        return AppData(profile = sampleProfile, collected = listOf("botto", "pipko", "kenji", "hootini"), days = days)
    }
    private fun islandShot(name: String, data: AppData, hour: Int) = shot(name, 1500) {
        val now = java.time.ZonedDateTime.of(isleDay, java.time.LocalTime.of(hour, 0), java.time.ZoneId.systemDefault())
        // Growth already celebrated, so no banner covers the scene.
        val seen = data.copy(island = data.island.copy(grownSeen = 99))
        IslandScreen(seen, IslandActions(), islandStateFor(seen, now) to islandSkyAt(now))
    }
    // The painted island: each stage by day and at night with the whole crew, then the states.
    private fun doneDays(days: Int) = BooleanArray(days) { true }
    @Test fun islandStage1Day() = islandShot("island_stage1_day", isleData(*doneDays(2)), 11)
    @Test fun islandStage1Night() = islandShot("island_stage1_night", isleData(*doneDays(2)), 22)
    @Test fun islandStage2Day() = islandShot("island_stage2_day", isleData(*doneDays(8)), 13)
    @Test fun islandStage2Night() = islandShot("island_stage2_night", isleData(*doneDays(8)), 22)
    @Test fun islandStage3Day() = islandShot("island_stage3_day", isleData(*doneDays(15)), 13)
    @Test fun islandStage3Night() = islandShot("island_stage3_night", isleData(*doneDays(15)), 22)
    @Test fun islandStage4Day() = islandShot("island_stage4_day", isleData(*doneDays(31)), 13)
    @Test fun islandStage4Night() = islandShot("island_stage4_night", isleData(*doneDays(31)), 22)
    @Test fun islandStage4Evening() = islandShot("island_stage4_evening", isleData(*doneDays(31), false), 18)
    @Test fun islandStage2Scared() = islandShot("island_stage2_scared", isleData(*doneDays(8), false, false), 14)
    @Test fun islandStage3Departed() = islandShot("island_stage3_departed", isleData(*doneDays(15), false, false, false, false), 12)
    @Test fun islandStage4Returning() =
        islandShot("island_stage4_returning", isleData(*doneDays(31), false, false, false, true, true), 13)
    @Test fun islandDay60() = islandShot("island_day60_rainbow", isleData(*doneDays(60)), 15)
    @Test fun islandNew() = islandShot("island_new", AppData(profile = sampleProfile), 11)
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun islandCrewPicker() = shot("island_crew_picker") {
        CrewPickerContent(isleData(true, true).copy(collected = listOf("botto", "pipko", "kenji", "hootini", "snowpuff", "rexi"))) {}
    }
    @Test fun islandStory() = shot("island_story") {
        StoryPage(com.devinetech.mizu.data.IslandStory("bottle", "A message in a bottle", "We went to look for water… come find us, Asha 💙")) {}
    }
    @Test @Config(qualifiers = "hi-w411dp-h891dp-xhdpi")
    fun islandHindi() = islandShot("island_hindi", isleData(*BooleanArray(8) { true }, false, false), 18)

    // The Living icon's six pictures as the app shows them.
    @Test fun livingStates() = shot("living_states", 1500) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LivingState.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { state ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            LivingImage(state, Modifier.size(110.dp))
                            Text(state.name.lowercase(), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    // Mizu's eight moods with the stand-in art, and the comeback halfway through.
    @Test @Config(qualifiers = "w411dp-h1000dp-xhdpi")
    fun moods() = shot("moods", 1200) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MizuMood.entries.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { mood ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MoodAvatar(mood, Modifier.size(84.dp))
                            Text(mood.name.lowercase(), fontSize = 12.sp)
                        }
                    }
                }
            }
            Text(MizuMood.entries.joinToString(" · ") { it.line().en() }, fontSize = 13.sp)
            MoodAvatar(MizuMood.THIRSTY, Modifier.size(120.dp), comeback = true)
        }
    }
    @Test @Config(qualifiers = "w411dp-h2000dp-xhdpi")
    fun homeEvaporated() = home("home_mood_evaporated", sampleData(0f).let { d ->
        // The past days moved five days back: nothing logged since.
        val past = d.days.filterKeys { it != d.todayKey() }.entries.associate { (k, v) ->
            val date = java.time.LocalDate.parse(k).minusDays(5).toString()
            date to v.copy(date = date)
        }
        d.copy(days = past + (d.todayKey() to d.todayLog()!!))
    })

    // The redesigned Home: the whole page in each language, kid mode, and the food menu.
    @Test @Config(qualifiers = "hi-w411dp-h2000dp-xhdpi")
    fun homeWholeHindi() = home("home_whole_hindi", sampleData(0.3f))
    @Test @Config(qualifiers = "mr-w411dp-h2000dp-xhdpi")
    fun homeWholeMarathiDark() = home("home_whole_marathi_dark", sampleData(0.8f), dark = true)
    @Test @Config(qualifiers = "w411dp-h2000dp-xhdpi")
    fun homeWholeKid() = home("home_whole_kid", sampleData(0.56f).let { it.copy(profile = it.profile!!.copy(age = 10)) })
    @Test @Config(qualifiers = "w411dp-h1600dp-xhdpi")
    fun foodMenu() = shot("food_menu") {
        val d = sampleData(0.4f)
        MizuCard(Modifier.padding(16.dp)) {
            FoodMenuContent(MealType.LUNCH, d.todayLog()!!, kid = false, onAdd = { _, _, _, _ -> }, onRemove = {})
        }
    }

    // Large text on a small phone: nothing may be cut off.
    @Test @Config(qualifiers = "w360dp-h2100dp-xhdpi")
    fun homeSmallLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        home("home_small_large_text", sampleData(1.17f))
    }

    @Test fun profile() = shot("profile") { ProfileScreen(sampleData(0.4f)) {} }
    @Test fun profileDark() = shot("profile_dark", dark = true) { ProfileScreen(sampleData(0.4f)) {} }
    @Test fun meals() = meals("meals", dark = false)
    @Test fun mealsDark() = meals("meals_dark", dark = true)

    private fun meals(name: String, dark: Boolean) {
        val d = sampleData(0.4f)
        shot(name, dark = dark) { MealsScreen(sampleProfile, d.todayLog()!!, vm, null, {}, {}) }
    }

    private fun addMeal(name: String, query: String = "", kid: Boolean = false, dark: Boolean = false) =
        shot(name, dark = dark) {
            val logged = listOf(MealEntry(1, 1, MealType.BREAKFAST, "Poha (1 plate)", 270, 5))
            MizuCard(Modifier.padding(16.dp)) {
                AddMealContent(MealType.BREAKFAST, logged, kid, { _, _, _ -> }, {}, startQuery = query)
            }
        }

    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi") fun addMeal() = addMeal("add_meal")
    private fun thaliShot(name: String, kid: Boolean = false, dark: Boolean = false, start: List<Int> = THALI_START) =
        shot(name, dark = dark) {
            MizuCard(Modifier.padding(16.dp)) { ThaliBuilder(MealType.LUNCH, kid, {}, {}, start) }
        }
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi") fun thali() = thaliShot("thali")
    @Test @Config(qualifiers = "mr-w411dp-h1100dp-xhdpi") fun thaliMarathi() = thaliShot("thali_marathi")
    @Test @Config(qualifiers = "hi-w411dp-h1400dp-xhdpi") fun addMealHindi() = addMeal("add_meal_hindi", "chapati")
    @Test @Config(qualifiers = "hi-w411dp-h1100dp-xhdpi") fun addWaterHindi() = addDrink("add_water_hindi", "sweet_lassi", amount = "300")
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi") fun thaliDark() = thaliShot("thali_dark", dark = true)
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi") fun thaliKid() = thaliShot("thali_kid", kid = true)
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun thaliEmpty() = thaliShot("thali_empty", start = List(ThaliPart.entries.size) { 0 })
    @Test @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun thaliLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        thaliShot("thali_large_text")
    }
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi") fun addMealDark() = addMeal("add_meal_dark", dark = true)
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi") fun addMealSearch() = addMeal("add_meal_search", "chapati")
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi") fun addMealKid() = addMeal("add_meal_kid", "bhaji", kid = true)
    @Test @Config(qualifiers = "w360dp-h1600dp-xhdpi")
    fun addMealLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        addMeal("add_meal_large_text")
    }

    @Test fun addWater() = shot("add_water") {
        MizuCard(Modifier.padding(16.dp)) { AddWaterContent({ _, _ -> }, {}) }
    }
    private fun addDrink(name: String, id: String, amount: String = "", dark: Boolean = false) = shot(name, dark = dark) {
        MizuCard(Modifier.padding(16.dp)) {
            AddWaterContent({ _, _ -> }, {}, startDrink = DRINKS.indexOf(drinkById(id)), startAmount = amount)
        }
    }

    @Test fun addTea() = addDrink("add_tea", "tea", amount = "180")
    @Test fun addTeaDark() = addDrink("add_tea_dark", "tea", amount = "180", dark = true)
    @Test fun addCoconut() = addDrink("add_coconut", "coconut")
    @Test fun addMilk() = addDrink("add_milk", "milk")
    @Test fun addJuice() = addDrink("add_juice", "juice")
    @Test fun addCoffee() = addDrink("add_coffee", "coffee")
    @Test fun addKulhad() = addDrink("add_kulhad", "kulhad_chai")
    @Test fun addFilterCoffee() = addDrink("add_filter_coffee", "filter_coffee", dark = true)
    @Test fun addLassi() = addDrink("add_lassi", "sweet_lassi", amount = "300")
    @Test fun addSugarcaneDark() = addDrink("add_sugarcane_dark", "sugarcane", dark = true)
    @Test fun addSolKadhi() = addDrink("add_sol_kadhi", "sol_kadhi")
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi")
    fun addChaasLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        addDrink("add_chaas_large_text", "chaas")
    }

    // The longest undo label, on a normal phone and on a small one with large text.
    @Test fun quickAddTea() = quickAdd("quick_add_tea")
    @Test fun quickAddTeaDark() = quickAdd("quick_add_tea_dark", dark = true)
    @Test @Config(qualifiers = "w360dp-h891dp-xhdpi")
    fun quickAddLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        quickAdd("quick_add_large_text")
    }

    private fun quickAdd(name: String, dark: Boolean = false) {
        val coconut = List(6) { WaterEntry(it.toLong(), 1_740_800_000_000, "coconut", 2000, 1920) }
        val log = sampleData(0.4f).todayLog()!!.copy(water = coconut)
        shot(name, dark = dark) {
            Column(Modifier.padding(16.dp)) {
                QuickAddCard(log, DRINKS.indexOf(drinkById("tea")), {}, { _, _ -> }, {})
            }
        }
    }

    @Test @Config(qualifiers = "w411dp-h2400dp-xhdpi") fun drinkGuide() = drinkGuide("drink_guide")
    @Test @Config(qualifiers = "w411dp-h2400dp-xhdpi") fun drinkGuideDark() = drinkGuide("drink_guide_dark", dark = true)
    @Test @Config(qualifiers = "w360dp-h3200dp-xhdpi")
    fun drinkGuideLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        drinkGuide("drink_guide_large_text")
    }

    private fun drinkGuide(name: String, dark: Boolean = false) = shot(name, dark = dark) {
        MizuCard(Modifier.padding(16.dp)) { DrinkGuide() }
    }

    @Test fun updates() = shot("updates") {
        MizuCard(Modifier.padding(16.dp)) { UpdatesContent(sampleData(0.4f).updates()) {} }
    }
    @Test fun menu() = shot("menu") { MenuDrawer(sampleData(0.4f)) {} }

    @Test fun treeSprout() = tree("tree_5", 0.05f)
    @Test fun treeHalf() = tree("tree_50", 0.5f)
    @Test fun treeLeafy() = tree("tree_80", 0.8f)
    @Test fun treeFull() = tree("tree_100", 1f)

    private fun tree(name: String, level: Float) =
        shot(name, 4000) { ThemedFill(FillTheme.TREE, Buddies.byId("rexi"), level, bumpKey = 0) }

    @Test fun reminderIntro() =
        shot("reminder_intro") { ReminderIntroContent(Buddies.byId("rexi"), {}, {}) }
    @Test @Config(qualifiers = "w411dp-h2000dp-xhdpi") fun remindersMarathi() = shot("reminders_marathi") {
        RemindersScreen(
            ReminderSettings(enabled = true, voice = ReminderVoice.MARATHI),
            Buddies.byId("mizu"), plan = Premium.NONE, onPro = {}, onChange = {}, onTest = {}, onBack = {}
        )
    }
    @Test @Config(qualifiers = "hi-w411dp-h2000dp-xhdpi") fun remindersHindi() = shot("reminders_hindi") {
        RemindersScreen(
            ReminderSettings(enabled = true, intervalMin = 45, quietDays = listOf(7), endMin = 18 * 60, voice = ReminderVoice.HINDI),
            Buddies.byId("rexi"), plan = Premium.PRO, onPro = {}, onChange = {}, onTest = {}, onBack = {}
        )
    }
    @Test fun reminders() = shot("reminders") {
        RemindersScreen(
            ReminderSettings(enabled = true, intervalMin = 45, quietDays = listOf(7), endMin = 18 * 60),
            Buddies.byId("rexi"), plan = Premium.PRO, onPro = {}, onChange = {}, onTest = {}, onBack = {}
        )
    }

    @Test fun splash() = shot("splash", 1500) { SplashOverlay {} }
    @Test fun loading() = shot("loading", 700) { HomeSkeleton() }
    @Test fun bottomBar() = shot("bottom_bar") {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            BottomBar(
                listOf("Home", "History", "Goals", "Profile").map { BottomTab(it, Icons.Filled.Star) },
                selected = 2, onSelect = {}, onAdd = {}
            )
        }
    }
    @Test fun historyEmpty() = shot("history_empty") { HistoryScreen(AppData(profile = sampleProfile).withToday()) }
    private fun dojoData(players: Int = 12): AppData {
        val d = sampleData(1f).copy(
            mode = AppMode.ACCOUNT, account = Account("me", "asha@example.com", 1L), nickname = "Splashy Otter 42"
        )
        val week = weekId(d.today())
        val entries = List(players) { i ->
            BoardEntry(
                "p$i", "${NICKNAME_FIRST[i % 20]} ${NICKNAME_SECOND[(i * 7) % 20]} ${10 + i}",
                RANKS[i % RANKS.size].name, i * 3, 1900 - i * 150, week
            )
        }
        return d.copy(board = Board(week, 0L, entries.filter { it.weeklyPoints >= 0 }))
    }

    private fun dojoShot(
        name: String, d: AppData = dojoData(), work: AccountWork = AccountWork.Idle, dark: Boolean = false
    ) = shot(name, dark = dark) {
        LeaderboardScreen(d, work, BoardActions(), {}, time = 5 * 60_000L, seed = 1)
    }

    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi") fun dojo() = dojoShot("dojo")
    @Test @Config(qualifiers = "hi-w411dp-h1400dp-xhdpi") fun dojoHindi() = dojoShot("dojo_hindi")
    @Test @Config(qualifiers = "mr-w411dp-h1000dp-xhdpi") fun dojoJoinMarathi() = dojoShot("dojo_join_marathi", dojoData().copy(nickname = ""))
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi") fun dojoDark() = dojoShot("dojo_dark", dark = true)
    @Test fun dojoJoin() = dojoShot("dojo_join", dojoData().copy(nickname = ""))
    @Test fun dojoHidden() = dojoShot("dojo_hidden", dojoData().copy(hideFromBoard = true))
    @Test fun dojoHiding() =
        dojoShot("dojo_hiding", dojoData().copy(hideFromBoard = true, removeEntry = true))
    @Test fun dojoEmpty() = dojoShot("dojo_empty", dojoData(players = 0).copy(hideFromBoard = true))
    @Test fun dojoError() =
        dojoShot("dojo_error", dojoData().copy(board = null), AccountWork.Failed(CloudError.NO_INTERNET), dark = true)
    @Test @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun dojoLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        dojoShot("dojo_large_text", dojoData().copy(nickname = ""))
    }
    @Test @Config(qualifiers = "w360dp-h2200dp-xhdpi")
    fun dojoLargeTextJoined() {
        RuntimeEnvironment.setFontScale(1.3f)
        dojoShot("dojo_large_text_joined", dojoData().copy(premium = Premium.LEGEND))
    }

    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun smallPhoneLargeTextRanks() {
        RuntimeEnvironment.setFontScale(1.3f)
        shot("small_large_text_ranks") { RanksScreen(sampleData(1f), {}) }
    }

    private val freeUser get() = sampleData(0.4f).copy(premium = Premium.NONE)

    @Test fun ranksFree() = shot("ranks_free") { RanksScreen(freeUser, {}) }
    @Test @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    fun settingsAbout() = shot("settings_about") {
        SettingsScreen(sampleData(0.4f), vm, onBack = {}, onPage = {}, onPlans = {})
    }
    @Test @Config(qualifiers = "hi-w411dp-h2000dp-xhdpi")
    fun settingsHindi() = shot("settings_hindi") { SettingsScreen(sampleData(0.4f), vm, onBack = {}, onPage = {}, onPlans = {}) }
    @Test @Config(qualifiers = "mr-w411dp-h2000dp-xhdpi")
    fun settingsMarathi() = shot("settings_marathi", dark = true) {
        SettingsScreen(sampleData(0.4f), vm, onBack = {}, onPage = {}, onPlans = {})
    }
    @Test fun settingsFree() = shot("settings_free") { SettingsScreen(freeUser, vm, onBack = {}, onPage = {}, onPlans = {}) }
    @Test fun crewFree() = shot("crew_free_detail") { CrewScreen(freeUser, {}, {}, initialDetailId = "blaze") }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun paywall() = shot("paywall") {
        PaywallContent(
            current = Premium.STARTER, usesCodes = true, isKid = true, message = null,
            onBuy = {}, onCode = {}, onClose = {}
        )
    }

    /** Google Play: one lifetime product, with Google Play's own price, and Restore purchases. */
    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun paywallPlay() = shot("paywall_play") {
        PaywallContent(
            current = Premium.NONE, usesCodes = false, isKid = false, message = null,
            onBuy = {}, onCode = {}, onClose = {}, price = "₹499.00"
        )
    }

    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun paywallPlayPending() = shot("paywall_play_pending", dark = true) {
        PaywallContent(
            current = Premium.NONE, usesCodes = false, isKid = false,
            message = "Your payment is pending. Premium unlocks as soon as Google Play confirms it.", messageOk = true,
            onBuy = {}, onCode = {}, onClose = {}, price = null
        )
    }

    @Test fun premiumPlay() = shot("premium_play") {
        PremiumScreen(Premium.LEGEND, usesCodes = false, onCode = {}, onPlans = {}, onBack = {}, restoreNote = "Your purchase is restored ✓")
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
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun dojoLegend() = dojoShot("dojo_legend", dojoData().copy(premium = Premium.LEGEND))

    /** A buddy that has a picture: empty, half full, done, then as it looks in the Crew. */
    @Test @Config(qualifiers = "w411dp-h330dp-xhdpi")
    fun pictureArt() = pictureArt("picture_art", dark = false)
    @Test @Config(qualifiers = "w411dp-h330dp-xhdpi")
    fun pictureArtDark() = pictureArt("picture_art_dark", dark = true)

    private fun pictureArt(name: String, dark: Boolean) {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        listOf(256, 512, 1024).forEach { BuddyImages.loadNow(context, "test_image", it) }
        val buddy = Buddy(
            "test_image", "Test", "Test", Rarity.LEGENDARY, 0xFF6F9BFF, R.drawable.buddy_mizu, "", streakDays = 7
        )
        shot(name, 4000, dark) {
            Column {
                Row {
                    listOf(0f, 0.5f, 1f).forEach { level ->
                        FillingCharacter(buddy, level, bumpKey = 0, Modifier.weight(1f).padding(14.dp))
                    }
                }
                Row {
                    CharacterCanvas(buddy, 0f, Modifier.weight(1f).padding(8.dp))
                    CharacterCanvas(buddy, 0.5f, Modifier.weight(1f).padding(8.dp))
                    CharacterCanvas(buddy, 1f, Modifier.weight(1f).padding(8.dp))
                    CompositionLocalProvider(LocalGoldenSkins provides true) {
                        CharacterCanvas(buddy, 1f, Modifier.weight(1f).padding(8.dp))
                    }
                }
            }
        }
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

    @Test fun crew() = shot("crew") { CrewScreen(sampleData(0.4f), {}, {}) }
    @Test fun crewOwned() = shot("crew_detail_owned") { CrewScreen(sampleData(0.4f), {}, {}, initialDetailId = "kenji") }
    @Test fun crewLocked() = shot("crew_detail_locked") { CrewScreen(sampleData(0.4f), {}, {}, initialDetailId = "blaze") }

    @Test fun revealCommon() = reveal("mochi")
    @Test fun revealEpic() = reveal("snowpuff")
    @Test fun revealLegendary() =
        shot("reveal_legendary", 4600) { LegendaryReveal(Buddies.byId("mizu_legend")) {} }
    @Test fun revealLegendaryCharging() =
        shot("reveal_legendary_charging", 1500) { LegendaryReveal(Buddies.byId("mizu_legend")) {} }

    private fun reveal(id: String) =
        shot("reveal_$id", 1300) { CardReveal(Buddies.byId(id), sampleData(1f)) {} }

    // The last screens to be translated, in Hindi and Marathi.
    @Test @Config(qualifiers = "hi-w411dp-h2000dp-xhdpi") fun crewHindi() = shot("crew_hindi") { CrewScreen(sampleData(0.4f), {}, {}) }
    @Test @Config(qualifiers = "mr-w411dp-h2000dp-xhdpi")
    fun crewLockedMarathi() = shot("crew_detail_locked_marathi") { CrewScreen(freeUser, {}, {}, initialDetailId = "blaze") }
    @Test @Config(qualifiers = "hi-w411dp-h1700dp-xhdpi")
    fun paywallHindi() = shot("paywall_hindi") {
        PaywallContent(current = Premium.STARTER, usesCodes = true, isKid = true, message = null, onBuy = {}, onCode = {}, onClose = {})
    }
    @Test @Config(qualifiers = "mr-w411dp-h1700dp-xhdpi")
    fun paywallMarathi() = shot("paywall_marathi", dark = true) {
        PaywallContent(current = Premium.NONE, usesCodes = true, isKid = false, message = null, onBuy = {}, onCode = {}, onClose = {})
    }
    @Test @Config(qualifiers = "hi-w411dp-h891dp-xhdpi") fun premiumHindi() = shot("premium_hindi") {
        PremiumScreen(Premium.PRO, usesCodes = true, onCode = {}, onPlans = {}, onBack = {})
    }
    @Test @Config(qualifiers = "mr-w411dp-h891dp-xhdpi") fun codeMarathi() = code("code_invalid_marathi", RedeemResult.Invalid(3), failures = 2)
    @Test @Config(qualifiers = "hi-w411dp-h891dp-xhdpi") fun codeCelebrationHindi() =
        shot("code_celebration_hindi", 1500) { PremiumCelebration(Premium.LEGEND) {} }
    @Test @Config(qualifiers = "mr-w411dp-h891dp-xhdpi") fun revealMarathi() =
        shot("reveal_marathi", 1300) { CardReveal(Buddies.byId("mochi"), sampleData(1f)) {} }
    @Test @Config(qualifiers = "hi-w411dp-h891dp-xhdpi") fun legendaryHindi() =
        shot("reveal_legendary_hindi", 4600) { LegendaryReveal(Buddies.byId("mizu_legend")) {} }
    @Test @Config(qualifiers = "mr-w411dp-h891dp-xhdpi") fun reminderIntroMarathi() =
        shot("reminder_intro_marathi") { ReminderIntroContent(Buddies.byId("rexi"), {}, {}) }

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

    // ---- Badges ----

    private fun tierBadge(tier: BadgeTier) = BADGES.first { it.tier == tier && !it.hidden }
    private val badgeDate: LocalDate = LocalDate.of(2026, 3, 3)

    private fun unlockShot(name: String, tier: BadgeTier, celebrate: Boolean = true) = shot(name, 1800) {
        BadgeUnlockContent(
            tierBadge(tier), badgeDate, celebrate = celebrate, showName = true, onShowName = {},
            onShare = {}, onDownload = {}, onClose = {}, more = tier == BadgeTier.BRONZE
        )
    }

    @Test fun badgeUnlockBronze() = unlockShot("badge_unlock_bronze", BadgeTier.BRONZE)
    @Test fun badgeUnlockSilver() = unlockShot("badge_unlock_silver", BadgeTier.SILVER)
    @Test fun badgeUnlockGold() = unlockShot("badge_unlock_gold", BadgeTier.GOLD)
    @Test fun badgeUnlockLegendary() = unlockShot("badge_unlock_legendary", BadgeTier.LEGENDARY)
    @Test fun badgeReopened() = unlockShot("badge_reopened", BadgeTier.GOLD, celebrate = false)

    @Test @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun badgeUnlockLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        unlockShot("badge_unlock_large_text", BadgeTier.LEGENDARY)
    }

    @Test fun badgeSummary() = shot("badge_summary") {
        BadgeSummaryContent(BADGES.filter { !it.hidden }.take(14), already = true, onShare = {}, onClose = {})
    }

    /** The 1080 × 1920 share cards, saved as they'd be shared. */
    private fun saveCard(name: String, bitmap: android.graphics.Bitmap) {
        assertEquals(BadgeCard.WIDTH, bitmap.width)
        assertEquals(BadgeCard.HEIGHT, bitmap.height)
        val file = java.io.File("build/screens/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun badgeCardWithName() =
        saveCard("badge_card_name", BadgeCard.render(RuntimeEnvironment.getApplication(), tierBadge(BadgeTier.GOLD), badgeDate, "Asha"))

    @Test fun badgeCardWithoutName() =
        saveCard("badge_card_no_name", BadgeCard.render(RuntimeEnvironment.getApplication(), tierBadge(BadgeTier.LEGENDARY), null, null))

    @Test fun badgeCardMany() =
        saveCard("badge_card_many", BadgeCard.renderMany(RuntimeEnvironment.getApplication(), BADGES.filter { !it.hidden }.take(14), "Asha"))

    @Test @Config(qualifiers = "w411dp-h2400dp-xhdpi")
    fun badgeGalleryShot() = shot("badge_gallery") {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            badgeGallery(sampleData(1f).copy(badgeDates = BADGES.take(20).associate { it.id to 1L }), null, {}, {})
        }
    }

    @Test fun badgeGalleryGoldShot() = shot("badge_gallery_gold", dark = true) {
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            badgeGallery(sampleData(1f), BadgeTier.GOLD, {}, {})
        }
    }
    @Test fun ranksNewUser() = shot("ranks_new_user") { RanksScreen(AppData(profile = sampleProfile, premium = Premium.PRO), {}) }
    @Test fun ranksDark() = shot("ranks_dark", dark = true) { RanksScreen(sampleData(1f), {}) }
    @Test fun crewDark() = shot("crew_dark", dark = true) { CrewScreen(sampleData(0.4f), {}, {}) }
    @Test fun settingsDark() = shot("settings_dark", dark = true) {
        SettingsScreen(sampleData(0.4f), vm, onBack = {}, onPage = {}, onPlans = {})
    }
    @Test fun history() = shot("history") { HistoryScreen(sampleData(0.4f)) }
    @Test @Config(qualifiers = "hi-w411dp-h1600dp-xhdpi") fun historyHindi() = shot("history_hindi") { HistoryScreen(sampleData(0.4f)) }
    @Test @Config(qualifiers = "mr-w411dp-h2400dp-xhdpi") fun ranksMarathi() = shot("ranks_marathi") { RanksScreen(sampleData(1f), {}) }
    @Test @Config(qualifiers = "hi-w411dp-h1600dp-xhdpi")
    fun profileHindi() = shot("profile_hindi", dark = true) { ProfileScreen(sampleData(0.4f)) {} }
    @Test fun settings() = shot("settings") { SettingsScreen(sampleData(0.4f), vm, onBack = {}, onPage = {}, onPlans = {}) }
    @Test fun guideFill() = guide("guide_1", 0)
    @Test fun guideDrinks() = guide("guide_2", 1)
    @Test fun guideStreaks() = guide("guide_3", 2)
    @Test fun guideMeals() = guide("guide_4", 3)
    @Test fun guideFillDark() = guide("guide_1_dark", 0, dark = true)
    @Test fun guideDrinksDark() = guide("guide_2_dark", 1, dark = true)
    @Test fun guideStreaksDark() = guide("guide_3_dark", 2, dark = true)
    @Test fun guideMealsDark() = guide("guide_4_dark", 3, dark = true)
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi") fun guideFillLarge() = guideLarge(0)
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi") fun guideDrinksLarge() = guideLarge(1)
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi") fun guideStreaksLarge() = guideLarge(2)
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi") fun guideMealsLarge() = guideLarge(3)
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun guideSmallPhone() = guide("guide_small_phone", 0)

    private fun guideLarge(page: Int) {
        RuntimeEnvironment.setFontScale(1.3f)
        guide("guide_${page + 1}_large_text", page)
    }

    private fun guide(name: String, page: Int, dark: Boolean = false) = shot(name, dark = dark) {
        GuideScreen("Skip", "Get started", onClose = {}, pager = rememberGuidePager(page))
    }

    @Test fun welcome() = welcome("welcome")
    @Test @Config(qualifiers = "hi-w411dp-h900dp-xhdpi") fun welcomeHindi() = welcome("welcome_hindi")
    @Test @Config(qualifiers = "mr-w411dp-h900dp-xhdpi") fun guideMarathi() = guide("guide_marathi", 2)
    @Test @Config(qualifiers = "hi-w411dp-h1600dp-xhdpi")
    fun onboardingHindi() = shot("onboarding_hindi") { OnboardingScreen(initial = null, onSave = {}) }
    @Test fun welcomeDark() = welcome("welcome_dark", dark = true)
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun welcomeSmallPhone() = welcome("welcome_small_phone")
    @Test @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun welcomeLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        welcome("welcome_large_text")
    }

    private fun welcome(name: String, dark: Boolean = false) =
        shot(name, 4000, dark) { WelcomeScreen({}, {}, {}, {}) }

    private val filledIn = ProfileDraft("Asha", "24", height = "162", weight = "58", goal = Goal.BUILD)

    @Test fun signUpAccount() = signUp("signup_1", 0)
    @Test @Config(qualifiers = "hi-w411dp-h1250dp-xhdpi")
    fun signUpErrorsHindi() = signUp("signup_errors_hindi", 0, ProfileDraft(), showErrors = true)
    @Test @Config(qualifiers = "mr-w411dp-h1250dp-xhdpi")
    fun signUpEmailUsedMarathi() = signUp("signup_email_used_marathi", 0, work = AccountWork.Failed(CloudError.EMAIL_IN_USE))
    @Test @Config(qualifiers = "hi-w411dp-h1250dp-xhdpi") fun signUpGoalHindi() = signUp("signup_3_hindi", 2, dark = true)
    @Test fun signUpBody() = signUp("signup_2", 1)
    @Test @Config(qualifiers = "w411dp-h1250dp-xhdpi") fun signUpGoal() = signUp("signup_3", 2)
    @Test fun signUpAccountDark() = signUp("signup_1_dark", 0, dark = true)
    @Test @Config(qualifiers = "w411dp-h1250dp-xhdpi") fun signUpGoalDark() = signUp("signup_3_dark", 2, dark = true)
    @Test @Config(qualifiers = "w411dp-h1200dp-xhdpi")
    fun signUpErrors() = signUp("signup_errors", 0, ProfileDraft(), showErrors = true)
    @Test @Config(qualifiers = "w411dp-h1200dp-xhdpi")
    fun signUpEmailUsed() = signUp("signup_email_used", 0, work = AccountWork.Failed(CloudError.EMAIL_IN_USE))
    @Test @Config(qualifiers = "w360dp-h1300dp-xhdpi")
    fun signUpLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        signUp("signup_large_text", 1, ProfileDraft(), showErrors = true)
    }

    private fun signUp(
        name: String, step: Int, draft: ProfileDraft = filledIn, dark: Boolean = false,
        showErrors: Boolean = false, work: AccountWork = AccountWork.Idle
    ) = shot(name, dark = dark) {
        SignUpFlow(work, { _, _, _ -> }, {}, { _ -> }, {}, {}, step, draft, showErrors)
    }

    private fun login(name: String, work: AccountWork, dark: Boolean = false) = shot(name, dark = dark) {
        LoginScreen(work, "asha@example.com", { _, _ -> }, {}, {}, {}, {})
    }

    @Test fun loginEmpty() = login("login", AccountWork.Idle)
    @Test fun loginWrong() = login("login_wrong", AccountWork.Failed(CloudError.WRONG_LOGIN))
    @Test fun loginReset() = login("login_reset_dark", AccountWork.Done("Check your inbox!"), dark = true)
    @Test @Config(qualifiers = "w360dp-h900dp-xhdpi")
    fun loginLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        login("login_large_text", AccountWork.Failed(CloudError.WRONG_LOGIN))
    }

    private fun account(name: String, dark: Boolean = false, deleting: Boolean = false) = shot(name, dark = dark) {
        val d = sampleData(0.4f).copy(
            mode = AppMode.ACCOUNT, account = Account("uid", "asha@example.com", 1L), deletingAccount = deleting
        )
        AccountScreen(d, AccountWork.Idle, AccountActions(), {}, if (deleting) null else SyncStatus.SAVED)
    }

    @Test fun accountPage() = account("account")
    @Test fun accountPageDark() = account("account_dark", dark = true)
    @Test fun accountDeleting() = account("account_deleting", deleting = true)
    private val wrongPassword = AccountWork.Failed(CloudError.WRONG_PASSWORD)

    @Test fun changePassword() = shot("change_password") { ChangePasswordPage(wrongPassword, { _, _ -> }, {}, {}) }
    @Test fun deleteAccount() = shot("delete_account") { DeleteAccountPage(AccountWork.Idle, {}, {}, {}) }
    @Test fun deleteAccountDark() = shot("delete_account_dark", dark = true) {
        DeleteAccountPage(wrongPassword, {}, {}, {})
    }
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun deleteAccountLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        shot("delete_account_large_text") { DeleteAccountPage(AccountWork.Idle, {}, {}, {}) }
    }
    @Test fun completeProfile() = shot("complete_profile") { ProfileFlow(AccountWork.Idle, true, {}, {}, {}) }

    private fun guestData(age: Int = 24) =
        sampleData(0.56f).let { it.copy(mode = AppMode.GUEST, profile = it.profile!!.copy(age = age)) }

    @Test fun guestProfile() = shot("guest_profile") { ProfileFlow(AccountWork.Idle, false, {}, {}, {}) }
    @Test fun guestHome() = home("guest_home", guestData())
    @Test fun guestHomeDark() = home("guest_home_dark", guestData(), dark = true)
    @Test @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun guestHomeLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        home("guest_home_large_text", guestData())
    }

    private fun guestSettings(name: String, age: Int = 24, dark: Boolean = false) = shot(name, dark = dark) {
        SettingsScreen(guestData(age), vm, onBack = {}, onPage = {}, onPlans = {})
    }

    @Test fun guestSettings() = guestSettings("guest_settings")
    @Test fun guestSettingsDark() = guestSettings("guest_settings_dark", dark = true)
    @Test fun guestSettingsYoung() = guestSettings("guest_settings_young", age = 12)
    @Test fun lockedDojo() = shot("dojo_locked") { LockedDojo(true, {}, {}) }
    @Test fun lockedDojoYoung() = shot("dojo_locked_young_dark", dark = true) { LockedDojo(false, {}, {}) }
    @Test fun upgrade() = shot("upgrade") { UpgradeFlow(sampleProfile, AccountWork.Idle, { _, _, _ -> }, {}, {}, {}) }
    @Test fun upgradeEmailUsed() = shot("upgrade_email_used") {
        UpgradeFlow(sampleProfile, AccountWork.Failed(CloudError.EMAIL_IN_USE), { _, _, _ -> }, {}, {}, {})
    }
    @Test fun guestLogin() = shot("guest_login") {
        LoginScreen(AccountWork.Idle, "asha@example.com", { _, _ -> }, {}, {}, {}, {}, hasProgress = true)
    }
    @Test fun backUpPrompt() = shot("backup_prompt") { BackUpPromptScreen(true, {}, {}, {}) }
    @Test fun backUpPromptDark() = shot("backup_prompt_dark", dark = true) { BackUpPromptScreen(true, {}, {}, {}) }
    @Test fun backUpPromptYoung() = shot("backup_prompt_young") { BackUpPromptScreen(false, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun backUpPromptLargeText() {
        RuntimeEnvironment.setFontScale(1.3f)
        shot("backup_prompt_large_text") { BackUpPromptScreen(true, {}, {}, {}) }
    }
    @Test fun reconnect() = shot("reconnect") {
        ReconnectPage("asha@example.com", AccountWork.Failed(CloudError.WRONG_PASSWORD), {}, {}, {})
    }
    @Test fun backedUp() = shot("backed_up") { BackedUpScreen {} }
    @Test fun finishUpgradeFailed() = shot("finish_upgrade_failed", 4000) {
        FinishSignUpScreen(AccountWork.Failed(CloudError.NO_INTERNET), {}, {}, hasProgress = true)
    }

    @Test fun restoring() = shot("restoring", 4000) { RestoringScreen(120) }
    @Test fun restoringDark() = shot("restoring_dark", 4000, dark = true) { RestoringScreen(0) }
    @Test fun syncStatuses() = shot("sync_statuses") {
        Column(Modifier.padding(16.dp)) { SyncStatus.entries.forEach { SyncRow(it, {}, {}) } }
    }
    @Test fun syncStatusesDark() = shot("sync_statuses_dark", dark = true) {
        Column(Modifier.padding(16.dp)) { SyncStatus.entries.forEach { SyncRow(it, {}, {}) } }
    }

    @Test fun strengthMeters() = shot("strength_meters") {
        Column(Modifier.padding(16.dp)) {
            PasswordStrength.entries.forEach { StrengthMeter(it, Modifier.padding(8.dp)) }
        }
    }
    @Test fun finishSignUp() = shot("finish_signup", 4000) { FinishSignUpScreen(AccountWork.Working, {}, {}) }
    @Test fun finishSignUpFailed() = shot("finish_signup_failed", 4000, dark = true) {
        FinishSignUpScreen(AccountWork.Failed(CloudError.NO_INTERNET), {}, {})
    }

    @Test fun onboarding() = shot("onboarding") { OnboardingScreen(initial = null, onSave = {}) }

    // Someone from before styles: Home offers Focus once.
    @Test fun homeFocusOffer() = home("home_focus_offer", sampleData(0.4f).copy(style = null))
}

val sampleProfile = Profile(
    name = "Asha", age = 24, sex = Sex.FEMALE, heightCm = 162, weightKg = 58f, targetWeightKg = 56f,
    goal = Goal.MAINTAIN, activity = Activity.MODERATE, climate = Climate.HOT
)

/** A user with three finished days, part-way through today. */
fun sampleData(level: Float): AppData {
    var d = AppData(
        profile = sampleProfile, premium = Premium.PRO, style = com.devinetech.mizu.data.AppStyle.PLAYFUL,
        collected = listOf("mizu", "botto", "pipko", "kenji", "hootini", "snowpuff")
    )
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
