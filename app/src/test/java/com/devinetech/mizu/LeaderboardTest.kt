package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.AccountManager
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudUser
import com.devinetech.mizu.cloud.SyncEngine
import com.devinetech.mizu.cloud.boardEntryFromCloud
import com.devinetech.mizu.cloud.toCloud
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.BOARD_CACHE_MS
import com.devinetech.mizu.data.BOARD_SIZE
import com.devinetech.mizu.data.Board
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.MAX_WEEKLY_POINTS
import com.devinetech.mizu.data.MealEntry
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.asGuest
import com.devinetech.mizu.data.boardEntry
import com.devinetech.mizu.data.boardUpdated
import com.devinetech.mizu.data.boardView
import com.devinetech.mizu.data.isBoardFresh
import com.devinetech.mizu.data.isNickname
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.needsSync
import com.devinetech.mizu.data.nicknameIdeas
import com.devinetech.mizu.data.nicknameShowsName
import com.devinetech.mizu.data.points
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.weekId
import com.devinetech.mizu.data.weeklyPoints
import com.devinetech.mizu.data.withHidden
import com.devinetech.mizu.data.withNickname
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
import kotlin.random.Random

/** The real leaderboard: who's on it, what's public, and how often it's downloaded. */
@RunWith(RobolectricTestRunner::class)
class LeaderboardTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = MizuRepository(app)
    private val cloud = FakeCloud()
    private var time = 10_000_000L
    private val engine = SyncEngine(repo, cloud) { time }

    private val email = "asha@example.com"
    private val uid = "uid-$email"
    private val nickname = "Splashy Otter 42"

    private fun saved() = runBlocking { repo.data.first() }
    private fun change(transform: (AppData) -> AppData) = runBlocking { repo.update(transform) }
    private fun sync() = runBlocking { engine.sync() }
    private fun refresh() = runBlocking { engine.refreshBoard() }

    private val user = AppData(
        profile = sampleProfile, introSeen = true, mode = AppMode.ACCOUNT, account = Account(uid, email, 1L)
    ).withToday().withUnlocks(1L)
    private val week = weekId(user.today())

    private fun entry(id: String, points: Int, name: String = "Calm Fox 11") =
        BoardEntry(id, name, "Recruit", 1, points, week)

    @Before
    fun setUp() {
        cloud.passwords[email] = "river-Lotus42"
        cloud.profiles[uid] = sampleProfile
        cloud.user = CloudUser(uid, email)
        change { AppData() }
        change { user }
    }

    // ---------- Points ----------

    private fun busyDay(date: LocalDate) = DayLog(
        date.toString(), "mizu", 1000, 1900,
        water = List(12) { WaterEntry(it.toLong(), it.toLong(), "water", 250, 250) },
        meals = List(6) { MealEntry(it.toLong(), it.toLong(), MealType.LUNCH, "Dal", 180, 9) },
        goalReachedAt = 1L
    )

    @Test
    fun `weeks run from Monday to Sunday, even around New Year`() {
        assertEquals("2026-W49", weekId(LocalDate.of(2026, 11, 30))) // a Monday
        assertEquals("2026-W49", weekId(LocalDate.of(2026, 12, 6)))
        assertEquals("2026-W50", weekId(LocalDate.of(2026, 12, 7)))
        assertEquals("2026-W53", weekId(LocalDate.of(2027, 1, 3)))
        assertEquals("2027-W01", weekId(LocalDate.of(2027, 1, 4)))
    }

    @Test
    fun `points start again on Monday, and the future doesn't count`() {
        val monday = LocalDate.of(2026, 11, 30)
        val days = listOf(-1L, 0L, 1L, 2L).map { busyDay(monday.plusDays(it)) }.associateBy { it.date }
        val d = AppData(days = days)
        assertEquals(540, days.getValue(monday.toString()).points())
        assertEquals("not Sunday's", 540, d.weeklyPoints(monday))
        assertEquals("not Wednesday's", 1080, d.weeklyPoints(monday.plusDays(1)))
    }

    @Test
    fun `points stop at the limit, so the rules never refuse an active user`() {
        val monday = LocalDate.of(2026, 11, 30)
        val d = AppData(days = (0L..6L).map { busyDay(monday.plusDays(it)) }.associateBy { it.date })
        assertEquals(MAX_WEEKLY_POINTS, d.weeklyPoints(monday.plusDays(6)))
    }

    // ---------- Nicknames ----------

    @Test
    fun `only suggested nicknames are allowed`() {
        assertTrue(isNickname(nickname))
        listOf(
            "", "Asha", "Splashy Otter", "Splashy Otter 4", "Splashy Otter 420", "Splashy Otter 02",
            "splashy otter 42", "Otter Splashy 42", "Splashy Otter 42 ", "Call 9876543210"
        ).forEach { assertFalse(it, isNickname(it)) }
        assertEquals(user, user.withNickname("Asha"))
    }

    @Test
    fun `suggestions are different, allowed and never include the real name`() {
        repeat(200) { seed ->
            val ideas = nicknameIdeas("Sunny Tiger Rao", Random(seed))
            assertEquals(4, ideas.toSet().size)
            assertTrue(ideas.all(::isNickname))
            assertTrue(ideas.none { "Sunny" in it || "Tiger" in it })
        }
        assertTrue(nicknameShowsName("Lucky Fox 10", "LUCKY"))
        assertFalse(nicknameShowsName("Lucky Fox 10", "L. Foxton"))
        val sunny = user.copy(profile = sampleProfile.copy(name = "Sunny"))
        assertEquals(sunny, sunny.withNickname("Sunny Otter 42"))
    }

    // ---------- What's public ----------

    @Test
    fun `nobody is on the leaderboard until they choose a nickname`() {
        assertNull(user.boardEntry())
        val joined = user.withNickname(nickname)
        assertNotNull(joined.boardEntry())
        assertNull(joined.copy(hideFromBoard = true).boardEntry())
        assertNull(joined.asGuest().boardEntry())
        assertNull(joined.copy(deletingAccount = true).boardEntry())
        assertFalse("a new nickname shows them again", joined.copy(hideFromBoard = true).withNickname(nickname).hideFromBoard)
    }

    @Test
    fun `only the five public fields are shared, and never a real name or email`() {
        val doc = user.withNickname(nickname).boardEntry()!!.toCloud()
        assertEquals(setOf("name", "rank", "streak", "weeklyPoints", "weekId"), doc.keys)
        assertEquals(nickname, doc["name"])
        assertTrue(doc["weeklyPoints"] is Long && doc["streak"] is Long)
        assertFalse(sampleProfile.name in doc.toString() || email in doc.toString() || uid in doc.toString())
    }

    @Test
    fun `an entry comes back as it was, and bad ones are left out`() {
        val mine = entry("a", 900)
        assertEquals(mine, boardEntryFromCloud("a", mine.toCloud()))
        val good = mine.toCloud()
        listOf(
            good + ("name" to "Something rude"), good + ("weeklyPoints" to 99_999L), good + ("weeklyPoints" to -1L),
            good + ("rank" to "Emperor"), good + ("streak" to -5L), good - "weekId", emptyMap()
        ).forEach { assertNull(it.toString(), boardEntryFromCloud("a", it)) }
    }

    // ---------- Showing it ----------

    @Test
    fun `players are sorted, and your row is yours with your latest points`() {
        val d = user.withNickname(nickname).copy(
            premium = Premium.LEGEND,
            board = Board(week, time, listOf(entry("a", 900), entry(uid, 5, nickname), entry("b", 10)))
        ).logWater(DRINKS.first(), 250, 1L).logWater(DRINKS.first(), 250, 2L)
        val view = d.boardView()
        assertEquals(listOf("a", uid, "b"), view.top.map { it.id })
        val you = view.top.single { it.isYou }
        assertEquals(d.weeklyPoints(), you.points)
        assertTrue("only on your own row", you.legend && view.top.count { it.legend } == 1)
        assertNull(view.you)
    }

    @Test
    fun `below the top 20, your row is shown separately`() {
        val others = List(BOARD_SIZE) { entry("p$it", 500 + it) }
        val view = user.withNickname(nickname).copy(board = Board(week, time, others)).boardView()
        assertEquals(BOARD_SIZE, view.top.size)
        assertTrue(view.top.none { it.isYou })
        assertEquals(uid, view.you?.id)
    }

    @Test
    fun `nobody is first until it's been downloaded`() {
        val joined = user.withNickname(nickname)
        assertTrue(joined.boardView().top.isEmpty())
        assertTrue(joined.copy(board = Board(week, time, emptyList())).boardView().top.single().isYou)
    }

    @Test
    fun `last week's players and hidden users aren't shown`() {
        val old = Board("2020-W01", time, listOf(entry("a", 900)))
        assertTrue(user.copy(board = old).boardView().top.isEmpty())
        val hidden = user.withNickname(nickname).copy(
            hideFromBoard = true, board = Board(week, time, listOf(entry(uid, 900)))
        )
        assertTrue(hidden.boardView().top.isEmpty())
    }

    @Test
    fun `it's used for an hour, and says how old it is`() {
        fun at(ago: Long) = user.copy(board = Board(week, time - ago, emptyList()))
        assertFalse(user.isBoardFresh(time))
        assertTrue(at(0).isBoardFresh(time) && at(BOARD_CACHE_MS - 1).isBoardFresh(time))
        assertFalse(at(BOARD_CACHE_MS).isBoardFresh(time))
        assertFalse("the clock was moved back", at(-5000).isBoardFresh(time))
        assertFalse(user.copy(board = Board("2020-W01", time, emptyList())).isBoardFresh(time))

        assertNull(user.boardUpdated(time))
        assertEquals("Updated just now", at(59_000).boardUpdated(time)!!.en())
        assertEquals("Updated 1 min ago", at(60_000).boardUpdated(time)!!.en())
        assertEquals("Updated 59 min ago", at(BOARD_CACHE_MS - 1).boardUpdated(time)!!.en())
        assertEquals("Updated over 1 hour ago", at(BOARD_CACHE_MS).boardUpdated(time)!!.en())
    }

    // ---------- Publishing and downloading ----------

    @Test
    fun `it's downloaded at most once an hour`() {
        cloud.board["a"] = entry("a", 900)
        assertNull(refresh())
        assertEquals(listOf("a"), saved().board!!.entries.map { it.uid })
        assertNull(refresh())
        assertEquals(1, cloud.calls.count { it == "loadBoard" })
        time += BOARD_CACHE_MS
        assertNull(refresh())
        assertEquals(2, cloud.calls.count { it == "loadBoard" })
        assertFalse("looking doesn't put anyone on it", uid in cloud.board)
        assertFalse("downloading isn't a change to upload", saved().needsSync)
    }

    @Test
    fun `joining adds an entry, and drinks alone don't rewrite it`() {
        change { it.withNickname(nickname) }
        assertNull(sync())
        assertEquals(nickname, cloud.board.getValue(uid).name)
        assertEquals(saved().publishedEntry, cloud.board[uid])
        change { it.logWater(DRINKS.first(), 250, 100_000_000L) } // also earns a badge
        sync()
        cloud.calls.clear()
        change { it.logWater(DRINKS.first(), 250, 100_100_000L) }
        sync()
        assertFalse("publishEntry" in cloud.calls)
        // Opening the Dojo brings it up to date.
        assertNull(refresh())
        assertEquals(saved().weeklyPoints(), cloud.board.getValue(uid).weeklyPoints)
    }

    @Test
    fun `reaching the goal updates the entry`() {
        change { it.withNickname(nickname) }
        sync()
        change { it.logWater(DRINKS.first(), it.todayLog()!!.waterGoalMl, 100_000_000L) }
        assertNull(sync())
        assertEquals(1, cloud.board.getValue(uid).streak)
        assertEquals(20, cloud.board.getValue(uid).weeklyPoints)
    }

    @Test
    fun `hiding deletes the entry, even if it has to wait for internet`() {
        change { it.withNickname(nickname) }
        sync()
        change { it.withHidden(true) }
        cloud.isOnline = false
        assertEquals(CloudError.NO_INTERNET, sync())
        cloud.isOnline = true
        cloud.failures["publishEntry"] = CloudError.NOT_ALLOWED
        assertEquals(CloudError.NOT_ALLOWED, sync())
        assertTrue("still waiting to be deleted", saved().needsSync && uid in cloud.board)
        cloud.failures.clear()
        assertNull(sync())
        assertFalse(uid in cloud.board)
        assertFalse(saved().needsSync)

        change { it.withHidden(false) }
        assertNull(sync())
        assertTrue("they can show themselves again", uid in cloud.board)
    }

    @Test
    fun `hiding deletes an entry that this phone didn't add`() {
        change { it.withNickname(nickname) }
        sync()
        // Like a new phone: the entry is in the cloud, but this phone doesn't know about it.
        runBlocking { repo.updateSynced { it.copy(publishedEntry = null) } }
        change { it.withHidden(true) }
        assertNull(sync())
        assertFalse(uid in cloud.board)
        assertFalse("it's only deleted once", saved().removeEntry)
    }

    @Test
    fun `another phone can't bring back a deleted account`() {
        change { it.withNickname(nickname).logWater(DRINKS.first(), 250, 1L) }
        // Deleted on another phone. This one is still logged in.
        cloud.profiles.clear()
        assertEquals(CloudError.SIGNED_OUT, sync())
        assertEquals(CloudError.SIGNED_OUT, refresh())
        runBlocking { repo.updateSynced { it.copy(dirtyDays = emptySet()) } }
        assertEquals("nor its profile", CloudError.SIGNED_OUT, sync())
        runBlocking { repo.updateSynced { it.copy(dirtyState = false) } }
        assertEquals("nor its leaderboard entry", CloudError.SIGNED_OUT, refresh())
        assertTrue(cloud.profiles.isEmpty() && cloud.days.isEmpty() && cloud.states.isEmpty() && cloud.board.isEmpty())
        assertFalse("nothing is lost on this phone", saved().days.isEmpty())
    }

    @Test
    fun `another phone can't put a hidden user back`() {
        change { it.withNickname(nickname) }
        sync()
        // Hidden on another phone. This one doesn't know yet.
        cloud.states[uid] = cloud.states.getValue(uid) + ("settings" to mapOf("hidden" to true))
        cloud.board.remove(uid)
        change { it.logWater(DRINKS.first(), 250, 1L).logWater(DRINKS.first(), 250, 2L) }
        runBlocking { repo.updateSynced { it.copy(dirtyDays = emptySet(), dirtyState = false) } }
        assertNull(refresh())
        assertFalse(uid in cloud.board)
        assertTrue("this phone knows now", saved().hideFromBoard)
    }

    @Test
    fun `the nickname and hiding come back on a new phone`() {
        change { it.withNickname(nickname).withHidden(true) }
        sync()
        change { AppData(introSeen = true) }
        assertNull(runBlocking { AccountManager(repo, cloud).logIn(email, "river-Lotus42") })
        assertEquals(nickname, saved().nickname)
        assertTrue(saved().hideFromBoard)
    }

    @Test
    fun `if it can't be downloaded, the last one is kept`() {
        cloud.board["a"] = entry("a", 900)
        refresh()
        time += BOARD_CACHE_MS
        cloud.isOnline = false
        assertEquals(CloudError.NO_INTERNET, refresh())
        assertEquals(1, saved().boardView().top.size)
    }

    @Test
    fun `guests never download it`() {
        change { AppData(profile = sampleProfile).asGuest().withToday() }
        cloud.calls.clear()
        assertNull(refresh())
        assertTrue(cloud.calls.isEmpty())
    }

    @Test
    fun `deleting an account takes it off the leaderboard`() {
        change { it.withNickname(nickname) }
        sync()
        assertNull(runBlocking { AccountManager(repo, cloud).deleteAccount("river-Lotus42") })
        assertTrue(cloud.board.isEmpty())
    }
}
