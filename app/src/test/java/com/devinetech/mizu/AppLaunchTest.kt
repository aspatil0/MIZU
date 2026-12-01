package com.devinetech.mizu

import android.app.Application
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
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

    @Test
    fun `a new user sees the splash and then onboarding`() {
        save(AppData())
        launch().use {
            waitForText("Welcome to Mizu")
            waitForSplashToEnd()
        }
    }

    @Test
    fun `every tab and settings page opens, and drinks are saved`() {
        save(ready)
        launch().use {
            waitForText("Hi, Asha")
            waitForSplashToEnd()

            rule.onNodeWithContentDescription("Add 250 millilitres of water").performClick()
            waitFor("the drink to be saved") { saved().todayLog()?.hydrationMl == 250 }

            rule.onNodeWithText("Crew").performClick()
            waitForText("Your crew")
            rule.onNodeWithText("Ranks").performClick()
            waitForText("Your path")
            rule.onNodeWithText("Dojo").performClick()
            waitForText("The Dojo")
            rule.onNodeWithText("History").performClick()
            waitForText("water drunk")
            rule.onAllNodesWithText("Today").filterToOne(isSelectable()).performClick()
            waitForText("Hi, Asha")

            rule.onNodeWithContentDescription("Settings").performClick()
            waitForText("FILL THEME")
            rule.onNodeWithText("Premium").performClick()
            waitForText("YOUR PACKAGE")
            rule.onNodeWithText("See packages").performClick()
            waitForText("Mizu Premium")
            // Not "Not now": it's below the fold here, so a simulated tap wouldn't reach it.
            rule.onNodeWithContentDescription("Close").performClick()
            waitFor("the packages to close") {
                rule.onAllNodesWithText("Mizu Premium").fetchSemanticsNodes().isEmpty()
            }
            rule.onNodeWithText("I have a code").performClick()
            waitForText("Enter your code")
            rule.onNodeWithContentDescription("Close").performClick()
            waitFor("the code screen to close") {
                rule.onAllNodesWithText("Enter your code").fetchSemanticsNodes().isEmpty()
            }
            rule.onNodeWithContentDescription("Back").performClick()
            waitForText("FILL THEME")
            rule.onNodeWithText("Reminders").performClick()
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
}
