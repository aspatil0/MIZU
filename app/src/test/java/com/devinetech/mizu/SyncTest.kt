package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.devinetech.mizu.cloud.AccountManager
import com.devinetech.mizu.cloud.mergedWithCloud
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudUser
import com.devinetech.mizu.cloud.SyncEngine
import com.devinetech.mizu.cloud.SyncScheduler
import com.devinetech.mizu.cloud.SyncState
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.cloud.dayFromCloud
import com.devinetech.mizu.cloud.syncStatus
import com.devinetech.mizu.cloud.toCloud
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.AppTheme
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.asGuest
import com.devinetech.mizu.data.badges
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.logMeal
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.mergeDates
import com.devinetech.mizu.data.mergedWith
import com.devinetech.mizu.data.needsSync
import com.devinetech.mizu.data.removeMeal
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.data.withUnlocks
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** Backup, syncing and restoring. Nothing may ever be lost, repeated or brought back. */
@RunWith(RobolectricTestRunner::class)
class SyncTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = MizuRepository(app)
    private val cloud = FakeCloud()
    private val engine = SyncEngine(repo, cloud) { 50_000L }
    private val accounts = AccountManager(repo, cloud) { 50_000L }

    private val email = "asha@example.com"
    private val uid = "uid-$email"
    private val password = "river-Lotus42"
    private val water = DRINKS.first()

    private fun saved() = runBlocking { repo.data.first() }
    private fun change(transform: (AppData) -> AppData) = runBlocking { repo.update(transform) }
    private fun sync() = runBlocking { engine.sync() }
    private fun logIn() = runBlocking { accounts.logIn(email, password) }
    private fun logOut(force: Boolean = false) = runBlocking { accounts.logOut(force) }
    private fun cloudDay(date: String) = dayFromCloud(date, cloud.days.getValue(uid).getValue(date))!!

    /** Signed in and fully synced. */
    private val synced = AppData(
        profile = sampleProfile, introSeen = true, mode = AppMode.ACCOUNT, account = Account(uid, email, 1L)
    ).withToday().withUnlocks(1L)

    private val today = synced.todayKey()

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        cloud.passwords[email] = password
        cloud.profiles[uid] = sampleProfile
        cloud.user = CloudUser(uid, email)
        change { AppData() } // so that the next one isn't compared with another test's data
        change { synced }
        assertFalse(saved().needsSync)
    }

    private fun day(vararg ids: Long, removed: List<Long> = emptyList(), goalAt: Long? = null, goal: Int = 2000) =
        DayLog(
            today, "mizu", goal, 1900,
            water = ids.map { WaterEntry(it, it * 10, "water", 250, 250) },
            goalReachedAt = goalAt, removed = removed
        )

    private fun DayLog.ids() = water.map { it.id }

    // ---------- Joining two copies of a day ----------

    @Test
    fun `two copies are joined by id, in order, with nothing lost or repeated`() {
        val joined = day(1, 3).mergedWith(day(2, 3))
        assertEquals(listOf(1L, 2L, 3L), joined.ids())
        assertEquals(joined.ids(), day(2, 3).mergedWith(day(1, 3)).ids())
        assertEquals("joining again changes nothing", joined, joined.mergedWith(joined))

        val lunch = MealEntry(7, 70, MealType.LUNCH, "Dal", 180, 9)
        val dinner = MealEntry(8, 80, MealType.DINNER, "Roti", 120, 3)
        assertEquals(
            listOf(lunch, dinner),
            day().copy(meals = listOf(dinner)).mergedWith(day().copy(meals = listOf(lunch))).meals
        )
    }

    @Test
    fun `two entries that already share an id on one phone both stay`() {
        assertEquals(listOf(1L, 1L, 2L), day(1, 1).mergedWith(day(1, 2)).ids())
    }

    @Test
    fun `what was removed on either phone stays removed`() {
        assertEquals(listOf(1L), day(1, removed = listOf(2)).mergedWith(day(1, 2)).ids())
        val joined = day(1, 2).mergedWith(day(1, removed = listOf(2)))
        assertEquals(listOf(1L), joined.ids())
        assertEquals(listOf(2L), joined.removed)
    }

    @Test
    fun `undoing the goal isn't reversed by an older copy`() {
        val undone = day(1, removed = listOf(2), goal = 500)
        val older = day(1, 2, goalAt = 20, goal = 500)
        assertNull(undone.mergedWith(older).goalReachedAt)
        assertNull(older.mergedWith(undone).goalReachedAt)
    }

    @Test
    fun `a finished day stays finished, with the earliest time, buddy and goal`() {
        val done = day(1, 2, goalAt = 20, goal = 500).copy(characterId = "botto", rewarded = true)
        val started = day(3, goal = 3000)
        listOf(done.mergedWith(started), started.mergedWith(done)).forEach {
            assertEquals(20L, it.goalReachedAt)
            assertEquals("botto", it.characterId)
            assertEquals(500, it.waterGoalMl)
            assertTrue(it.rewarded)
            assertEquals(listOf(1L, 2L, 3L), it.ids())
        }
        assertEquals(15L, done.mergedWith(done.copy(goalReachedAt = 15)).goalReachedAt)
        // Saved by an older version, after its goal was raised.
        assertEquals(20L, day(1, goalAt = 20).mergedWith(day(1)).goalReachedAt)
    }

    @Test
    fun `the earliest real date is kept, and 0 means unknown`() {
        assertEquals(
            mapOf("a" to 5L, "b" to 7L, "c" to 0L, "d" to 9L),
            mergeDates(mapOf("a" to 5L, "b" to 0L, "c" to 0L), mapOf("a" to 8L, "b" to 7L, "d" to 9L))
        )
    }

    @Test
    fun `undoing and removing are both remembered`() {
        val d = synced.logWater(water, 250, 10L).logMeal(MealType.LUNCH, "Dal", 180, 9, 20L)
        val drink = d.todayLog()!!.water.single().id
        val meal = d.todayLog()!!.meals.single().id
        assertEquals(listOf(drink, meal), d.undoWater(30L).removeMeal(meal, 40L).todayLog()!!.removed)
        assertTrue("nothing to remove", d.removeMeal(-1, 40L).todayLog()!!.removed.isEmpty())
    }

    @Test
    fun `a day comes back from the cloud exactly as it was`() {
        val original = synced.logWater(drinkById("tea"), 150, 10L)
            .logMeal(MealType.SNACKS, "Banana", 105, 1, 20L).undoWater(30L).logWater(water, 500, 40L).todayLog()!!
        assertEquals(original, dayFromCloud(today, original.toCloud()))
        assertNull("the wrong date", dayFromCloud("2020-01-01", original.toCloud()))
        assertNull("not a day", dayFromCloud(today, mapOf("water" to "oops")))
        assertEquals(
            "numbers may come back as doubles", original,
            dayFromCloud(today, original.toCloud() + ("waterGoalMl" to original.waterGoalMl.toDouble()))
        )
    }

    // ---------- Noticing changes ----------

    @Test
    fun `every kind of change is marked, and only what changed`() {
        assertEquals(setOf(today), change { it.logWater(water, 250, 10L) }.dirtyDays)
        sync()
        val themed = change { it.copy(appTheme = AppTheme.DARK) }
        assertTrue(themed.dirtyState && themed.dirtyDays.isEmpty() && themed.settingsAt > 0)
        assertEquals("the profile didn't change", 0L, themed.profileAt)
        sync()
        assertFalse(saved().needsSync)
        assertTrue(change { it.copy(premium = Premium.PRO) }.dirtyState)
    }

    @Test
    fun `things that aren't backed up don't cause uploads`() {
        assertFalse(change { it }.needsSync)
        assertFalse(change { it.copy(reminderIntroSeen = true, codeFails = 2) }.needsSync)
    }

    @Test
    fun `a drink that isn't a first only writes its day`() {
        change { it.logWater(water, 250, 100_000_000L) } // also earns a badge
        sync()
        cloud.calls.clear()
        change { it.logWater(water, 250, 100_100_000L) }
        assertNull(sync())
        assertEquals(1, cloud.calls.count { it == "syncDays" })
        assertFalse("syncState" in cloud.calls)
    }

    @Test
    fun `guests never have anything to upload`() {
        change { AppData(profile = sampleProfile).asGuest().withToday() }
        cloud.calls.clear()
        assertFalse(change { it.logWater(water, 250, 10L) }.needsSync)
        assertNull(sync())
        SyncScheduler.schedule(app, saved())
        assertTrue(cloud.calls.isEmpty())
        assertTrue(WorkManager.getInstance(app).getWorkInfosForUniqueWork(SyncScheduler.WORK).get().isEmpty())
    }

    @Test
    fun `waiting changes are uploaded once there's internet, even if the app is closed`() {
        change { it.logWater(water, 250, 10L) }
        SyncScheduler.schedule(app, saved())
        val work = WorkManager.getInstance(app).getWorkInfosForUniqueWork(SyncScheduler.WORK).get().single()
        assertEquals(NetworkType.CONNECTED, work.constraints.requiredNetworkType)
    }

    // ---------- Uploading ----------

    @Test
    fun `changes are uploaded, then nothing is left to do`() {
        change { it.logWater(water, 250, 10L).copy(premium = Premium.PRO) }
        assertNull(sync())
        assertFalse(saved().needsSync)
        assertEquals(50_000L, saved().lastSyncAt)
        assertEquals(saved().todayLog(), cloudDay(today))
        assertEquals("PRO", cloud.states.getValue(uid)["premium"])
        cloud.calls.clear()
        assertNull(sync())
        assertTrue("nothing to do means no reads or writes", cloud.calls.isEmpty())
    }

    @Test
    fun `offline changes wait and nothing is lost`() {
        change { it.logWater(water, 250, 10L) }
        cloud.isOnline = false
        assertEquals(CloudError.NO_INTERNET, sync())
        assertTrue(saved().needsSync)
        assertEquals(SyncStatus.OFFLINE, syncStatus(saved(), engine.state.value))
        cloud.isOnline = true
        assertNull(sync())
        assertEquals(250, cloudDay(today).hydrationMl)
        assertEquals(SyncStatus.SAVED, syncStatus(saved(), engine.state.value))
    }

    @Test
    fun `a failed upload stays marked`() {
        change { it.logWater(water, 250, 10L).copy(premium = Premium.PRO) }
        cloud.failures["syncState"] = CloudError.NOT_ALLOWED
        assertEquals(CloudError.NOT_ALLOWED, sync())
        assertTrue(saved().dirtyDays.isEmpty())
        assertTrue(saved().dirtyState)
        assertEquals(SyncStatus.FAILED, syncStatus(saved(), engine.state.value))
    }

    @Test
    fun `another phone's drinks are kept, and come back to this one`() {
        change { it.logWater(water, 250, 10L) }
        val other = saved().todayLog()!!.copy(water = listOf(WaterEntry(99, 5, "tea", 150, 135)))
        cloud.days[uid] = mapOf(today to other.toCloud())
        assertNull(sync())
        assertEquals(385, cloudDay(today).hydrationMl)
        assertEquals(cloudDay(today), saved().todayLog())
    }

    @Test
    fun `undone drinks don't come back`() {
        change { it.logWater(water, 250, 10L) }
        sync()
        change { it.undoWater(20L) }
        assertNull(sync())
        assertTrue(saved().todayLog()!!.water.isEmpty())
        assertTrue(cloudDay(today).water.isEmpty())
    }

    @Test
    fun `a drink logged during an upload isn't lost`() {
        change { it.logWater(water, 250, 10L) }
        var logged = false
        cloud.duringUpload = {
            if (!logged) {
                logged = true
                repo.update { it.logWater(water, 500, 20L) }
            }
        }
        assertNull(sync())
        assertFalse(saved().needsSync)
        assertEquals(750, saved().todayLog()!!.hydrationMl)
        assertEquals(750, cloudDay(today).hydrationMl)
    }

    @Test
    fun `two phones can finish the day together`() {
        val goal = saved().todayLog()!!.waterGoalMl
        val buddy = saved().todayLog()!!.characterId
        change { it.logWater(water, goal - 500, 10L) }
        cloud.days[uid] = mapOf(
            today to saved().todayLog()!!.copy(water = listOf(WaterEntry(99, 5, "water", 500, 500))).toCloud()
        )
        assertNull(sync())
        assertEquals(1, saved().streak().days)
        assertTrue(buddy in saved().collected)
        assertFalse("the new buddy was uploaded too", saved().needsSync)
        assertEquals(listOf(buddy), cloud.states.getValue(uid)["collected"])
    }

    @Test
    fun `the newest settings win, and buddies, dates and packages are joined`() {
        change { it.copy(appTheme = AppTheme.DARK) }
        sync()
        cloud.states[uid] = cloud.states.getValue(uid) + mapOf(
            "settings" to mapOf("appTheme" to "SYSTEM", "fillTheme" to "TREE"),
            "settingsAt" to Long.MAX_VALUE, "premium" to "LEGEND", "collected" to listOf("botto"),
            "buddyDates" to mapOf("botto" to 5L)
        )
        change { it.copy(collected = it.collected + "mizu", premium = Premium.STARTER) }
        assertNull(sync())
        val d = saved()
        assertEquals(AppTheme.SYSTEM, d.appTheme)
        assertEquals(FillTheme.TREE, d.fillTheme)
        assertEquals(Premium.LEGEND, d.premium)
        assertEquals(setOf("mizu", "botto"), d.collected.toSet())
        assertEquals(5L, d.buddyDates["botto"])
        assertEquals("LEGEND", cloud.states.getValue(uid)["premium"])
    }

    @Test
    fun `the island's name, crew and settings come back on another phone`() {
        val island = com.devinetech.mizu.data.Island(name = "Mizuland", crew = listOf("mizu", "botto"), gentle = true, grownSeen = 2)
        change { it.copy(island = island) }
        assertNull(sync())
        assertTrue("uploaded with the settings", (cloud.states.getValue(uid)["settings"] as Map<*, *>).containsKey("island"))
        // A new phone: nothing local yet, so the cloud's settings win.
        val restored = AppData().mergedWithCloud(cloud.states.getValue(uid), preferCloud = true)
        assertEquals(island, restored.island)
    }

    @Test
    fun `nothing is uploaded with the wrong login`() {
        change { it.logWater(water, 250, 10L) }
        cloud.user = CloudUser("someone-else", "other@example.com")
        assertEquals(CloudError.SIGNED_OUT, sync())
        assertTrue(cloud.days.isEmpty())
        assertEquals(SyncStatus.SIGNED_OUT, syncStatus(saved(), engine.state.value))
    }

    @Test
    fun `nothing is uploaded while the account is being deleted`() {
        change { it.logWater(water, 250, 10L).copy(deletingAccount = true) }
        cloud.calls.clear()
        assertNull(sync())
        assertTrue(cloud.calls.isEmpty())
        assertNull(syncStatus(saved(), SyncState.Idle))
    }

    @Test
    fun `a day that can't be read, or a newer format, is never overwritten`() {
        change { it.logWater(water, 250, 10L) }
        cloud.days[uid] = mapOf(today to mapOf("water" to "oops"))
        assertEquals(CloudError.UNKNOWN, sync())
        assertEquals(mapOf("water" to "oops"), cloud.days.getValue(uid).getValue(today))
        assertTrue(today in saved().dirtyDays)

        cloud.days.clear()
        cloud.states[uid] = mapOf("schema" to 99L)
        change { it.copy(premium = Premium.PRO) }
        assertEquals(CloudError.UPDATE_NEEDED, sync())
        assertEquals(mapOf("schema" to 99L), cloud.states.getValue(uid))
        assertEquals(SyncStatus.UPDATE, syncStatus(saved(), engine.state.value))
    }

    // ---------- Restoring ----------

    /** Someone with a long history, more than one page of it, and everything filled in. */
    private fun useForAWhile(): AppData {
        val end = LocalDate.parse(today)
        val past = (250 downTo 1).associate { ago ->
            val date = end.minusDays(ago.toLong()).toString()
            val at = 1_000_000L - ago * 1000
            date to DayLog(
                date, "mizu", 2000, 1900,
                water = listOf(WaterEntry(at, at, "water", 2000, 2000), WaterEntry(at + 1, at + 1, "tea", 150, 135)),
                meals = listOf(MealEntry(at + 2, at + 2, MealType.LUNCH, "Dal", 180, 9)),
                // Missed days, so streaks are tested too.
                goalReachedAt = if (ago % 20 == 0) null else at, rewarded = ago % 20 != 0
            ).let { if (ago % 20 == 0) it.copy(water = it.water.drop(1)) else it }
        }
        return change {
            it.copy(
                days = past + it.days, collected = listOf("mizu", "botto"), premium = Premium.PRO,
                fillTheme = FillTheme.BODY, appTheme = AppTheme.DARK,
                reminders = ReminderSettings(enabled = true, intervalMin = 45, quietDays = listOf(6, 7))
            ).logWater(drinkById("milk"), 200, 2_000_000L).logMeal(MealType.DINNER, "Roti", 120, 3, 2_100_000L)
        }
    }

    @Test
    fun `logging in on a new phone brings everything back exactly`() {
        val before = useForAWhile()
        assertNull(sync())
        // A new phone: nothing saved, and not signed in.
        change { AppData(introSeen = true) }
        cloud.user = null

        val progress = mutableListOf<Int>()
        assertNull(runBlocking { accounts.logIn(email, password) { progress += it } })
        val after = saved()
        assertEquals(before.days, after.days)
        assertEquals(before.profile, after.profile)
        assertEquals(before.collected, after.collected)
        assertEquals(before.buddyDates, after.buddyDates)
        assertEquals(before.badgeDates, after.badgeDates)
        assertEquals(before.badges(), after.badges())
        assertEquals(before.premium, after.premium)
        assertEquals(before.fillTheme, after.fillTheme)
        assertEquals(before.appTheme, after.appTheme)
        assertEquals(before.reminders, after.reminders)
        assertEquals(before.streak(), after.streak())
        assertEquals(before.bestStreak(), after.bestStreak())
        assertEquals(before.todayBuddy().id, after.todayBuddy().id)
        assertEquals("already celebrated", emptyList<String>(), after.pendingReveals)
        assertFalse("there's nothing to upload again", after.needsSync)
        assertTrue("it loaded more than one page", cloud.calls.count { it == "loadDays" } > 1)
        assertEquals(progress.sorted(), progress)
        assertEquals(before.days.size, progress.last())
    }

    @Test
    fun `a restored streak carries on, and ends after a missed day`() {
        val end = LocalDate.parse(today)
        // The last 3 days, a missed day, then 5 more.
        val past = listOf(1L, 2L, 3L, 5L, 6L, 7L, 8L, 9L).associate { ago ->
            val date = end.minusDays(ago).toString()
            date to DayLog(
                date, "mizu", 2000, 1900, water = listOf(WaterEntry(ago, ago, "water", 2000, 2000)),
                goalReachedAt = 100L - ago, rewarded = true
            )
        }
        change { it.copy(days = past + it.days) }
        assertNull(sync())
        change { AppData(introSeen = true) }
        cloud.user = null
        assertNull(logIn())
        assertEquals(3, saved().streak().days)
        assertEquals(5, saved().bestStreak())

        change { it.logWater(water, it.todayLog()!!.waterGoalMl, 3_000_000L) }
        assertEquals(4, saved().streak().days)
        assertTrue(saved().streak().doneToday)
        assertEquals(5, saved().bestStreak())
        assertNull(sync())
        assertEquals(4L, (cloud.states.getValue(uid)["stats"] as Map<*, *>)["currentStreak"])

        assertEquals("tomorrow, until it's done", 4, saved().streak(end.plusDays(1)).days)
        assertEquals("after a missed day", 0, saved().streak(end.plusDays(2)).days)
    }

    @Test
    fun `if the restore fails partway, nothing changes on the phone`() {
        useForAWhile()
        sync()
        val empty = AppData(introSeen = true)
        change { empty }
        cloud.failLoadAfter = 1
        assertEquals(CloudError.NO_INTERNET, logIn())
        assertEquals(empty, saved())
        assertNull(cloud.user)
        cloud.failLoadAfter = null
        assertNull(logIn())
        assertTrue(saved().days.size > 200)
    }

    @Test
    fun `progress already on the phone is joined with the cloud, then uploaded`() {
        change { it.logWater(water, 250, 10L) }
        sync()
        val yesterday = LocalDate.parse(today).minusDays(1).toString()
        val guest = AppData(
            profile = sampleProfile.copy(name = "Guest"), introSeen = true, collected = listOf("pipko")
        ).asGuest().withToday().logWater(water, 500, 20L)
        change { guest.copy(days = guest.days + (yesterday to day(5).copy(date = yesterday))) }

        assertNull(logIn())
        assertEquals("the account's profile is used", sampleProfile, saved().profile)
        assertEquals(750, saved().todayLog()!!.hydrationMl)
        assertTrue("pipko" in saved().collected)
        assertTrue(saved().dirtyDays.containsAll(listOf(today, yesterday)))
        assertNull(sync())
        assertEquals(750, cloudDay(today).hydrationMl)
        assertEquals(listOf(5L), cloudDay(yesterday).ids())
        assertFalse(saved().needsSync)
    }

    @Test
    fun `someone under 18 can't add their guest progress to an account`() {
        change { AppData(profile = sampleProfile.copy(age = 17)).asGuest().withToday() }
        cloud.calls.clear()
        assertEquals(CloudError.UNDER_AGE, logIn())
        assertTrue(cloud.calls.isEmpty())
    }

    @Test
    fun `an account in a newer format asks for an update and isn't changed`() {
        cloud.states[uid] = mapOf("schema" to 99L)
        change { AppData(introSeen = true) }
        assertEquals(CloudError.UPDATE_NEEDED, logIn())
        assertNull(cloud.user)
        assertEquals(AppData(introSeen = true), saved())
    }

    @Test
    fun `something earned by restoring is uploaded too`() {
        // The days have a drink, but the account never saved the badge for it.
        cloud.days[uid] = mapOf(today to synced.logWater(water, 250, 10L).todayLog()!!.toCloud())
        change { AppData(introSeen = true) }
        assertNull(logIn())
        assertTrue("first_sip" in saved().badgeDates)
        assertTrue(saved().dirtyState)
        assertNull(sync())
        assertTrue("first_sip" in cloud.states.getValue(uid).getValue("badges") as Map<*, *>)
    }

    // ---------- Logging out ----------

    @Test
    fun `logging out uploads what's waiting first`() {
        change { it.logWater(water, 250, 10L) }
        assertNull(logOut())
        assertEquals(250, cloudDay(today).hydrationMl)
        assertTrue(saved().days.isEmpty())
        assertNull(logIn())
        assertEquals(250, saved().todayLog()!!.hydrationMl)
    }

    @Test
    fun `logging out never loses anything without a warning`() {
        change { it.logWater(water, 250, 10L) }
        cloud.isOnline = false
        assertEquals(CloudError.UNSAVED, logOut())
        assertEquals(250, saved().todayLog()!!.hydrationMl)
        assertNotNull(cloud.user)
        assertNull("only after they choose to", logOut(force = true))
        assertTrue(saved().days.isEmpty())
    }

    @Test
    fun `an upload can't bring back a deleted account`() {
        change { it.logWater(water, 250, 10L) }
        assertNull(runBlocking { accounts.deleteAccount(password) })
        assertNull(sync())
        assertTrue(cloud.days.isEmpty() && cloud.states.isEmpty() && cloud.profiles.isEmpty())
    }
}
