package com.devinetech.mizu

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.FixedReminder
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.ReminderVoice
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.lineValues
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.notifications.AddWaterReceiver
import com.devinetech.mizu.notifications.LineKind
import com.devinetech.mizu.notifications.Notifier
import com.devinetech.mizu.notifications.ReminderScheduler
import com.devinetech.mizu.notifications.missingWaterLine
import com.devinetech.mizu.notifications.reminderArrays
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
class NotificationTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = MizuRepository(app)
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val work get() = WorkManager.getInstance(app)

    @Before
    fun setUp() = runBlocking {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            app,
            Configuration.Builder().setMinimumLoggingLevel(Log.ERROR).setExecutor(SynchronousExecutor()).build()
        )
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        repo.update {
            AppData(profile = sampleProfile, reminders = ReminderSettings(enabled = true)).withToday()
        }
        Unit
    }

    private fun saved() = runBlocking { repo.data.first() }
    private fun shown(id: Int): Notification? =
        manager.activeNotifications.firstOrNull { it.id == id }?.notification
    private fun Notification.text() = extras.getCharSequence(Notification.EXTRA_TEXT).toString()
    private fun Notification.title() = extras.getCharSequence(Notification.EXTRA_TITLE).toString()

    @Test
    fun `every voice has more than 60 unique lines using only known placeholders`() {
        val known = setOf("{name}", "{buddy}", "{left}", "{streak}")
        ReminderVoice.entries.forEach { voice ->
            val arrays = LineKind.entries.map { reminderArrays(voice, it) }
            val lines = arrays.flatMap { app.resources.getStringArray(it.second).toList() }
            val titles = arrays.flatMap { app.resources.getStringArray(it.first).toList() }
            assertTrue("$voice has only ${lines.size} lines", lines.size >= 60)
            assertEquals("$voice: a line is in two lists", lines.size, lines.toSet().size)
            assertTrue(voice.name, arrays.all { (t, l) -> app.resources.getStringArray(t).isNotEmpty() &&
                app.resources.getStringArray(l).isNotEmpty() })
            val all = lines + titles + app.getString(missingWaterLine(voice)) + voice.sample
            val used = all.flatMap { line -> Regex("\\{[^}]*\\}").findAll(line).map { it.value } }.toSet()
            assertTrue("$voice: unknown placeholders ${used - known}", known.containsAll(used))
            assertTrue("$voice: new-streak lines can't mention a streak length",
                app.resources.getStringArray(reminderArrays(voice, LineKind.NEW_STREAK).second).none { "{streak}" in it })
            assertTrue("$voice: no stray escapes", all.none { "\\" in it })
        }
    }

    @Test
    fun `reminders use the chosen voice, and only English ones add a fact`() = runBlocking {
        repo.update { it.copy(reminders = it.reminders.copy(voice = ReminderVoice.MARATHI)) }
        // The time-of-day lines, or Mizu's mood lines if a grumpy or thirsty Mizu has something to say.
        val kinds = listOf(LineKind.CHEERFUL, LineKind.PLEADING, LineKind.DRAMATIC) + LineKind.entries.drop(8)
        val marathi = kinds.flatMap { kind ->
            app.resources.getStringArray(reminderArrays(ReminderVoice.MARATHI, kind).second).toList()
        }
        repeat(10) { seed ->
            Notifier(app, repo, Random(seed)).showWater(saved())
            val n = shown(Notifier.ID_WATER)!!
            assertTrue(n.text(), marathi.any { line -> saved().lineValues().fill(line) == n.text() })
            assertFalse("Did you know?" in n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT).toString())
            assertFalse("{" in n.title() + n.text())
        }
        Notifier(app, repo).showFixed(saved(), FixedReminder.STREAK_SAVER)
        assertTrue(shown(Notifier.ID_STREAK)!!.text().endsWith("पाणी."))
    }

    @Test
    fun `a water reminder has the buddy, a picture, progress and a +250 ml button`() = runBlocking {
        Notifier(app, repo).showWater(saved())
        val n = shown(Notifier.ID_WATER)
        assertNotNull(n)
        assertTrue(n!!.title().contains("Mizu"))
        assertFalse("unfilled placeholder in: ${n.text()}", "{" in n.title() + n.text())
        assertNotNull(n.getLargeIcon())
        assertEquals(listOf("+250 ml"), n.actions.map { it.title.toString() })
    }

    @Test
    fun `days away make Mizu's reminders evaporated, or only thirsty with sad moods off`() = runBlocking {
        val away = java.time.LocalDate.now().minusDays(5)
        val old = DayLog(
            date = away.toString(), characterId = "mizu", waterGoalMl = 2000, kcalGoal = 2000,
            water = listOf(WaterEntry(1, System.currentTimeMillis() - 5 * 86_400_000L, "water", 2000, 2000))
        )
        repo.update { it.copy(days = it.days + (away.toString() to old)) }
        fun lines(kind: LineKind) = app.resources.getStringArray(reminderArrays(ReminderVoice.ENGLISH, kind).second)
            .map { saved().lineValues().fill(it) }
        Notifier(app, repo, Random(1)).showWater(saved())
        val n = shown(Notifier.ID_WATER)!!
        assertTrue(n.text(), lines(LineKind.EVAPORATED).any { n.text().startsWith(it) })
        assertNotNull("Mizu's face for the mood", n.getLargeIcon())

        repo.update { it.copy(showSadMoods = false) }
        Notifier(app, repo, Random(2)).showWater(saved())
        val calm = shown(Notifier.ID_WATER)!!
        assertTrue(calm.text(), lines(LineKind.THIRSTY).any { calm.text().startsWith(it) })
    }

    @Test
    fun `twenty reminders in a row never repeat a line`() = runBlocking {
        var last = ""
        repeat(20) {
            Notifier(app, repo).showWater(saved())
            val text = shown(Notifier.ID_WATER)!!.text()
            assertFalse("repeated: $text", text == last)
            last = text
        }
    }

    @Test
    fun `some reminders include a fact, and some don't`() = runBlocking {
        val withFact = (0 until 20).count { seed ->
            Notifier(app, repo, Random(seed)).showWater(saved())
            "Did you know?" in shown(Notifier.ID_WATER)!!.extras
                .getCharSequence(Notification.EXTRA_BIG_TEXT).toString()
        }
        assertTrue("$withFact of 20", withFact in 1..19)
    }

    @Test
    fun `a meal reminder offers + Meal, and the streak saver offers +250 ml`() = runBlocking {
        Notifier(app, repo).showFixed(saved(), FixedReminder.LUNCH)
        assertEquals(listOf("+ Meal"), shown(Notifier.ID_MEAL)!!.actions.map { it.title.toString() })
        Notifier(app, repo).showFixed(saved(), FixedReminder.STREAK_SAVER)
        assertEquals(
            listOf("+250 ml"),
            shown(Notifier.ID_STREAK)!!.actions.map { it.title.toString() }
        )
    }

    @Test
    fun `nothing is shown without permission`() = runBlocking {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Notifier(app, repo).showWater(saved())
        assertEquals(0, manager.activeNotifications.size)
    }

    @Test
    fun `the +250 ml button saves the drink and confirms it`() = runBlocking {
        AddWaterReceiver.addWater(app)
        assertEquals(250, saved().todayLog()!!.hydrationMl)
        assertTrue(shown(Notifier.ID_WATER)!!.title().contains("+250 ml"))
    }

    @Test
    fun `finishing the goal from a notification queues the celebration`() = runBlocking {
        val goal = saved().todayLog()!!.waterGoalMl
        repo.update { it.logWater(DRINKS.first(), goal - 100, now = System.currentTimeMillis() - 3_600_000) }
        AddWaterReceiver.addWater(app)
        assertEquals(listOf("mizu"), saved().collected)
        assertEquals(listOf("mizu"), saved().pendingReveals)
        assertEquals(app.getString(R.string.goal_title), shown(Notifier.ID_WATER)!!.title())
    }

    @Test
    fun `a double tap on the +250 ml button counts once`() = runBlocking {
        val start = System.currentTimeMillis()
        repeat(2) { AddWaterReceiver.addWater(app) }
        // On a very slow machine these really are two separate taps, so there's nothing to check.
        assumeTrue(System.currentTimeMillis() - start < WaterLimits.DEBOUNCE_MS)
        assertEquals(250, saved().todayLog()!!.hydrationMl)
    }

    @Test
    fun `a burst from the notification asks first, and Yes saves it`() = runBlocking {
        repo.update { it.logWater(DRINKS.first(), 1500, now = System.currentTimeMillis() - 60_000) }
        AddWaterReceiver.addWater(app)
        assertEquals(1500, saved().todayLog()!!.hydrationMl)
        assertEquals(listOf("Yes, I drank it"), shown(Notifier.ID_WATER)!!.actions.map { it.title.toString() })
        AddWaterReceiver.addWater(app, confirmed = true)
        assertEquals(1750, saved().todayLog()!!.hydrationMl)
    }

    @Test
    fun `the notification can't go past the daily limit either`() = runBlocking {
        repo.update { it.logWater(DRINKS.first(), 5900, now = System.currentTimeMillis() - 3_600_000) }
        AddWaterReceiver.addWater(app, confirmed = true)
        assertEquals(5900, saved().todayLog()!!.hydrationMl)
        assertEquals(app.getString(R.string.cap_title), shown(Notifier.ID_WATER)!!.title())
    }

    // ---- Scheduling ----

    private fun waterJobs() = work.getWorkInfosForUniqueWork(ReminderScheduler.WATER).get()
        .filter { !it.state.isFinished }

    private fun fixedJobs() = work.getWorkInfosByTag(ReminderScheduler.FIXED_TAG).get()
        .filter { !it.state.isFinished }

    @Test
    fun `turning reminders on schedules water, three meals and the streak saver`() {
        ReminderScheduler.sync(app, saved(), restartWater = true)
        assertEquals(1, waterJobs().size)
        assertEquals(WorkInfo.State.ENQUEUED, waterJobs().first().state)
        assertEquals(
            TimeUnit.MINUTES.toMillis(60),
            waterJobs().first().periodicityInfo?.repeatIntervalMillis
        )
        assertEquals(4, fixedJobs().size)
    }

    @Test
    fun `opening the app again never creates duplicate jobs`() {
        repeat(3) { ReminderScheduler.sync(app, saved(), restartWater = false) }
        assertEquals(1, waterJobs().size)
        assertEquals(4, fixedJobs().size)
    }

    @Test
    fun `a new interval is used, and never goes below 15 minutes`() {
        ReminderScheduler.sync(app, saved(), restartWater = true)
        val data = saved().let { it.copy(reminders = it.reminders.copy(intervalMin = 5)) }
        ReminderScheduler.sync(app, data, restartWater = true)
        assertEquals(
            TimeUnit.MINUTES.toMillis(15),
            waterJobs().single().periodicityInfo?.repeatIntervalMillis
        )
    }

    @Test
    fun `turning reminders off cancels everything`() {
        ReminderScheduler.sync(app, saved(), restartWater = true)
        ReminderScheduler.sync(app, saved().copy(reminders = ReminderSettings()), restartWater = false)
        assertEquals(0, waterJobs().size + fixedJobs().size)
    }
}
