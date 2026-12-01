package com.devinetech.mizu

import com.devinetech.mizu.cloud.isHidden
import com.devinetech.mizu.cloud.toCloud
import com.devinetech.mizu.cloud.toCloudState
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.BOARD_SIZE
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.MAX_WEEKLY_POINTS
import com.devinetech.mizu.data.MIN_ACCOUNT_AGE
import com.devinetech.mizu.data.NICKNAME_FIRST
import com.devinetech.mizu.data.NICKNAME_SECOND
import com.devinetech.mizu.data.RANKS
import com.devinetech.mizu.data.weekId
import com.devinetech.mizu.data.withHidden
import com.devinetech.mizu.data.withToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * If firestore.rules and the app disagree, Firestore refuses what the app sends. Whether the
 * rules themselves work is tested on a local emulator, in tools/rules.
 */
class RulesMatchAppTest {

    private val rules = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }
        .let { File(it, "firestore.rules").readText() }

    private fun assertInRules(text: String) = assertTrue("firestore.rules should contain: $text", text in rules)

    private fun numberAfter(text: String): Int =
        Regex(Regex.escape(text) + "([0-9]+)").findAll(rules).single().groupValues[1].toInt()

    @Test
    fun `the limits are the same`() {
        assertEquals(MAX_WEEKLY_POINTS, numberAfter("entry.weeklyPoints <= "))
        assertEquals(MIN_ACCOUNT_AGE, numberAfter("user.profile.age >= "))
        assertEquals(BOARD_SIZE, numberAfter("request.query.limit <= "))
    }

    @Test
    fun `the nickname words and ranks are the same`() {
        assertInRules("'^(${NICKNAME_FIRST.joinToString("|")}) (${NICKNAME_SECOND.joinToString("|")}) [1-9][0-9]\$'")
        assertInRules("entry.rank in [${RANKS.joinToString { "'${it.name}'" }}]")
    }

    @Test
    fun `entries have the fields that the rules expect`() {
        val fields = BoardEntry("me", "Calm Fox 11", "Recruit", 1, 10, "2026-W49").toCloud().keys
            .joinToString { "'$it'" }
        assertInRules("hasOnly([$fields])")
        assertInRules("hasAll([$fields])")

        val week = Regex("weekId\\.matches\\('(.+?)'\\)").find(rules)!!.groupValues[1].toRegex()
        (0L..800L).map { weekId(LocalDate.of(2026, 1, 1).plusDays(it)) }
            .forEach { assertTrue(it, week.matches(it)) }
    }

    @Test
    fun `the rules check fields that the app saves`() {
        assertInRules("user.profile.age is int")
        assertTrue(sampleProfile.toCloud("asha@example.com", 1L)["age"] is Int)

        assertInRules("get(['settings', 'hidden'], false)")
        val data = AppData(profile = sampleProfile).withToday()
        assertEquals(false, isHidden(data.toCloudState(1L)))
        assertEquals(true, isHidden(data.withHidden(true).toCloudState(1L)))
    }
}
