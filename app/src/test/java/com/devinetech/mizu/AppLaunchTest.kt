package com.devinetech.mizu

import android.app.Application
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.devinetech.mizu.cloud.CloudSetup
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.GuidePage
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.theme.MizuColors
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Opens the real app, with its manifest, launch theme, splash and navigation. The screenshot
 * tests draw each screen on its own, so they can't catch a crash when the app starts.
 */
@RunWith(RobolectricTestRunner::class)
// Tall enough that nothing needs scrolling. performScrollTo() would never finish here: it waits
// for the scroll to move, but these tests move the clock themselves.
@Config(sdk = [34], qualifiers = "w411dp-h2400dp-xhdpi")
class AppLaunchTest {

    @get:Rule
    val rule = createEmptyComposeRule()

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = MizuRepository(app)

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        rule.mainClock.autoAdvance = false // the app animates forever
    }

    private fun save(data: AppData) = runBlocking { repo.update { data } }
    private fun saved() = runBlocking { repo.data.first() }
    private val ready = AppData(profile = sampleProfile, reminderIntroSeen = true).withToday()

    private fun launch(intent: Intent = Intent(app, MainActivity::class.java)) =
        ActivityScenario.launch<MainActivity>(intent)

    /** Keeps time moving until [condition] is true. Saved data loads on a background thread. */
    private fun waitFor(what: String, condition: () -> Boolean) {
        repeat(250) {
            rule.mainClock.advanceTimeBy(100)
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(20)
        }
        throw AssertionError("Timed out waiting for: $what")
    }

    private fun waitForText(text: String) =
        waitFor(text) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun waitForSplashToEnd() = waitFor("the splash to end") {
        rule.onAllNodesWithContentDescription("Mizu").fetchSemanticsNodes().isEmpty()
    }

    /**
     * Lets taps and animations finish. The clock alone isn't enough: state changes are also
     * delivered through the main thread's queue.
     */
    private fun settle() = repeat(15) {
        rule.mainClock.advanceTimeBy(100)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun SemanticsNodeInteraction.tap() {
        settle() // so the tap lands where the node ends up
        performClick()
        settle()
    }

    private fun tapText(text: String) = rule.onNodeWithText(text).tap()
    private fun tapLabel(label: String) = rule.onNodeWithContentDescription(label).tap()
    private fun goBack() = tapLabel("Back")

    @Test
    fun `a new user tries the guide, then continues as a guest`() {
        save(AppData())
        launch().use {
            waitForText(GuidePage.FILL.title)
            waitForSplashToEnd()
            tapText("Add a glass")
            waitForText("1 of 4 glasses")
            assertTrue("practice drinks aren't saved", saved().days.isEmpty())

            tapText("Next")
            waitForText("150 ml of tea has about 135 ml of water.")
            tapText("Coconut")
            waitForText("200 ml of coconut water has about 192 ml of water.")
            tapText("Next")
            waitForText(GuidePage.STREAKS.title)
            tapText("Next")
            waitForText(GuidePage.MEALS.title)
            tapText("Lunch")
            tapText("Get started")
            waitForText(TAGLINE)
            waitFor("the guide to be finished") { saved().introSeen }
            assertEquals(AppMode.NONE, saved().mode)

            tapText("Continue as guest")
            waitForText("Welcome to Mizu")
            assertEquals(AppMode.GUEST, saved().mode)
        }
        assertTrue("guests never start Firebase", FirebaseApp.getApps(app).isEmpty())
        // Closing the app before making a profile carries on from the same place.
        launch().use { waitForText("Welcome to Mizu") }
    }

    @Test
    fun `the guide can be skipped and reopened, and Back works`() {
        save(AppData())
        launch().use { activity ->
            waitForText(GuidePage.FILL.title)
            waitForSplashToEnd()
            tapText("Next")
            waitForText(GuidePage.DRINKS.title)
            pressBack(activity)
            waitForText(GuidePage.FILL.title)
            tapText("Skip")
            waitForText(TAGLINE)

            tapText("How Mizu works")
            waitForText(GuidePage.FILL.title)
            tapText("Next")
            waitForText(GuidePage.DRINKS.title)
            pressBack(activity)
            waitForText(GuidePage.FILL.title)
            pressBack(activity)
            waitForText(TAGLINE)

            // Back from profile setup returns to the three choices.
            tapText("Continue as guest")
            waitForText("Welcome to Mizu")
            pressBack(activity)
            waitForText(TAGLINE)
            assertEquals(AppMode.NONE, saved().mode)
        }
        // The guide doesn't open by itself again.
        launch().use { waitForText(TAGLINE) }
    }

    @Test
    fun `account buttons explain what's happening and don't start Firebase`() {
        save(AppData(introSeen = true))
        val title = if (CloudSetup.isConfigured(app)) "Accounts are coming soon" else "Cloud not configured"
        launch().use {
            waitForText(TAGLINE)
            waitForSplashToEnd()
            listOf("Create account", "Log in").forEach { button ->
                tapText(button)
                waitForText(title)
                tapText("Got it")
                waitFor("the message to close") { rule.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty() }
            }
        }
        assertTrue(FirebaseApp.getApps(app).isEmpty())
    }

    private fun pressBack(app: ActivityScenario<MainActivity>) {
        app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    @Test
    fun `every tab, page and menu opens, and drinks are saved`() {
        save(ready)
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()

            // Quick add, then the + button with another amount
            tapLabel("Add 250 millilitres of water")
            waitFor("the drink to be saved") { saved().todayLog()?.hydrationMl == 250 }
            Thread.sleep(WaterLimits.DEBOUNCE_MS + 100) // so it isn't taken for a double tap
            tapLabel("Add water")
            waitForText("ANOTHER AMOUNT")
            rule.onNode(hasSetTextAction()).performTextInput("300")
            tapText("Add")
            waitFor("the second drink to be saved") { saved().todayLog()?.hydrationMl == 550 }

            // Tea has its own sizes, and only its water counts
            Thread.sleep(WaterLimits.DEBOUNCE_MS + 100)
            tapText("Tea")
            tapLabel("Add 150 millilitres of tea, with about 135 millilitres of water")
            waitFor("the tea to be saved") { saved().todayLog()?.hydrationMl == 685 }
            waitForText("Undo Tea +135 ml (2 more)")
            tapLabel("How drinks count")
            waitForText("Tea with milk and sugar")
            tapText("Got it")
            waitFor("the drink guide to close") {
                rule.onAllNodesWithText("Tea with milk and sugar").fetchSemanticsNodes().isEmpty()
            }

            // Tabs
            tapText("History")
            waitForText("water drunk")
            tapText("Goals")
            waitForText("DISCIPLINE SCORE")
            tapText("Profile")
            waitForText("This week's leaderboard")

            // Pages. The subtitles are unique: the closed menu has the same titles.
            tapText("0 of 60 buddies")
            waitForText("Reach your water goal to collect today's buddy.")
            goBack()
            tapText("This week's leaderboard")
            waitForText("This week")
            goBack()
            tapText("Goals, look, fill theme and data")
            waitForText("LOOK")
            tapText("Dark")
            waitFor("dark mode") { saved().appTheme == AppTheme.DARK && MizuColors.isDark }
            tapText("See the welcome guide again")
            waitForText(GuidePage.FILL.title)
            tapText("Close")
            waitForText("LOOK")

            // Packages and codes
            tapText("Unlock more buddies, themes and extras")
            waitForText("YOUR PACKAGE")
            tapText("See packages")
            waitForText("Mizu Premium")
            tapLabel("Close")
            waitFor("the packages to close") {
                rule.onAllNodesWithText("Mizu Premium").fetchSemanticsNodes().isEmpty()
            }
            tapText("I have a code")
            waitForText("Enter your code")
            tapLabel("Close")
            waitFor("the code screen to close") {
                rule.onAllNodesWithText("Enter your code").fetchSemanticsNodes().isEmpty()
            }
            goBack() // to Settings
            waitForText("LOOK")
            goBack() // to Profile

            // The menu and the bell
            tapText("Home")
            waitForText("Hi Asha!")
            tapLabel("Menu")
            tapText("Meals")
            waitForText("Tap a box to log that meal and fill your bento")
            goBack()
            waitForText("Hi Asha!")
            rule.onNodeWithContentDescription("Updates", substring = true).tap()
            waitForText("Today's updates")
            tapText("Reminders are off")
            waitForText("Remind me")
        }
    }

    @Test
    fun `the + Meal button goes straight to that meal`() {
        save(ready)
        launch(Intent(app, MainActivity::class.java).putExtra(MainActivity.EXTRA_MEAL, "LUNCH")).use {
            waitForText("QUICK ADD")
            assertTrue(rule.onAllNodesWithText("Add to Lunch").fetchSemanticsNodes().isNotEmpty())
        }
    }

    private companion object {
        const val TAGLINE = "Drink. Fill your buddy. Build your streak."
    }
}
