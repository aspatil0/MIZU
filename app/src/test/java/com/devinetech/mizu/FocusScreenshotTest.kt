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
import com.devinetech.mizu.ui.focus.FocusGoals
import com.devinetech.mizu.ui.focus.FocusHome
import com.devinetech.mizu.data.BADGES
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.badges.BadgeCard
import com.devinetech.mizu.ui.badges.BadgeSummaryContent
import com.devinetech.mizu.ui.badges.BadgeUnlockContent
import com.devinetech.mizu.ui.screens.MealsScreen
import com.devinetech.mizu.ui.screens.ProfileScreen
import com.devinetech.mizu.ui.screens.SettingsScreen
import com.devinetech.mizu.ui.screens.AppearanceScreen
import com.devinetech.mizu.ui.focus.FeelingContent
import com.devinetech.mizu.ui.screens.GuideScreen
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onNodeWithContentDescription
import com.devinetech.mizu.ui.intro.IntroScreen
import com.devinetech.mizu.ui.screens.ReminderIntroContent
import com.devinetech.mizu.ui.screens.rememberGuidePager
import com.devinetech.mizu.ui.focus.StylePicker
import com.devinetech.mizu.ui.focus.LookPicker
import com.devinetech.mizu.data.LookChoice
import com.devinetech.mizu.data.StartIcon
import com.devinetech.mizu.ui.focus.vesselBitmap
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Board
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.GoalMoment
import com.devinetech.mizu.ui.focus.ProGoalReachedContent
import com.devinetech.mizu.data.weekId
import com.devinetech.mizu.ui.focus.VesselFill
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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

    // The translations (drafts, marked REVIEW).
    @Test @Config(qualifiers = "hi-w411dp-h1500dp-xhdpi")
    fun homeHindi() = shot("home_hindi", dark = true, millis = 4000) { Home(focusSample()) }
    @Test @Config(qualifiers = "mr-w411dp-h1900dp-xhdpi")
    fun insightsMarathi() = shot("insights_marathi", dark = false) { FocusInsights(focusSample()) {} }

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

    // ---------- Goals, Profile and Meals ----------

    /** The sample with a dozen badges earned, three of them recently. */
    private fun withBadges(d: AppData = focusSample()) = d.copy(
        badgeDates = BADGES.filter { !it.hidden }.take(12).mapIndexed { i, b -> b.id to (if (i < 3) 1_765_000_000_000L + i else 0L) }.toMap()
    )

    @Test @Config(qualifiers = "w411dp-h3200dp-xhdpi")
    fun goalsDark() = shot("goals_dark", dark = true) { FocusGoals(withBadges()) }
    @Test @Config(qualifiers = "w411dp-h3200dp-xhdpi")
    fun goalsLight() = shot("goals_light", dark = false) { FocusGoals(withBadges()) }
    // Crew: a bigger collection, each segment, and the league with a sample leaderboard.
    private fun crewSample() = withBadges().copy(collected = Vessels.all.take(26).map { it.buddyId })

    private fun leagueSample(): AppData {
        val d = crewSample()
        val week = weekId(d.today())
        val names = listOf(
            "Swift Otter 42", "Calm Fox 11", "Brave Falcon 27", "Misty River 63", "Golden Lotus 18", "Sunny Whale 35", "Frosty Pebble 74"
        )
        val entries = names.mapIndexed { i, n ->
            BoardEntry("u$i", n, RANKS[(5 - i).coerceAtLeast(0)].name, 30 - i * 3, 900 - i * 95, week)
        }
        return d.copy(
            mode = AppMode.ACCOUNT, account = Account("uid", "asha@example.com", 1L), nickname = "Happy Panda 21",
            board = Board(week, System.currentTimeMillis(), entries)
        )
    }

    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun crewVesselsDark() = shot("crew_vessels_dark", dark = true) { FocusGoals(crewSample()) }
    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun crewVesselsLight() = shot("crew_vessels_light", dark = false) { FocusGoals(crewSample()) }
    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun crewRanksDark() = shot("crew_ranks_dark", dark = true) { FocusGoals(crewSample(), startSegment = 1) }
    @Test @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    fun crewRanksLight() = shot("crew_ranks_light", dark = false) { FocusGoals(crewSample(), startSegment = 1) }
    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun crewBadgesDark() = shot("crew_badges_dark", dark = true) { FocusGoals(crewSample(), startSegment = 2) }
    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun crewBadgesLight() = shot("crew_badges_light", dark = false) { FocusGoals(crewSample(), startSegment = 2) }
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun crewLeagueDark() = shot("crew_league_dark", dark = true) { FocusGoals(leagueSample(), startSegment = 3) }
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun crewLeagueLight() = shot("crew_league_light", dark = false) { FocusGoals(leagueSample(), startSegment = 3) }
    @Test fun crewLeagueGuest() = shot("crew_league_guest", dark = true) { FocusGoals(crewSample(), startSegment = 3) }

    @Test @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    fun statsDay() = shot("stats_day", dark = true) { FocusInsights(focusSample(), startRange = 0) {} }
    @Test @Config(qualifiers = "w411dp-h1900dp-xhdpi")
    fun statsAll() = shot("stats_all", dark = false) { FocusInsights(focusSample(), startRange = 3) {} }

    // The goal reached: the vessel collected, a rank up, and a milestone. Dark in both themes.
    private fun celebrate(name: String, dark: Boolean, moment: GoalMoment) =
        shot(name, dark, millis = 3000) { ProGoalReachedContent(moment, {}, {}) }
    @Test fun celebrateDark() = celebrate("celebrate_dark", true, GoalMoment(Vessels.forBuddy("kenji"), 140, 3, RANKS[1], null))
    @Test fun celebrateLight() = celebrate("celebrate_light", false, GoalMoment(Vessels.forBuddy("kenji"), 140, 3, RANKS[1], null))
    @Test fun celebrateLegend() = celebrate("celebrate_legend", true, GoalMoment(Vessels.forBuddy("mizu_legend"), 200, 7, RANKS[2], 7))

    @Test @Config(qualifiers = "w411dp-h4000dp-xhdpi")
    fun goalsLargeText() {
        largeText()
        shot("goals_large_text", dark = true) { FocusGoals(withBadges()) }
    }

    @Test @Config(qualifiers = "w411dp-h1300dp-xhdpi")
    fun profileDark() = shot("profile_dark", dark = true) { ProfileScreen(focusSample()) {} }
    @Test @Config(qualifiers = "w411dp-h1300dp-xhdpi")
    fun profileLight() = shot("profile_light", dark = false) { ProfileScreen(focusSample()) {} }
    @Test @Config(qualifiers = "w411dp-h2200dp-xhdpi")
    fun profileLargeText() {
        largeText()
        shot("profile_large_text", dark = true) { ProfileScreen(focusSample()) {} }
    }

    private val vm by lazy { MizuViewModel(ApplicationProvider.getApplicationContext()) }
    private fun meals(name: String, dark: Boolean) {
        val d = focusSample()
        shot(name, dark = dark) { MealsScreen(sampleProfile, d.todayLog()!!, vm, null, {}, {}) }
    }
    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun mealsDark() = meals("meals_dark", dark = true)
    @Test @Config(qualifiers = "w411dp-h1500dp-xhdpi")
    fun mealsLight() = meals("meals_light", dark = false)
    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun mealsLargeText() {
        largeText()
        meals("meals_large_text", dark = true)
    }

    // ---------- Badges ----------

    private fun tierBadge(tier: BadgeTier) = BADGES.first { it.tier == tier && !it.hidden }
    private val badgeDate: LocalDate = LocalDate.of(2026, 3, 3)

    private fun unlock(name: String, tier: BadgeTier, dark: Boolean) = shot(name, dark, millis = 1800) {
        BadgeUnlockContent(
            tierBadge(tier), badgeDate, celebrate = true, showName = true, onShowName = {},
            onShare = {}, onDownload = {}, onClose = {}
        )
    }
    @Test fun badgeUnlockGold() = unlock("badge_unlock_gold", BadgeTier.GOLD, dark = true)
    @Test fun badgeUnlockPlatinum() = unlock("badge_unlock_platinum", BadgeTier.LEGENDARY, dark = true)
    @Test fun badgeUnlockBronzeLight() = unlock("badge_unlock_bronze_light", BadgeTier.BRONZE, dark = false)
    @Test @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun badgeUnlockLargeText() {
        largeText()
        unlock("badge_unlock_large_text", BadgeTier.SILVER, dark = true)
    }
    @Test fun badgeSummary() = shot("badge_summary", dark = true) {
        BadgeSummaryContent(BADGES.filter { !it.hidden }.take(14), already = true, onShare = {}, onClose = {})
    }

    /** The 1080 × 1920 share cards, saved as they'd be shared. */
    private fun saveCard(name: String, bitmap: android.graphics.Bitmap) {
        assertEquals(BadgeCard.WIDTH, bitmap.width)
        assertEquals(BadgeCard.HEIGHT, bitmap.height)
        val file = java.io.File("build/screens/focus_$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun badgeCard() =
        saveCard("badge_card", BadgeCard.render(RuntimeEnvironment.getApplication(), tierBadge(BadgeTier.GOLD), badgeDate, "Asha", focus = true))
    @Test fun badgeCardNoName() =
        saveCard("badge_card_no_name", BadgeCard.render(RuntimeEnvironment.getApplication(), tierBadge(BadgeTier.LEGENDARY), null, null, focus = true))
    @Test fun badgeCardMany() = saveCard(
        "badge_card_many", BadgeCard.renderMany(RuntimeEnvironment.getApplication(), BADGES.filter { !it.hidden }.take(14), "Asha", focus = true)
    )

    // ---------- Choosing a style ----------

    @Composable
    private fun Picker() = Column(Modifier.padding(20.dp)) { StylePicker(AppStyle.FOCUS, {}) }

    // The sign-up's look step: style, light or dark (the previews follow it) and the app icon.
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun lookPickerDark() = shot("look_picker_dark", dark = true) {
        Column(Modifier.padding(20.dp)) { LookPicker(LookChoice(theme = AppTheme.DARK), {}) }
    }
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi")
    fun lookPickerLight() = shot("look_picker_light", dark = false) {
        Column(Modifier.padding(20.dp)) { LookPicker(LookChoice(style = AppStyle.PLAYFUL, theme = AppTheme.LIGHT, icon = StartIcon.MIZU), {}) }
    }
    @Test fun stylePickerDark() = shot("style_picker_dark", dark = true) { Picker() }
    @Test fun stylePickerLight() = shot("style_picker_light", dark = false) { Picker() }
    @Test @Config(qualifiers = "w411dp-h1400dp-xhdpi")
    fun stylePickerLargeText() {
        largeText()
        shot("style_picker_large_text", dark = true) { Picker() }
    }
    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun settingsDark() = shot("settings_dark", dark = true) { SettingsScreen(focusSample(), vm, {}, {}, {}) }
    @Test @Config(qualifiers = "w411dp-h2600dp-xhdpi")
    fun settingsLight() = shot("settings_light", dark = false) { SettingsScreen(focusSample(), vm, {}, {}, {}) }

    // The optional mood check-in's sheet (its content: a sheet can't be captured).
    @Test fun feelingDark() = shot("feeling_sheet_dark", dark = true) { Box(Modifier.background(MizuColors.Sheet)) { FeelingContent {} } }
    @Test fun feelingLight() = shot("feeling_sheet_light", dark = false) { Box(Modifier.background(MizuColors.Sheet)) { FeelingContent {} } }

    // Profile > Appearance: style, light or dark, quotes and the app icon (tall, so it all shows).
    @Test @Config(qualifiers = "w411dp-h1800dp-xhdpi")
    fun appearanceDark() = shot("appearance_dark", dark = true) { AppearanceScreen(focusSample(), vm, {}, {}) }
    @Test @Config(qualifiers = "w411dp-h1800dp-xhdpi")
    fun appearanceLight() = shot("appearance_light", dark = false) { AppearanceScreen(focusSample(), vm, {}, {}) }

    // ---------- The widget ----------

    /**
     * The Focus widgets as the home screen shows them. Widgets can't be drawn here, so this lays
     * out the same ring picture and numbers, at their real sizes.
     */
    @Composable
    private fun Widgets(dark: Boolean) {
        val surface = if (dark) Color(0xFF101318) else Color.White
        val text = if (dark) Color(0xFFF2F5F9) else Color(0xFF0B1F3A)
        val muted = if (dark) Color(0xFF8A94A3) else Color(0xFF5B6B80)
        val button = Color(0xFFFF7A1A)
        val vessel = remember { vesselBitmap(Vessels.forBuddy("kenji"), 0.62f, dark).asImageBitmap() }
        @Composable
        fun Ring(size: Int) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(vessel, null, Modifier.size(width = size.dp, height = (size * 1.2f).dp))
            Text("62 %", color = text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            Box(Modifier.size(150.dp).background(surface, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Ring(84) }
            Row(
                Modifier.size(width = 320.dp, height = 150.dp).background(surface, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Ring(72)
                Column(Modifier.padding(start = 14.dp)) {
                    Text("1,828 / 2,950 ml", color = text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Streak: 12 days", color = muted, fontSize = 13.sp)
                    Box(
                        Modifier.padding(top = 6.dp).background(button, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 8.dp)
                    ) { Text("+250 ml", color = Color(0xFF1A0B00), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
    @Test fun widgetDark() = shot("widget_dark", dark = true) { Widgets(dark = true) }
    @Test fun widgetLight() = shot("widget_light", dark = false) { Widgets(dark = false) }

    // ---------- The app icon and store art (copied to docs/store) ----------

    private val app get() = RuntimeEnvironment.getApplication()

    private fun savePng(name: String, bitmap: android.graphics.Bitmap) {
        val file = java.io.File("build/screens/focus_$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    /**
     * The adaptive icon as a launcher shows it at [px]: the middle 72 of its 108 dp, in a circle,
     * a rounded square, or (for the Play Store, which rounds it itself) a plain square.
     */
    private fun icon(px: Int, mask: String, fg: Int = R.drawable.ic_pro_icon): android.graphics.Bitmap {
        val full = (px * 108f / 72f).toInt()
        val layers = android.graphics.Bitmap.createBitmap(full, full, android.graphics.Bitmap.Config.ARGB_8888)
        val lc = android.graphics.Canvas(layers)
        listOf(R.drawable.ic_focus_bg, fg).forEach { id ->
            androidx.core.content.ContextCompat.getDrawable(app, id)!!.apply { setBounds(0, 0, full, full) }.draw(lc)
        }
        val out = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        val shape = android.graphics.Path()
        when (mask) {
            "circle" -> shape.addCircle(px / 2f, px / 2f, px / 2f, android.graphics.Path.Direction.CW)
            "squircle" -> shape.addRoundRect(0f, 0f, px.toFloat(), px.toFloat(), px * 0.3f, px * 0.3f, android.graphics.Path.Direction.CW)
            else -> shape.addRect(0f, 0f, px.toFloat(), px.toFloat(), android.graphics.Path.Direction.CW)
        }
        c.clipPath(shape)
        val off = (full - px) / 2f
        c.drawBitmap(layers, -off, -off, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG))
        return out
    }

    @Test fun appIconSizes() {
        listOf(48, 96, 192).forEach { savePng("icon_$it", icon(it, "circle")) }
        savePng("store_icon_512", icon(512, "square"))
    }

    /** 192, 96 and 48 px in a circle and a rounded square, on a light and a dark wallpaper. */
    @Test fun appIconSheet() {
        val sizes = listOf(192, 96, 48)
        val cell = 220
        val sheet = android.graphics.Bitmap.createBitmap(cell * 6, cell * 2, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(sheet)
        val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
        listOf(0xFFECF2F8.toInt(), 0xFF181A20.toInt()).forEachIndexed { half, wall ->
            paint.color = wall
            c.drawRect((half * cell * 3).toFloat(), 0f, ((half + 1) * cell * 3).toFloat(), (cell * 2).toFloat(), paint)
            listOf("circle", "squircle").forEachIndexed { row, mask ->
                sizes.forEachIndexed { col, size ->
                    val x = half * cell * 3 + col * cell + (cell - size) / 2f
                    c.drawBitmap(icon(size, mask), x, row * cell + (cell - size) / 2f, paint)
                }
            }
        }
        savePng("icon_sheet", sheet)
    }

    /** The optional progress icon at 0, 25, 50, 75 and 100 %. */
    @Test fun progressIcons() {
        val fgs = listOf(
            R.drawable.ic_focus_fg_p0, R.drawable.ic_focus_fg_p25, R.drawable.ic_focus_fg_p50,
            R.drawable.ic_focus_fg_p75, R.drawable.ic_focus_fg_p100
        )
        val sheet = android.graphics.Bitmap.createBitmap(5 * 180, 180, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(sheet)
        c.drawColor(0xFF181A20.toInt())
        fgs.forEachIndexed { i, fg -> c.drawBitmap(icon(144, "circle", fg), i * 180 + 18f, 18f, null) }
        savePng("progress_icons", sheet)
    }

    /** The Play Store feature graphic: the icon, "Mizu" and the line under it, on the navy gradient. */
    @Test fun featureGraphic() {
        val w = 1024
        val h = 500
        val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(), 0xFF123A6B.toInt(), 0xFF071A33.toInt(), android.graphics.Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null
        c.drawBitmap(icon(260, "squircle"), 110f, (h - 260) / 2f, paint)
        val inter = androidx.core.content.res.ResourcesCompat.getFont(app, R.font.sora)
        fun text(size: Float, weight: Int, colour: Int) = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = inter
            textSize = size
            color = colour
            fontVariationSettings = "'wght' $weight"
        }
        c.drawText("Mizu", 430f, 250f, text(132f, 700, 0xFFFFFFFF.toInt()))
        c.drawText("Hydration. Discipline. Streaks.", 436f, 318f, text(38f, 500, 0xFFB7CCE3.toInt()))
        savePng("feature_1024x500", bitmap)
    }

    // ---------- Before Home: the guide and the reminder intro ----------

    // The intro: each page as a phone shows it, page 1 mid-demo and at the goal, page 2's divider
    // dragged both ways, and pages 3 and 4 after Playful is picked.
    @Test fun intro1Sip() = intro("intro_1_sip", 0)
    @Test fun intro1Goal() = intro("intro_1_goal", 0, millis = 10500)
    @Test fun intro2Styles() = intro("intro_2_styles", 1)
    @Test fun intro2DividerLeft() = introDivider("intro_2_divider_left", toLeft = true)
    @Test fun intro2DividerRight() = introDivider("intro_2_divider_right", toLeft = false)
    @Test fun intro3Matters() = intro("intro_3_matters", 2)
    @Test @Config(qualifiers = "w411dp-h1100dp-xhdpi") fun intro3MattersTall() = intro("intro_3_matters_tall", 2)
    @Test fun intro4Way() = intro("intro_4_way", 3)
    @Test fun intro3Playful() = intro("intro_3_playful", 2, AppStyle.PLAYFUL)
    @Test fun intro4Playful() = intro("intro_4_playful", 3, AppStyle.PLAYFUL)
    @Test fun intro1LargeText() {
        RuntimeEnvironment.setFontScale(2f)
        intro("intro_1_large_text", 0)
    }
    @Test fun intro3LargeText() {
        RuntimeEnvironment.setFontScale(2f)
        intro("intro_3_large_text", 2)
    }
    @Test @Config(qualifiers = "w360dp-h640dp-xhdpi") fun introSmallPhone() = intro("intro_small_phone", 1)

    private fun intro(name: String, page: Int, style: AppStyle = AppStyle.FOCUS, millis: Long = 2500) = shot(name, dark = false, millis = millis) {
        IntroScreen("Skip", "Get started", onClose = {}, pager = rememberGuidePager(page), onLogin = {}, style = style)
    }

    private fun introDivider(name: String, toLeft: Boolean) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            MizuTheme(dark = false, focus = true) {
                IntroScreen("Skip", "Get started", onClose = {}, pager = rememberGuidePager(1), onLogin = {})
            }
        }
        rule.mainClock.advanceTimeBy(2500) // after the nudge
        rule.onNodeWithContentDescription("Drag to compare the two styles").performTouchInput {
            if (toLeft) swipeLeft(startX = centerX, endX = width * 0.2f) else swipeRight(startX = centerX, endX = width * 0.8f)
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onRoot().captureRoboImage("build/screens/focus_$name.png")
    }
    @Test fun reminderIntro() = shot("reminder_intro", dark = true) {
        ReminderIntroContent(com.devinetech.mizu.data.Buddies.byId("mizu"), {}, {})
    }

    // ---------- Vessels ----------

    /** All 60 vessels, still, at three fill levels, with the last row locked. */
    @Composable
    private fun VesselGrid() {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Vessels.all.chunked(6).forEachIndexed { row, vessels ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    vessels.forEachIndexed { i, v ->
                        VesselFill(
                            v, progress = listOf(0.3f, 0.65f, 0.95f)[(row + i) % 3], description = null,
                            modifier = Modifier.size(width = 60.dp, height = 72.dp), live = false, locked = row == 9
                        )
                    }
                }
            }
        }
    }
    @Test @Config(qualifiers = "w411dp-h900dp-xhdpi")
    fun vesselsDark() = shot("vessels_dark", dark = true) { VesselGrid() }
    @Test @Config(qualifiers = "w411dp-h900dp-xhdpi")
    fun vesselsLight() = shot("vessels_light", dark = false) { VesselGrid() }

    /** Four large ones, live, one of each rarity, just after a drink. */
    @Test fun vesselsLarge() = shot("vessels_large", dark = true, millis = 1200) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("mizu", "kenji", "forge", "mizu_legend").chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { id ->
                        VesselFill(Vessels.forBuddy(id), 0.62f, null, Modifier.size(width = 180.dp, height = 216.dp), bumpKey = 1)
                    }
                }
            }
        }
    }

    private companion object {
        val SYMBOLS = listOf(
            R.drawable.sym_home, R.drawable.sym_insights, R.drawable.sym_goals, R.drawable.sym_profile,
            R.drawable.sym_flame, R.drawable.sym_drop, R.drawable.sym_meals, R.drawable.sym_bell
        )
    }
}
