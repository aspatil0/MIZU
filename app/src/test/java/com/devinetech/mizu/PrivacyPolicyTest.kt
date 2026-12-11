package com.devinetech.mizu

import com.devinetech.mizu.data.CLOUD_NOTICE
import com.devinetech.mizu.data.HEALTH_NOTE
import com.devinetech.mizu.data.MIN_ACCOUNT_AGE
import com.devinetech.mizu.data.PRIVACY_URL
import com.devinetech.mizu.data.DELETE_ACCOUNT_URL
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks that the app, the privacy policy and the README say the same things. */
class PrivacyPolicyTest {

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    private fun text(path: String) = File(root, path).readText().replace(Regex("\\s+"), " ")

    private val policy = text("docs/privacy.html")
    private val readme = text("README.md")

    @Test
    fun `Google Play's health wording is in the app, the policy and the store description`() {
        val wording = "not a medical device and does not diagnose, treat, cure, or prevent any medical condition"
        assertTrue(wording in HEALTH_NOTE && "healthcare professional" in HEALTH_NOTE)
        assertTrue(HEALTH_NOTE in policy)
        assertTrue(HEALTH_NOTE in readme)
    }

    @Test
    fun `Google Play gets links that work`() {
        assertTrue("id=\"delete-account\"" in policy)
        assertTrue(PRIVACY_URL in readme)
        assertTrue(DELETE_ACCOUNT_URL in readme)
        assertTrue("the policy links to the delete page", DELETE_ACCOUNT_URL in policy)
    }

    @Test
    fun `the policy has the same age limit and covers everything in the notice`() {
        assertTrue("Nobody under $MIN_ACCOUNT_AGE can create an account" in policy)
        listOf("name", "email", "body details", "drinks", "meals", "progress", "Firebase", "crash reports").forEach {
            assertTrue(it, it in CLOUD_NOTICE && policy.contains(it, ignoreCase = true))
        }
    }
}
