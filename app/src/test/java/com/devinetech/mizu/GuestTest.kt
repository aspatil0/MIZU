package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.AccountManager
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.toCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.GuidePage
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Nudge
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.StartStep
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.asGuest
import com.devinetech.mizu.data.badges
import com.devinetech.mizu.data.canCreateAccount
import com.devinetech.mizu.data.guestWarning
import com.devinetech.mizu.data.guestWarningTxt
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.nextNudge
import com.devinetech.mizu.data.nudgeText
import com.devinetech.mizu.data.points
import com.devinetech.mizu.data.startStep
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.textTxt
import com.devinetech.mizu.data.titleTxt
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withNudgeSeen
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.data.withUnlocks
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** Guest mode, the reminders to back up, and turning a guest into an account user. */
@RunWith(RobolectricTestRunner::class)
class GuestTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = MizuRepository(app)
    private val cloud = FakeCloud()
    private val accounts = AccountManager(repo, cloud) { 1000L }

    private val email = "asha@example.com"
    private val uid = "uid-$email"
    private val water = DRINKS.first()

    private fun saved() = runBlocking { repo.data.first() }
    private fun save(data: AppData) = runBlocking { repo.update { data } }
    private fun upgrade() = runBlocking { accounts.signUp(email, "river-Lotus42", saved().profile!!) }

    private val guest = AppData(profile = sampleProfile, introSeen = true).asGuest().withToday().withUnlocks(1L)

    /** A guest with some finished days before today, newest last. */
    private fun guestWith(days: Int): AppData {
        val today = LocalDate.parse(guest.todayKey())
        val past = (days downTo 1).associate { ago ->
            val date = today.minusDays(ago.toLong()).toString()
            date to DayLog(
                date, "mizu", 2000, 1900,
                water = listOf(WaterEntry(ago.toLong(), 400L - ago, "water", 2000, 2000)),
                goalReachedAt = 500L - ago // older days have earlier times
            )
        }
        return guest.copy(days = past + guest.days)
    }

    @Before
    fun setUp() {
        save(AppData())
    }

    // ---------- Who can have an account ----------

    @Test
    fun `only adults without an account are offered one`() {
        assertTrue(guest.canCreateAccount)
        assertFalse(guest.copy(profile = sampleProfile.copy(age = 17)).canCreateAccount)
        assertFalse(guest.copy(mode = AppMode.ACCOUNT).canCreateAccount)
        assertTrue("create a free account" in guestWarning(canCreateAccount = true).lowercase())
        assertFalse("account" in guestWarning(canCreateAccount = false))
        // The screens show these, and the English must stay the same as guestWarning().
        listOf(true, false).forEach { assertEquals(guestWarning(it), guestWarningTxt(it).en()) }
        GuidePage.entries.forEach {
            assertEquals(it.title, it.titleTxt.en())
            assertEquals(it.text, it.textTxt.en())
            assertEquals(it.focusTitle, it.titleTxt(focus = true).en())
            assertEquals(it.focusText, it.textTxt(focus = true).en())
        }
    }

    // ---------- Reminders ----------

    @Test
    fun `the first buddy and a 3-day streak each remind a guest once`() {
        assertNull(guest.nextNudge())
        val first = guest.copy(collected = listOf("mizu"))
        assertEquals(Nudge.FIRST_BUDDY, first.nextNudge())
        assertEquals("Don't lose Mizu! Create an account to keep your crew safe.", first.nudgeText(Nudge.FIRST_BUDDY).en())
        val seen = first.withNudgeSeen(Nudge.FIRST_BUDDY)
        assertNull(seen.nextNudge())
        assertEquals(seen, seen.withNudgeSeen(Nudge.FIRST_BUDDY))

        assertNull(guestWith(days = 2).nextNudge())
        val streak = guestWith(days = 3)
        assertEquals(Nudge.STREAK, streak.nextNudge())
        assertEquals(
            "Your 3-day streak is worth protecting 🔥 Back it up for free.", streak.nudgeText(Nudge.STREAK).en()
        )
        assertNull(streak.withNudgeSeen(Nudge.STREAK).nextNudge())
    }

    @Test
    fun `reminders wait for celebrations, and never reach minors or account users`() {
        val ready = guestWith(days = 3).copy(collected = listOf("mizu"))
        assertNull(ready.copy(pendingReveals = listOf("mizu")).nextNudge())
        assertNull(ready.copy(profile = sampleProfile.copy(age = 17)).nextNudge())
        assertNull(ready.copy(mode = AppMode.ACCOUNT).nextNudge())
    }

    // ---------- Dates ----------

    @Test
    fun `new buddies and badges get today's date`() {
        val goal = guest.todayLog()!!.waterGoalMl
        val id = guest.todayLog()!!.characterId
        val d = guest.logWater(water, goal, 9_000L)
        assertEquals(mapOf(id to 9_000L), d.buddyDates)
        assertEquals(9_000L, d.badgeDates["first_sip"])
        assertEquals("a date never changes", d.badgeDates["first_sip"], d.withUnlocks(99_000L).badgeDates["first_sip"])
    }

    @Test
    fun `older dates come from the history or stay unknown`() {
        val old = guestWith(days = 2).copy(
            collected = listOf("mizu", "botto"), buddyDates = emptyMap(), badgeDates = emptyMap(), datesKept = false
        ).withUnlocks(9_000L)
        assertEquals("the first day it was collected", 498L, old.buddyDates["mizu"])
        assertEquals(0L, old.buddyDates["botto"])
        assertEquals(0L, old.badgeDates["first_sip"])
        assertTrue(old.datesKept)
    }

    @Test
    fun `undoing a drink never takes a badge away`() {
        val undone = guest.logWater(water, 250, 9_000L).undoWater(9_500L)
        assertEquals(0, undone.todayLog()!!.hydrationMl)
        assertTrue(undone.badges().first { it.id == "first_sip" }.earned)
    }

    // ---------- What's uploaded ----------

    @Test
    fun `a day is uploaded with every detail`() {
        val day = guest.logWater(water, 250, 9_000L).logMeal(MealType.LUNCH, "Dal", 180, 9, 9_500L).todayLog()!!
        val doc = day.toCloud()
        val drink = day.water.single()
        val meal = day.meals.single()
        assertEquals(
            listOf(
                mapOf("id" to drink.id, "time" to 9_000L, "drinkId" to "water", "ml" to 250L, "hydrationMl" to 250L)
            ),
            doc["water"]
        )
        assertEquals(
            listOf(
                mapOf(
                    "id" to meal.id, "time" to 9_500L, "type" to "LUNCH", "name" to "Dal",
                    "kcal" to 180L, "proteinG" to 9L
                )
            ),
            doc["meals"]
        )
        assertEquals(day.waterGoalMl.toLong(), doc["waterGoalMl"])
        assertEquals(day.kcalGoal.toLong(), doc["kcalGoal"])
        assertEquals(day.characterId, doc["characterId"])
        assertEquals(false, doc["goalReached"])
        assertEquals(day.points().toLong(), doc["points"])
        assertTrue(doc.containsKey("goalReachedAt") && doc["goalReachedAt"] == null)
    }

    @Test
    fun `settings, the package, stats, badges and buddies are uploaded`() {
        val d = guestWith(days = 3).copy(
            collected = listOf("mizu"), premium = Premium.PRO, fillTheme = FillTheme.TREE
        ).withUnlocks(9_000L)
        val state = d.toCloudState(7L)
        assertEquals("PRO", state["premium"])
        assertEquals(listOf("mizu"), state["collected"])
        assertEquals(d.buddyDates, state["buddyDates"])
        assertEquals(d.badgeDates, state["badges"])
        assertEquals(mapOf("currentStreak" to 3L, "bestStreak" to 3L, "totalMl" to 6000L), state["stats"])
        assertEquals(d.todayLog()!!.characterId, state["currentBuddy"])
        assertEquals(7L, state["lastSyncAt"])
        val settings = state["settings"] as Map<*, *>
        assertEquals("TREE", settings["fillTheme"])
        assertEquals(60L, (settings["reminders"] as Map<*, *>)["intervalMin"])
    }

    // ---------- Guest to account ----------

    @Test
    fun `everything is uploaded before the switch, and nothing on the phone is lost`() {
        val before = guestWith(days = 5).copy(collected = listOf("mizu"), premium = Premium.STARTER)
        save(before)
        assertNull(upgrade())
        assertEquals(
            listOf("signOut", "signUp", "currentUser", "createProfile", "saveProgress", "sendVerificationEmail"),
            cloud.calls
        )
        assertEquals(before.days.mapValues { it.value.toCloud() }, cloud.days.getValue(uid))
        assertEquals("STARTER", cloud.states.getValue(uid)["premium"])

        val after = saved()
        assertEquals(AppMode.ACCOUNT, after.mode)
        assertEquals(before.days, after.days)
        assertEquals(before.collected, after.collected)
        assertEquals(before.premium, after.premium)
        assertEquals(StartStep.BACKED_UP, after.startStep)
        assertEquals(StartStep.HOME, after.copy(showBackedUp = false).startStep)
    }

    @Test
    fun `after creating an account, a guest gets everything back on a new phone`() {
        save(
            guestWith(days = 5).copy(premium = Premium.STARTER, fillTheme = FillTheme.TREE)
                .logWater(water, 250, 1_000L).logMeal(MealType.LUNCH, "Dal", 180, 9, 2_000L)
        )
        assertNull(upgrade())
        val before = saved()

        // A new phone: nothing saved, and not signed in.
        save(AppData(introSeen = true))
        cloud.user = null
        assertNull(runBlocking { accounts.logIn(email, "river-Lotus42") })
        val after = saved()
        assertEquals(AppMode.ACCOUNT, after.mode)
        assertEquals(6, after.days.size)
        assertEquals(before.days, after.days)
        assertEquals(before.profile, after.profile)
        assertEquals(before.collected, after.collected)
        assertEquals(before.buddyDates, after.buddyDates)
        assertEquals(before.badgeDates, after.badgeDates)
        assertEquals(Premium.STARTER, after.premium)
        assertEquals(FillTheme.TREE, after.fillTheme)
        assertEquals(5, after.streak().days)
    }

    @Test
    fun `a brand new account has nothing to upload and no success screen`() {
        assertNull(runBlocking { accounts.signUp(email, "river-Lotus42", sampleProfile) })
        assertFalse("saveProgress" in cloud.calls)
        assertEquals(StartStep.HOME, saved().startStep)
    }

    @Test
    fun `if the upload fails, the guest keeps everything and can try again`() {
        val before = guestWith(days = 5)
        save(before)
        cloud.failures["saveProgress"] = CloudError.NO_INTERNET
        assertEquals(CloudError.NO_INTERNET, upgrade())
        assertEquals(AppMode.GUEST, saved().mode)
        assertEquals(before.days, saved().days)
        assertEquals(StartStep.FINISH_SIGN_UP, saved().startStep)

        cloud.failures.clear()
        assertNull(runBlocking { accounts.retryProfile() })
        assertEquals(before.days.keys, cloud.days.getValue(uid).keys)
        assertEquals(before.days, saved().days)
    }

    @Test
    fun `cancelling deletes what was uploaded and goes back to guest mode`() {
        val before = guestWith(days = 5)
        save(before)
        cloud.failures["sendProgressState"] = CloudError.NO_INTERNET // fails after the days were uploaded
        assertEquals(CloudError.NO_INTERNET, upgrade())
        assertTrue(cloud.days.getValue(uid).isNotEmpty())

        assertNull(runBlocking { accounts.cancelSignUp() })
        assertTrue(cloud.days.isEmpty() && cloud.states.isEmpty() && cloud.profiles.isEmpty() && cloud.passwords.isEmpty())
        assertEquals(before, saved())
        assertEquals(StartStep.HOME, saved().startStep)
    }

    @Test
    fun `a drink logged during the upload is uploaded too`() {
        save(guestWith(days = 2))
        var logged = false
        cloud.duringUpload = {
            if (!logged) {
                logged = true
                repo.update { it.logWater(water, 250, 9_000L) }
            }
        }
        assertNull(upgrade())
        assertEquals(2, cloud.calls.count { it == "saveProgress" })
        assertEquals(250, saved().todayLog()!!.hydrationMl)
        assertEquals(saved().days.mapValues { it.value.toCloud() }, cloud.days.getValue(uid))
    }

    @Test
    fun `a guest under 18 can't be upgraded, and nothing is sent`() {
        val young = guest.copy(profile = sampleProfile.copy(age = 17))
        save(young)
        assertEquals(CloudError.UNDER_AGE, upgrade())
        assertTrue(cloud.calls.isEmpty())
        assertEquals(young, saved())
    }
}
