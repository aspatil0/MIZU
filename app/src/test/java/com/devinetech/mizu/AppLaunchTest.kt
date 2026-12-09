package com.devinetech.mizu

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import android.app.Application
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudUser
import com.devinetech.mizu.cloud.Clouds
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.cloud.toCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Nudge
import com.devinetech.mizu.data.PendingSignUp
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.badgesWaiting
import com.devinetech.mizu.data.formatInterval
import com.devinetech.mizu.data.guestWarning
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.qualifyingBadges
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.theme.MizuColors
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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
    private val cloud = FakeCloud()
    private val realCloud = Clouds.create

    @After
    fun tearDown() {
        Clouds.create = realCloud
    }

    @Before
    fun setUp() {
        Clouds.create = { cloud }
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        rule.mainClock.autoAdvance = false // the app animates forever
    }

    /**
     * Saves [data]. Badges it already qualifies for count as earned long ago ([quietBadges]), so
     * their unlock screens don't cover the pages a test is visiting.
     */
    private fun save(data: AppData, quietBadges: Boolean = true) = runBlocking {
        repo.update {
            if (!quietBadges || data.profile == null) data
            else data.copy(badgesMigrated = true, badgeDates = data.badgeDates + data.qualifyingBadges().associateWith { 0L })
        }
    }
    private fun saved() = runBlocking { repo.data.first() }
    // Playful, the style these walk-throughs were written for. FocusOffer and Focus have their own tests.
    private val ready = AppData(
        profile = sampleProfile, reminderIntroSeen = true, mode = AppMode.ACCOUNT,
        account = Account("uid", "asha@example.com", 1L), style = AppStyle.PLAYFUL
    ).withToday()

    private fun launch(intent: Intent = Intent(app, MizuActivity::class.java)) =
        ActivityScenario.launch<MizuActivity>(intent)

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
            waitForText(INTRO_SIP)
            waitForSplashToEnd()
            tapText("+250 ml")
            assertTrue("practice drinks aren't saved", saved().days.isEmpty())

            tapText("Continue")
            waitForText(INTRO_STYLES)
            tapText("Playful")
            tapText("Continue")
            waitForText(INTRO_MATTERS)
            tapText("Continue")
            waitForText(INTRO_WAY)
            waitForText("I already have an account")
            assertEquals("the pick isn't saved", null, saved().style)
            assertTrue("practice drinks aren't saved", saved().days.isEmpty())
            tapText("Get started")
            waitForText(TAGLINE)
            waitFor("the guide to be finished") { saved().introSeen }
            assertEquals(AppMode.NONE, saved().mode)

            continueAsGuest()
            assertEquals(AppMode.GUEST, saved().mode)
        }
        // Closing the app before making a profile carries on from the same place.
        launch().use {
            waitForText("About you")
            waitForSplashToEnd()
            type("Your name", "Asha")
            type("Age", "12") // guests can be any age
            type("Height (cm)", "150")
            type("Weight (kg)", "40")
            tapText("Next")
            waitForText("Your goal")
            assertTrue("no weight goals in kid mode", rule.onAllNodesWithText("Lose fat").fetchSemanticsNodes().isEmpty())
            tapText("Next")
            // Focus is chosen already: someone new starts with it. Light or dark and the icon too.
            waitForText("Choose your style")
            waitForText("You can change all of this later in Profile › Appearance.")
            tapText("Dark")
            tapText("Living icon")
            tapText("Start my journey")
            waitForText("Log water")
            waitForText("Guest")
            assertEquals(AppStyle.FOCUS, saved().style)
            assertEquals(AppTheme.DARK, saved().appTheme)
            assertEquals(true, saved().livingIcon)
        }
        assertTrue("guests never use the cloud", cloud.calls.isEmpty())
        assertTrue(FirebaseApp.getApps(app).isEmpty())
    }

    @Test
    fun `a new badge shows its unlock screen, and closing it is remembered`() {
        save(ready.copy(badgesMigrated = true), quietBadges = false)
        launch().use {
            waitForText("You earned a badge! 🏅")
            waitForSplashToEnd()
            assertTrue(saved().badgeDates.isNotEmpty())
            // Settles first, then taps whatever button is showing right then: the screens change
            // as each one closes, so one found before settling may already be gone.
            repeat(12) {
                settle()
                val button = listOf("Next badge", "Skip").firstOrNull {
                    rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty()
                }
                if (button != null) runCatching { rule.onAllNodesWithText(button).onFirst().performClick() }
            }
            settle()
            waitFor("every badge screen to close") { !saved().badgesWaiting }
            assertTrue(rule.onAllNodesWithText("You earned a badge! 🏅").fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun `the guide can be skipped and reopened, and Back works`() {
        save(AppData())
        launch().use { activity ->
            waitForText(INTRO_SIP)
            waitForSplashToEnd()
            tapText("Continue")
            waitForText(INTRO_STYLES)
            pressBack(activity)
            waitForText(INTRO_SIP)
            tapText("Skip")
            waitForText(TAGLINE)

            tapText("How Mizu works")
            waitForText(INTRO_SIP)
            tapText("Continue")
            waitForText(INTRO_STYLES)
            pressBack(activity)
            waitForText(INTRO_SIP)
            pressBack(activity)
            waitForText(TAGLINE)

            // Back from profile setup returns to the three choices.
            continueAsGuest()
            pressBack(activity)
            waitForText(TAGLINE)
            assertEquals(AppMode.NONE, saved().mode)

            // The warning offers an account instead.
            tapText("Continue as guest")
            waitForText(guestWarning(canCreateAccount = true))
            tapText("Create account instead")
            waitForText("Create your account")
            assertEquals(AppMode.NONE, saved().mode)
        }
        // The guide doesn't open by itself again.
        launch().use { waitForText(TAGLINE) }
    }

    @Test
    fun `without the Firebase file, account buttons explain instead of crashing`() {
        cloud.isConfigured = false
        save(AppData(introSeen = true))
        launch().use {
            waitForText(TAGLINE)
            waitForSplashToEnd()
            listOf("Create account", "Log in").forEach { button ->
                tapText(button)
                waitForText("Cloud not configured")
                tapText("Got it")
                waitFor("the message to close") {
                    rule.onAllNodesWithText("Cloud not configured").fetchSemanticsNodes().isEmpty()
                }
            }
        }
        assertTrue(cloud.calls.isEmpty())
    }

    private fun type(label: String, text: String) {
        settle()
        rule.onNode(hasSetTextAction() and hasText(label)).performTextReplacement(text)
        settle()
    }

    @Test
    fun `someone over 18 can sign up, and their profile is saved first`() {
        save(AppData(introSeen = true))
        launch().use {
            waitForText(TAGLINE)
            waitForSplashToEnd()
            tapText("Create account")
            waitForText("Create your account")
            tapText("Next")
            waitFor("the errors") { rule.onAllNodes(hasText("Please enter your email.")).fetchSemanticsNodes().isNotEmpty() }
            type("Your name", "Asha")
            type("Email", "asha@example.com")
            type("Password", "river-Lotus42")
            type("Confirm password", "river-Lotus42")
            tapText("I agree to the Privacy Policy")
            tapText("Next")

            waitForText("About you")
            type("Age", "17")
            tapText("Next")
            waitForText("Continue as guest")
            assertTrue("nothing is sent for a minor", cloud.calls.isEmpty())
            tapText("Go back")
            type("Age", "24")
            type("Height (cm)", "162")
            type("Weight (kg)", "58")
            tapText("Next")

            waitForText("Your goal")
            tapText("Gain muscle")
            tapText("Next")
            waitForText("Choose your style")
            tapText("Playful")
            assertTrue("nothing is sent before the last step", cloud.calls.isEmpty())
            cloud.failures["createProfile"] = CloudError.NO_INTERNET
            tapText("Create account")
            waitForText("Try again")
            assertEquals(AppMode.NONE, saved().mode)

            cloud.failures.clear()
            tapText("Try again")
            waitForText("Hi Asha!")
            assertEquals(AppMode.ACCOUNT, saved().mode)
            assertEquals(Goal.BUILD, cloud.profiles.getValue("uid-asha@example.com").goal)
            assertEquals(AppStyle.PLAYFUL, saved().style)
        }
        assertTrue("tests never use the real Firebase", FirebaseApp.getApps(app).isEmpty())
    }

    @Test
    fun `an unfinished sign-up carries on when the app opens`() {
        val email = "asha@example.com"
        cloud.user = CloudUser("uid", email)
        save(AppData(introSeen = true, pendingSignUp = PendingSignUp(email, sampleProfile, 1L, "uid")))
        launch().use {
            waitForText("Hi Asha!")
            assertEquals(sampleProfile, cloud.profiles["uid"])
            assertEquals("uid", saved().account?.uid)
        }
    }

    private val email = "asha@example.com"
    private val password = "river-Lotus42"

    /** An account in the cloud. It's signed in on this phone too if [signedIn] is true. */
    private fun withAccount(signedIn: Boolean) {
        cloud.passwords[email] = password
        cloud.profiles["uid-$email"] = sampleProfile
        val new = AppData(introSeen = true, reminderIntroSeen = true)
        if (signedIn) {
            cloud.user = CloudUser("uid-$email", email)
            save(
                new.copy(
                    profile = sampleProfile, mode = AppMode.ACCOUNT, account = Account("uid-$email", email, 1L)
                ).withToday()
            )
        } else {
            save(new)
        }
    }

    private fun openAccount() {
        waitForText("Hi Asha!")
        waitForSplashToEnd()
        tapText("Profile")
        tapText(email)
        waitForText("Change password")
    }

    @Test
    fun `someone can reset their password and log in`() {
        withAccount(signedIn = false)
        launch().use {
            waitForText(TAGLINE)
            waitForSplashToEnd()
            tapText("Log in")
            waitForText("Welcome back!")
            type("Email", email)
            type("Password", "wrong-Password1")
            tapText("Log in")
            waitForText(CloudError.WRONG_LOGIN.message)
            tapText("Forgot password?")
            waitFor("the reset email") { cloud.resets == listOf(email) }
            type("Password", password)
            tapText("Log in")
            waitForText("Hi Asha!")
            assertEquals(AppMode.ACCOUNT, saved().mode)
            waitFor("crash reports to start") { "setCrashReports true" in cloud.calls }
        }
    }

    @Test
    fun `an account user can change their password`() {
        withAccount(signedIn = true)
        launch().use {
            openAccount()
            tapText("Change password")
            type("Current password", password)
            type("New password", "cloud-Maple77")
            type("Confirm new password", "cloud-Maple77")
            tapText("Save new password")
            waitForText("Your password has been changed ✓")
            assertEquals("cloud-Maple77", cloud.passwords[email])
        }
    }

    @Test
    fun `logging out returns to the Welcome screen and keeps the cloud copy`() {
        withAccount(signedIn = true)
        launch().use {
            openAccount()
            tapText("Log out")
            waitForText("Log out?")
            rule.onAllNodesWithText("Log out").onLast().tap()
            waitForText(TAGLINE)
            assertEquals(AppMode.NONE, saved().mode)
            waitFor("crash reports to stop") { "setCrashReports false" in cloud.calls }
            assertEquals(sampleProfile, cloud.profiles["uid-$email"])
        }
    }

    @Test
    fun `logging in restores everything before Home opens`() {
        withAccount(signedIn = false)
        val today = AppData(profile = sampleProfile).withToday().logWater(DRINKS.first(), 750, 1L)
        cloud.days["uid-$email"] = today.days.mapValues { it.value.toCloud() }
        cloud.states["uid-$email"] = today.toCloudState(1L)
        launch().use {
            waitForText(TAGLINE)
            waitForSplashToEnd()
            tapText("Log in")
            type("Email", email)
            type("Password", password)
            tapText("Log in")
            waitForText("Hi Asha!")
            assertEquals(750, saved().todayLog()!!.hydrationMl)
            openAccount()
            waitForText(SyncStatus.SAVED.label)
        }
    }

    @Test
    fun `logging out warns first if something isn't in the cloud`() {
        withAccount(signedIn = true)
        cloud.isOnline = false
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapLabel("Add 250 millilitres of water")
            waitFor("the drink to be saved") { saved().todayLog()?.hydrationMl == 250 }
            openAccount()
            tapText("Log out")
            rule.onAllNodesWithText("Log out").onLast().tap()
            waitForText("Not everything is saved")
            assertEquals(250, saved().todayLog()!!.hydrationMl)
            cloud.isOnline = true
            tapText("Try again")
            waitForText(TAGLINE)
            assertEquals(250L, cloud.states.getValue("uid-$email").let { (it["stats"] as Map<*, *>)["totalMl"] })
        }
    }

    @Test
    fun `deleting an account removes it and returns to the Welcome screen`() {
        withAccount(signedIn = true)
        launch().use {
            openAccount()
            tapText("Delete my account")
            waitForText("Delete your account?")
            type("Password", password)
            tapText("Delete for good")
            waitForText(TAGLINE)
            assertTrue(cloud.profiles.isEmpty() && cloud.passwords.isEmpty())
        }
    }

    @Test
    fun `an account user can join the leaderboard, then hide`() {
        withAccount(signedIn = true)
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapText("Profile")
            tapText("This week's leaderboard")
            waitForText("Choose a nickname to join")
            waitForText("No one here yet. Invite your friends!")
            assertTrue(cloud.board.isEmpty())
            rule.onAllNodes(isSelectable()).onFirst().tap()
            tapText("Join the leaderboard")
            waitFor("the entry") { cloud.board.isNotEmpty() }
            val nickname = saved().nickname
            assertEquals(nickname, cloud.board.getValue("uid-$email").name)
            waitForText("You're $nickname")

            tapText("Hide me")
            waitFor("the entry to be deleted") { cloud.board.isEmpty() }
            waitForText("You're hidden")
        }
    }

    @Test
    fun `a custom reminder time can be set`() {
        save(
            ready.copy(premium = Premium.PRO, reminders = ReminderSettings(enabled = true, intervalMin = 60))
        )
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapText("Profile")
            tapText("On, every ${formatInterval(60)}")
            waitForText("REMIND ME EVERY")
            tapText("Custom")
            type("Minutes", "45")
            tapText("Save")
            waitFor("the new time to be saved") { saved().reminders.intervalMin == 45 }
        }
    }

    /** Reads the warning, then starts guest mode. */
    private fun continueAsGuest() {
        tapText("Continue as guest")
        waitForText(guestWarning(canCreateAccount = true))
        assertEquals("not before the warning", AppMode.NONE, saved().mode)
        rule.onAllNodesWithText("Continue as guest").onLast().tap()
        waitForText("About you")
    }

    private fun guest(age: Int = 24) = AppData(
        profile = sampleProfile.copy(age = age), introSeen = true, reminderIntroSeen = true, mode = AppMode.GUEST
    ).withToday()

    @Test
    fun `a guest can back up everything from the locked Dojo`() {
        save(guest())
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapText("Profile")
            tapText("This week's leaderboard")
            waitForText("Create an account to join the leaderboard")
            tapText("Create account")
            waitForText("Back up my progress")
            type("Email", email)
            type("Password", password)
            type("Confirm password", password)
            tapText("I agree to the Privacy Policy")
            tapText("Create account")
            waitForText("All your progress is now safe in the cloud ✓")
            assertEquals(AppMode.ACCOUNT, saved().mode)
            assertEquals(saved().days.keys, cloud.days.getValue("uid-$email").keys)
            tapText("Continue")
            waitFor("the success screen to be finished") { !saved().showBackedUp }
        }
    }

    /** Someone who used Mizu before accounts existed. */
    private fun existing(age: Int = 24) = guest(age).copy(mode = AppMode.NONE, introSeen = false)
        .logWater(DRINKS.first(), 500, 1L)

    @Test
    fun `an existing user can carry on as a guest with everything still there`() {
        val before = existing()
        save(before)
        launch().use {
            waitForText("Create an account to back up your progress")
            waitForSplashToEnd()
            tapText("Continue as guest")
            waitForText(guestWarning(canCreateAccount = true))
            assertEquals("not before the warning", AppMode.NONE, saved().mode)
            rule.onAllNodesWithText("Continue as guest").onLast().tap()
            waitForText("Hi Asha!")
            assertEquals(AppMode.GUEST, saved().mode)
            assertEquals(before.days, saved().days)
        }
        assertTrue(cloud.calls.isEmpty())
        launch().use { waitForText("Hi Asha!") } // it's only asked once
    }

    @Test
    fun `an existing user can create an account, and everything is uploaded first`() {
        val before = existing()
        save(before)
        launch().use {
            waitForText("Create an account to back up your progress")
            waitForSplashToEnd()
            tapText("Create account")
            waitForText("Back up my progress")
            type("Email", email)
            type("Password", password)
            type("Confirm password", password)
            tapText("I agree to the Privacy Policy")
            tapText("Create account")
            waitForText("All your progress is now safe in the cloud ✓")
            assertEquals(before.days.mapValues { it.value.toCloud() }, cloud.days.getValue("uid-$email"))
            assertEquals(before.days, saved().days)
        }
    }

    @Test
    fun `an existing user under 18 is only offered guest mode`() {
        save(existing(age = 12))
        launch().use {
            waitForText(guestWarning(canCreateAccount = false))
            waitForSplashToEnd()
            assertTrue(rule.onAllNodesWithText("Create account").fetchSemanticsNodes().isEmpty())
            assertTrue(rule.onAllNodesWithText("I already have an account").fetchSemanticsNodes().isEmpty())
            tapText("Continue as guest")
            waitForText("Hi Asha!")
        }
        assertTrue(cloud.calls.isEmpty())
    }

    @Test
    fun `a guest can log in to their own account, and both sets of progress are kept`() {
        cloud.passwords[email] = password
        cloud.profiles["uid-$email"] = sampleProfile
        val other = AppData(profile = sampleProfile).withToday().logWater(DRINKS.first(), 750, 2L)
        cloud.days["uid-$email"] = other.days.mapValues { it.value.toCloud() }
        save(guest().logWater(DRINKS.first(), 500, 1L))
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapText("Profile")
            tapText("This week's leaderboard")
            tapText("Create account")
            waitForText("Back up my progress")
            type("Email", email)
            type("Password", password)
            type("Confirm password", password)
            tapText("I agree to the Privacy Policy")
            tapText("Create account")
            waitForText(CloudError.EMAIL_IN_USE.message)
            tapText("Log in")
            waitForText("The progress on this phone will be added to your account.")
            type("Password", password)
            tapText("Log in")
            waitFor("the login") { saved().mode == AppMode.ACCOUNT }
            assertEquals(1250, saved().todayLog()!!.hydrationMl)
        }
    }

    @Test
    fun `if a login stops working, someone can log in again and nothing is lost`() {
        withAccount(signedIn = true)
        cloud.user = null
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapLabel("Add 250 millilitres of water")
            waitFor("the drink to be saved") { saved().todayLog()?.hydrationMl == 250 }
            it.onActivity { activity -> ViewModelProvider(activity)[MizuViewModel::class.java].syncNow() }
            openAccount()
            waitForText(SyncStatus.SIGNED_OUT.label)
            tapText("Log in again")
            type("Password", password)
            tapText("Continue")
            waitForText("You're logged in again ✓")
            waitForText(SyncStatus.SAVED.label)
            assertEquals(250, saved().todayLog()!!.hydrationMl)
            assertEquals(1, cloud.days.getValue("uid-$email").size)
        }
    }

    @Test
    fun `a guest needs an account for Premium`() {
        save(guest())
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapText("Profile")
            tapText("Packages and codes")
            waitForText("YOUR PACKAGE")
            tapText("I have a code")
            waitForText("Premium needs an account")
            tapText("Not now")
            tapText("See packages")
            waitForText("Mizu Premium")
            tapText("Get Premium")
            waitForText("Premium needs an account")
            tapText("Create account")
            waitForText("Back up my progress")
        }
        assertTrue(cloud.calls.isEmpty())
    }

    @Test
    fun `a guest under 18 is never offered an account`() {
        save(guest(age = 17).copy(collected = listOf("mizu")))
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapText("Profile")
            tapText("This week's leaderboard")
            waitForText("The leaderboard needs an account")
            assertTrue(rule.onAllNodesWithText("Create account").fetchSemanticsNodes().isEmpty())
            goBack()
            tapText("Goals, language, reminders and data")
            waitForText(guestWarning(canCreateAccount = false))
            assertTrue(rule.onAllNodesWithText("Create a free account").fetchSemanticsNodes().isEmpty())
        }
        assertTrue(cloud.calls.isEmpty())
    }

    @Test
    fun `a guest gets one reminder after their first buddy, and only once`() {
        save(guest().copy(collected = listOf("mizu")))
        val text = "Don't lose Mizu! Create an account to keep your crew safe."
        launch().use {
            waitForText(text)
            waitFor("it to be remembered") { Nudge.FIRST_BUDDY.name in saved().nudgesSeen }
            tapText("Not now")
        }
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            settle()
            assertTrue(rule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty())
        }
    }

    // Settings is taller than the usual test screen, and these tests can't scroll.
    @Test
    @Config(qualifiers = "w411dp-h3400dp-xhdpi")
    fun `leaving guest mode warns first, then deletes everything`() {
        save(guest())
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()
            tapText("Profile")
            tapText("Goals, language, reminders and data")
            waitForText("Back up my progress")
            tapText("Leave guest mode")
            waitForText("Delete all your progress?")
            tapText("Cancel")
            assertEquals(sampleProfile, saved().profile)
            tapText("Leave guest mode")
            tapText("Delete everything")
            waitForText(TAGLINE)
            assertTrue(saved().days.isEmpty())
            assertEquals(AppMode.NONE, saved().mode)
        }
    }

    private fun pressBack(app: ActivityScenario<MizuActivity>) {
        app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    @Test
    fun `every tab, page and menu opens, and drinks are saved`() {
        save(ready)
        launch().use {
            waitForText("Hi Asha!")
            waitForSplashToEnd()

            // Home suggests the other style once; closing the note is an answer, so it stays gone.
            waitForText("Try our Pro style, in light or dark mode.")
            tapLabel("Close the suggestion")
            waitFor("the note to be answered") { "FOCUS" in saved().triedStyles }
            // Saved first, then the screen redraws: wait for the note to go rather than checking at once.
            waitFor("the note to go") { rule.onAllNodesWithText("Try our Pro style, in light or dark mode.").fetchSemanticsNodes().isEmpty() }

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

            // Tabs. History is now the last section of Goals; the Island has its place in the bar.
            tapText("Island")
            waitForText("Choose your crew")
            tapText("Goals")
            waitForText("DISCIPLINE SCORE")
            tapText("Profile")
            waitForText("This week's leaderboard")

            // Pages. The subtitles are unique: the closed menu has the same titles.
            tapText("0 of 60 buddies")
            waitForText("Reach your water goal to collect today's buddy.")
            goBack()
            tapText("This week's leaderboard")
            waitForText("Choose a nickname to join")
            goBack()
            tapText("Goals, language, reminders and data")
            waitForText("Read the Privacy Policy")
            assertTrue("no Testing section", rule.onAllNodesWithText("TESTING").fetchSemanticsNodes().isEmpty())
            tapText("See the welcome guide again")
            waitForText(INTRO_SIP)
            tapText("Close")
            waitForText("Read the Privacy Policy")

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
            waitForText("Read the Privacy Policy")
            goBack() // to Profile

            // Appearance: the style, light or dark, the app icon and the fill theme
            tapText("Style, light or dark, app icon and fill")
            waitForText("STYLE AND THEME")
            tapText("Dark")
            waitFor("dark mode") { saved().appTheme == AppTheme.DARK && MizuColors.isDark }
            goBack()
            waitForText("This week's leaderboard")

            // The Streak Calendar ("Current streak N" is its row's subtitle)
            rule.onNodeWithText("Current streak ", substring = true).tap()
            waitForText("Current record")
            waitForText("Drink water")
            goBack()
            waitForText("This week's leaderboard")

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
    fun `an existing user is offered Focus once, every Focus tab opens, and switching keeps everything`() {
        val before = ready.copy(style = null).logWater(DRINKS.first(), 500, 1L)
        save(before)
        launch().use {
            waitForText("Try the new Pro style")
            waitForSplashToEnd()
            tapText("Try Pro")
            waitForText("Log water")
            assertEquals(AppStyle.FOCUS, saved().style)
            assertEquals(before.collected, saved().collected)
            assertEquals(500, saved().todayLog()?.hydrationMl)

            tapText("Log water") // adds the stepper's 250 ml
            waitFor("the drink to be saved") { saved().todayLog()?.hydrationMl == 750 }
            tapText("Stats")
            waitForText("Consistency")
            // Mori, the forest: its tab and the Grove shop.
            tapText("Mori")
            waitForText("How Mori grows")
            tapText("Shop")
            waitForText("Grove shop")
            goBack()
            waitForText("How Mori grows")
            tapText("Crew")
            waitForText("Avatars")
            tapText("Ranks")
            waitForText("Current streak")
            // The tab, not the "You" in the ranks list.
            rule.onNode(hasText("You") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).tap()
            waitForText("best streak")
            assertTrue("Focus hides the buddies", rule.onAllNodesWithText("0 of 60 buddies").fetchSemanticsNodes().isEmpty())
            rule.onNodeWithText("Current streak ", substring = true).tap()
            waitForText("Current record")
            goBack()
            waitForText("best streak")

            // Back to Playful in Settings: nothing is lost, and the offer doesn't come back.
            tapText("Style, light or dark, app icon and fill")
            waitForText("Style and theme") // Pro writes labels in sentence case
            tapText("Playful")
            waitFor("Playful") { saved().style == AppStyle.PLAYFUL && !MizuColors.isFocus }
            assertEquals(750, saved().todayLog()?.hydrationMl)
            goBack()
            tapText("Home")
            waitForText("Hi Asha!")
            assertTrue(rule.onAllNodesWithText("Try the new Pro style").fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun `the + Meal button goes straight to that meal`() {
        save(ready)
        launch(Intent(app, MizuActivity::class.java).putExtra(MizuActivity.EXTRA_MEAL, "LUNCH")).use {
            waitForText("QUICK ADD")
            assertTrue(rule.onAllNodesWithText("Add to Lunch").fetchSemanticsNodes().isNotEmpty())

            tapText("🍛 Build a thali")
            waitForText("Add thali to Lunch")
            tapLabel("More curd")
            tapText("Add thali to Lunch")
            waitFor("the thali") { saved().todayLog()?.meals.orEmpty().isNotEmpty() }
            val meal = saved().todayLog()!!.meals.single()
            assertEquals(MealType.LUNCH, meal.type)
            assertEquals("Thali (dal, rice, 2× roti, sabzi, salad, curd)", meal.name)
            waitForText("QUICK ADD")
        }
    }

    private companion object {
        const val TAGLINE = "Drink. Fill your buddy. Build your streak."
        const val INTRO_SIP = "Log water in one tap. Your avatar fills as you drink, and every goal earns score, streaks and badges."
        const val INTRO_STYLES = "Pro keeps it calm and minimal. Playful brings cute buddies and colour. Same features in both."
        const val INTRO_MATTERS = "A few facts about the water in you, from public science sources."
        const val INTRO_WAY = "Mizu turns drinking water and eating right into a daily streak you're proud of. Build the habit, collect your crew, rise from Recruit to Legend."
    }
}
