package com.devinetech.mizu

import android.app.Activity
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.billing.CONTACT_URL
import com.devinetech.mizu.billing.CodeEntitlementRepository
import com.devinetech.mizu.billing.PurchaseResult
import com.devinetech.mizu.billing.UnlockCodes
import com.devinetech.mizu.data.planForProducts
import com.devinetech.mizu.data.withPurchase
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Board
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CodeLimits
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.FillTheme
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.activeInterval
import com.devinetech.mizu.data.activeTheme
import com.devinetech.mizu.data.boardView
import com.devinetech.mizu.data.canCollect
import com.devinetech.mizu.data.codeWaitMs
import com.devinetech.mizu.data.customReminders
import com.devinetech.mizu.data.disciplineScore
import com.devinetech.mizu.data.hasNewDailyBuddy
import com.devinetech.mizu.data.includes
import com.devinetech.mizu.data.intervalFor
import com.devinetech.mizu.data.legendPerks
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.nextCharacterId
import com.devinetech.mizu.data.redeem
import com.devinetech.mizu.data.shouldRemindWater
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.weekId
import com.devinetech.mizu.data.withNickname
import com.devinetech.mizu.data.withPremium
import com.devinetech.mizu.data.withToday
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.LocalDateTime

/** Uses made-up codes. The real ones must never be written down here. */
@RunWith(RobolectricTestRunner::class)
class PremiumTest {

    private val free = AppData(profile = sampleProfile).withToday()
    private val t0 = 1_800_000_000_000L

    private val fakeCodes: (String) -> Premium? = { code ->
        when (code) {
            "1111" -> Premium.STARTER
            "2222" -> Premium.PRO
            "3333" -> Premium.LEGEND
            else -> null
        }
    }

    private fun AppData.fullDays(days: Int): AppData {
        var d = this
        repeat(days) { i ->
            d = d.logWater(DRINKS.first(), d.todayLog()!!.waterGoalMl)
            if (i < days - 1) d = d.copy(dayOffset = d.dayOffset + 1).withToday()
        }
        return d
    }

    private fun AppData.tryCode(code: String, now: Long = t0) = redeem(code, now, fakeCodes)

    private fun AppData.wrong(times: Int, now: Long = t0): AppData {
        var d = this
        repeat(times) { d = d.tryCode("0000", now).first }
        return d
    }

    // ---- What each package includes ----

    @Test
    fun `each package unlocks the right buddies`() {
        fun count(plan: Premium) = Buddies.all.count { free.copy(premium = plan).canCollect(it) }
        assertEquals(listOf(20, 40, 60, 60), Premium.entries.map(::count))
        val starter = free.copy(premium = Premium.STARTER)
        assertTrue("buddy 40", starter.canCollect(Buddies.all[39]))
        assertFalse("buddy 41", starter.canCollect(Buddies.all[40]))
    }

    @Test
    fun `each package unlocks the right extras`() {
        fun who(check: (Premium) -> Boolean) = Premium.entries.filter(check)
        val proUp = listOf(Premium.PRO, Premium.LEGEND)
        assertEquals(Premium.entries.toList(), who { it.includes(FillTheme.BUDDY) })
        assertEquals(listOf(Premium.STARTER) + proUp, who { it.includes(FillTheme.TREE) })
        assertEquals(proUp, who { it.includes(FillTheme.BODY) })
        assertEquals(proUp, who { it.customReminders })
        assertEquals(proUp, who { it.disciplineScore })
        assertEquals(listOf(Premium.LEGEND), who { it.legendPerks })
    }

    @Test
    fun `only a Legend user has the Legend badge in the Dojo`() {
        val user = free.copy(mode = AppMode.ACCOUNT, account = Account("me", "me@example.com", 1L))
            .withNickname("Splashy Otter 42")
        val week = weekId(user.today())
        val board = Board(week, 1L, listOf(BoardEntry("other", "Calm Fox 11", "Recruit", 1, 10, week)))
        fun badges(plan: Premium) = user.copy(premium = plan, board = board).boardView().top.filter { it.legend }
        assertTrue(badges(Premium.PRO).isEmpty())
        assertTrue(badges(Premium.LEGEND).single().isYou)
    }

    @Test
    fun `free users collect 20 buddies, then their crew takes turns`() {
        val d = free.fullDays(25)
        assertEquals(Buddies.all.take(20).map { it.id }, d.collected)
        assertFalse(d.hasNewDailyBuddy())
        assertTrue(d.nextCharacterId() in d.collected)
    }

    @Test
    fun `upgrading adds the Legendary buddies already earned`() {
        val d = free.fullDays(25)
        val starter = d.withPremium(Premium.STARTER)
        assertEquals("only buddy 35 is in Starter", listOf("mecha_kenji"), starter.collected - d.collected.toSet())
        val pro = starter.withPremium(Premium.PRO)
        assertEquals(listOf("blaze", "nebula"), pro.collected - starter.collected.toSet())
        assertEquals("chai", pro.nextCharacterId())
    }

    @Test
    fun `without a package, saved choices are kept but not used`() {
        val choices = free.copy(
            fillTheme = FillTheme.BODY, reminders = ReminderSettings(enabled = true, intervalMin = 45)
        )
        assertEquals(FillTheme.BUDDY, choices.activeTheme)
        assertEquals(60, choices.activeInterval)
        val pro = choices.withPremium(Premium.PRO)
        assertEquals(FillTheme.BODY, pro.activeTheme)
        assertEquals(45, pro.activeInterval)
    }

    @Test
    fun `without custom reminders, an interval moves up to a standard one`() {
        fun used(minutes: Int) = ReminderSettings(intervalMin = minutes).intervalFor(Premium.STARTER)
        assertEquals(listOf(30, 30, 90, 180), listOf(20, 30, 75, 500).map(::used))
    }

    @Test
    fun `reminders use the allowed interval`() {
        val noon = LocalDateTime.of(2026, 3, 2, 12, 0)
        val d = free.copy(reminders = ReminderSettings(enabled = true, intervalMin = 45))
            .logWater(DRINKS.first(), 250, now = t0)
        assertFalse(d.shouldRemindWater(noon, t0 + 50 * 60_000L))
        assertTrue(d.copy(premium = Premium.PRO).shouldRemindWater(noon, t0 + 50 * 60_000L))
    }

    // ---- Codes ----

    @Test
    fun `a correct code unlocks its package, and it's still there after saving`() {
        val (d, result) = free.tryCode("2222")
        assertEquals(RedeemResult.Unlocked(Premium.PRO), result)
        assertEquals(Premium.PRO, MizuJson.decodeOrNull(MizuJson.encode(d))!!.premium)
    }

    @Test
    fun `a bigger code upgrades, and a smaller one never downgrades`() {
        val starter = free.tryCode("1111").first
        val legend = starter.tryCode("3333")
        assertEquals(RedeemResult.Unlocked(Premium.LEGEND), legend.second)
        val (after, result) = legend.first.tryCode("1111")
        assertEquals(RedeemResult.AlreadyIncluded(Premium.LEGEND), result)
        assertEquals(Premium.LEGEND, after.premium)
    }

    @Test
    fun `five wrong codes mean a 60-second wait, even for a correct code`() {
        assertEquals(RedeemResult.Invalid(4), free.tryCode("0000").second)
        assertEquals(RedeemResult.Invalid(1), free.wrong(3).tryCode("0000").second)

        val locked = free.wrong(5)
        assertEquals(CodeLimits.LOCK_MS, locked.codeWaitMs(t0))
        assertEquals(RedeemResult.Locked(1), locked.tryCode("2222", t0 + 59_999).second)
        assertEquals(Premium.NONE, locked.tryCode("2222", t0 + 59_999).first.premium)
        assertEquals(RedeemResult.Unlocked(Premium.PRO), locked.tryCode("2222", t0 + 60_000).second)
        assertEquals("there are 5 new tries", RedeemResult.Invalid(4), locked.tryCode("0000", t0 + 60_000).second)
    }

    @Test
    fun `restarting the app doesn't skip the wait`() {
        val restarted = MizuJson.decodeOrNull(MizuJson.encode(free.wrong(5)))!!
        assertEquals(RedeemResult.Locked(30_000), restarted.tryCode("2222", t0 + 30_000).second)
    }

    @Test
    fun `moving the clock back can't lock anyone out for hours`() {
        assertEquals(0L, free.wrong(5).codeWaitMs(t0 - 3_600_000))
    }

    @Test
    fun `a correct code clears earlier wrong tries`() {
        val d = free.wrong(4).tryCode("1111").first
        assertEquals(RedeemResult.Invalid(4), d.tryCode("0000").second)
    }

    @Test
    fun `there are three codes, stored only as SHA-256 hashes`() {
        assertEquals(3, UnlockCodes.hashes.size)
        assertTrue(UnlockCodes.hashes.all { Regex("[0-9a-f]{64}").matches(it) })
        // A well-known example: the SHA-256 of "abc".
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", UnlockCodes.sha256("abc")
        )
        listOf("", "1111", "2222", "3333", "0000").forEach { assertNull(UnlockCodes.planFor(it)) }
    }

    /** Looks for any standalone four-digit number in the repo that's really one of the codes. */
    @Test
    fun `the real codes are not written down anywhere in the repo`() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").exists() }
        val fourDigits = Regex("(?<![0-9A-Za-z.#])[0-9]{4}(?![0-9A-Za-z])")
        val types = setOf("kt", "kts", "md", "xml", "yml", "py", "sh", "js", "rules", "html")
        val leaks = root.walkTopDown()
            .onEnter { it.name !in setOf("build", ".gradle", ".git", ".idea", ".kotlin", "node_modules") }
            .filter { it.isFile && it.extension in types && !it.path.contains("drawable") }
            .filter { file -> fourDigits.findAll(file.readText()).any { UnlockCodes.planFor(it.value) != null } }
            .map { it.name }.toList()
        assertEquals("a real code is written in these files", emptyList<String>(), leaks)
    }

    // ---- The repository ----

    private val repo = MizuRepository(ApplicationProvider.getApplicationContext())

    @Test
    fun `a Google Play purchase raises the package and never lowers it`() {
        assertEquals(Premium.PRO, planForProducts(listOf("mizu_starter", "mizu_pro")))
        assertEquals(Premium.NONE, planForProducts(listOf("something_else")))
        assertEquals(Premium.PRO, free.withPurchase(Premium.PRO, t0).premium)
        assertEquals(Premium.PRO, free.withPurchase(Premium.PRO, t0).withPurchase(Premium.STARTER, t0).premium)
    }

    @Test
    fun `redeeming through the repository saves the package`() = runBlocking {
        repo.update { free }
        val codes = CodeEntitlementRepository(repo, fakeCodes) { t0 }
        assertEquals(RedeemResult.Invalid(4), codes.redeem("9999"))
        assertEquals(Premium.NONE, codes.plan.first())
        assertEquals(RedeemResult.Unlocked(Premium.STARTER), codes.redeem("1111"))
        assertEquals(Premium.STARTER, codes.plan.first())
        assertEquals(Premium.STARTER, MizuRepository(ApplicationProvider.getApplicationContext()).data.first().premium)
    }

    @Test
    fun `Get Premium opens the contact page and unlocks nothing`() = runBlocking {
        repo.update { free }
        val activity = Robolectric.buildActivity(Activity::class.java).get()
        val result = CodeEntitlementRepository(repo, fakeCodes).purchase(activity, Premium.PRO)
        assertEquals(PurchaseResult.CONTACT_OPENED, result)
        val opened = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, opened.action)
        assertEquals("https://patiladityaraj.netlify.app/#contact", opened.dataString)
        assertEquals(CONTACT_URL, opened.dataString)
        assertEquals(Premium.NONE, repo.data.first().premium)
    }
}
