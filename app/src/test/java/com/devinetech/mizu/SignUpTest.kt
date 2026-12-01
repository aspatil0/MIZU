package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.AccountManager
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudUser
import com.devinetech.mizu.cloud.newUserDoc
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Field
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MizuJson
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.PasswordStrength
import com.devinetech.mizu.data.PendingSignUp
import com.devinetech.mizu.data.ProfileDraft
import com.devinetech.mizu.data.StartStep
import com.devinetech.mizu.data.accountErrors
import com.devinetech.mizu.data.emailError
import com.devinetech.mizu.data.passwordError
import com.devinetech.mizu.data.passwordStrength
import com.devinetech.mizu.data.startStep
import com.devinetech.mizu.data.todayLog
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

/** The sign-up rules, and an order of saving that never leaves an account without a profile. */
@RunWith(RobolectricTestRunner::class)
class SignUpTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = MizuRepository(app)
    private val cloud = FakeCloud()
    private val accounts = AccountManager(repo, cloud) { 1000L }

    private val email = "asha@example.com"
    private val password = "river-Lotus42"

    @Before
    fun setUp() {
        runBlocking { repo.update { AppData(introSeen = true) } }
    }

    private fun saved() = runBlocking { repo.data.first() }
    private fun signUp(address: String = email, secret: String = password) =
        runBlocking { accounts.signUp(address, secret, sampleProfile) }

    // ---------- Saving in the right order ----------

    @Test
    fun `the profile is in the cloud before the app opens`() {
        assertNull(signUp(" $email "))
        assertEquals(listOf("signOut", "signUp", "currentUser", "createProfile", "sendVerificationEmail"), cloud.calls)
        assertEquals(sampleProfile, cloud.profiles.getValue("uid-$email"))

        val d = saved()
        assertEquals(AppMode.ACCOUNT, d.mode)
        assertEquals(Account("uid-$email", email, 1000L), d.account)
        assertEquals(StartStep.HOME, d.startStep)
        assertNotNull(d.todayLog())
        assertNull(d.pendingSignUp)
    }

    @Test
    fun `if the profile can't be saved, the app stays closed until a retry works`() {
        cloud.failures["createProfile"] = CloudError.NO_INTERNET
        assertEquals(CloudError.NO_INTERNET, signUp())
        assertEquals(StartStep.FINISH_SIGN_UP, saved().startStep)
        assertNull(saved().profile)
        assertEquals(CloudError.NO_INTERNET, runBlocking { accounts.retryProfile() })

        cloud.failures.clear()
        assertNull(runBlocking { accounts.retryProfile() })
        assertEquals(StartStep.HOME, saved().startStep)
        assertEquals(setOf("uid-$email"), cloud.profiles.keys)
        assertEquals("only one account was created", 1, cloud.calls.count { it == "signUp" })
    }

    @Test
    fun `a sign-up carries on after the app closes while saving the profile`() {
        cloud.failures["createProfile"] = CloudError.NO_INTERNET
        signUp()
        cloud.failures.clear()
        assertNull(runBlocking { AccountManager(repo, cloud).resumeSignUp() })
        assertEquals(StartStep.HOME, saved().startStep)
        assertNotNull(cloud.profiles["uid-$email"])
    }

    @Test
    fun `a sign-up carries on if the app closes just after the account is created`() {
        // The account exists, but its uid was never noted.
        cloud.user = CloudUser("uid-$email", email)
        runBlocking { repo.update { it.copy(pendingSignUp = PendingSignUp(email, sampleProfile, 5L)) } }
        assertNull(runBlocking { accounts.resumeSignUp() })
        assertEquals(Account("uid-$email", email, 5L), saved().account)
        assertNotNull(cloud.profiles["uid-$email"])
    }

    @Test
    fun `unfinished details are cleared if the account was never created`() {
        runBlocking { repo.update { it.copy(pendingSignUp = PendingSignUp(email, sampleProfile, 5L)) } }
        assertNull(runBlocking { accounts.resumeSignUp() })
        assertEquals(AppData(introSeen = true), saved())
    }

    @Test
    fun `opening the app never uses the cloud without an unfinished sign-up`() {
        runBlocking { repo.update { AppData(mode = AppMode.GUEST, profile = sampleProfile) } }
        assertNull(runBlocking { accounts.resumeSignUp() })
        assertTrue(cloud.calls.isEmpty())
    }

    @Test
    fun `trying again after a lost reply reuses the new account with the latest password`() {
        cloud.loseSignUpReply = true
        assertEquals(CloudError.NO_INTERNET, signUp(secret = "first-Choice1"))
        cloud.loseSignUpReply = false
        assertNull(signUp(secret = password))
        assertEquals(mapOf(email to password), cloud.passwords)
        assertEquals(1, cloud.calls.count { it == "signUp" })
        assertEquals(StartStep.HOME, saved().startStep)
    }

    @Test
    fun `changing the email after a lost reply removes the first account`() {
        cloud.loseSignUpReply = true
        signUp("typo@example.com")
        cloud.loseSignUpReply = false
        assertNull(signUp())
        assertEquals(setOf(email), cloud.passwords.keys)
        assertEquals(setOf("uid-$email"), cloud.profiles.keys)
    }

    @Test
    fun `an older login is never reused for a new sign-up`() {
        cloud.user = CloudUser("someone-else", email)
        cloud.failures["signUp"] = CloudError.NO_INTERNET
        assertEquals(CloudError.NO_INTERNET, signUp())
        cloud.failures.clear()
        assertNull(signUp())
        assertFalse("setPassword" in cloud.calls)
        assertEquals("uid-$email", saved().account?.uid)
    }

    @Test
    fun `an email that's already used changes nothing`() {
        cloud.passwords[email] = "their-Password1"
        assertEquals(CloudError.EMAIL_IN_USE, signUp())
        assertEquals(AppData(introSeen = true), saved())
        assertEquals("their-Password1", cloud.passwords[email])
        assertTrue(cloud.profiles.isEmpty())
    }

    @Test
    fun `cancelling deletes the new account`() {
        cloud.failures["createProfile"] = CloudError.NOT_ALLOWED
        signUp()
        cloud.failures["cancelSignUp"] = CloudError.NO_INTERNET
        assertEquals(CloudError.NO_INTERNET, runBlocking { accounts.cancelSignUp() })
        assertEquals("kept until it's deleted", StartStep.FINISH_SIGN_UP, saved().startStep)

        cloud.failures.clear()
        assertNull(runBlocking { accounts.cancelSignUp() })
        assertTrue(cloud.passwords.isEmpty() && cloud.profiles.isEmpty())
        assertEquals(StartStep.WELCOME, saved().startStep)
    }

    @Test
    fun `nobody gets stuck if their login stops working`() {
        cloud.failures["createProfile"] = CloudError.NOT_ALLOWED
        signUp()
        cloud.user = null
        assertEquals(CloudError.SIGNED_OUT, runBlocking { accounts.retryProfile() })
        assertNull(runBlocking { accounts.cancelSignUp() })
        assertEquals(StartStep.WELCOME, saved().startStep)
    }

    // ---------- Age and privacy ----------

    @Test
    fun `nothing about anyone under 18 reaches the cloud`() {
        val result = runBlocking { accounts.signUp(email, password, sampleProfile.copy(age = 17)) }
        assertEquals(CloudError.UNDER_AGE, result)
        assertTrue(cloud.calls.isEmpty())
        assertEquals(AppData(introSeen = true), saved())
        assertNull(runBlocking { accounts.signUp(email, password, sampleProfile.copy(age = 18)) })
    }

    @Test
    fun `without the Firebase file, nothing is tried`() {
        cloud.isConfigured = false
        assertEquals(CloudError.NOT_CONFIGURED, signUp())
        assertTrue(cloud.calls.isEmpty())
        assertNull(saved().pendingSignUp)
    }

    @Test
    fun `the password is never saved`() {
        cloud.failures["createProfile"] = CloudError.NO_INTERNET
        signUp()
        assertFalse(password in MizuJson.encode(saved()))
        cloud.failures.clear()
        runBlocking { accounts.retryProfile() }
        assertFalse(password in MizuJson.encode(saved()))
        assertFalse(password in newUserDoc(CloudUser("u", email), sampleProfile, 1L).toString())
    }

    @Test
    fun `the cloud gets the full profile`() {
        assertEquals(
            mapOf(
                "schema" to 1,
                "profile" to mapOf(
                    "name" to sampleProfile.name, "email" to email, "age" to sampleProfile.age,
                    "sex" to sampleProfile.sex.name, "heightCm" to sampleProfile.heightCm,
                    "weightKg" to sampleProfile.weightKg.toDouble(),
                    "targetWeightKg" to sampleProfile.targetWeightKg.toDouble(),
                    "goal" to sampleProfile.goal.name, "activity" to sampleProfile.activity.name,
                    "climate" to sampleProfile.climate.name, "createdAt" to 7L
                )
            ),
            newUserDoc(CloudUser("u", email), sampleProfile, 7L)
        )
    }

    // ---------- Checking what's typed ----------

    @Test
    fun `emails are checked`() {
        listOf("asha@example.com", " asha.k+mizu@mail.example.co.in ", "a_b-c@x-y.org")
            .forEach { assertNull(it, emailError(it)) }
        listOf("", "asha", "asha@", "@example.com", "asha@example", "a b@example.com", "a..b@example.com",
            "asha@-example.com", "asha@example..com", "asha@example.c")
            .forEach { assertNotNull(it, emailError(it)) }
    }

    @Test
    fun `passwords need 8 characters, a letter and a number`() {
        listOf("", "abc1", "abcdefgh", "12345678", "!!!!1234").forEach { assertNotNull(it, passwordError(it)) }
        listOf("abcdefg1", "river-Lotus42").forEach { assertNull(it, passwordError(it)) }
    }

    @Test
    fun `the strength meter isn't fooled by common passwords`() {
        assertNull(passwordStrength(""))
        listOf("abc", "Password1234!", "aaaaaaa1", "qwerty12345678AB").forEach {
            assertEquals(it, PasswordStrength.WEAK, passwordStrength(it))
        }
        assertEquals(PasswordStrength.GOOD, passwordStrength("tulip7rain"))
        assertEquals(PasswordStrength.STRONG, passwordStrength(password))
    }

    @Test
    fun `the first step lists everything that's wrong`() {
        assertEquals(
            setOf(Field.NAME, Field.EMAIL, Field.PASSWORD, Field.POLICY),
            accountErrors(" ", "", "", "", agreed = false).keys
        )
        assertEquals(setOf(Field.CONFIRM), accountErrors("Asha", email, password, "other", agreed = true).keys)
        assertTrue(accountErrors("Asha", email, password, password, agreed = true).isEmpty())
    }

    private val draft = ProfileDraft(name = " Asha ", age = "24", height = "162", weight = "58,5")

    @Test
    fun `body details need sensible numbers`() {
        assertTrue(draft.bodyErrors().isEmpty())
        assertEquals(setOf(Field.AGE, Field.HEIGHT, Field.WEIGHT), ProfileDraft().bodyErrors().keys)
        listOf("4", "101", "abc").forEach { assertEquals(setOf(Field.AGE), draft.copy(age = it).bodyErrors().keys) }
        listOf("89", "231").forEach { assertEquals(setOf(Field.HEIGHT), draft.copy(height = it).bodyErrors().keys) }
        listOf("14", "251", "NaN", "1e9").forEach {
            assertEquals(setOf(Field.WEIGHT), draft.copy(weight = it).bodyErrors().keys)
        }
        assertEquals(setOf(Field.TARGET), draft.copy(target = "5").bodyErrors().keys)
        assertNull(draft.copy(weight = "").toProfile())
    }

    @Test
    fun `a finished draft becomes a profile`() {
        val profile = draft.copy(goal = Goal.BUILD).toProfile()!!
        assertEquals("Asha", profile.name)
        assertEquals(58.5f, profile.weightKg, 0f)
        assertEquals("no target means no change", 58.5f, profile.targetWeightKg, 0f)
        assertEquals(60f, draft.copy(target = "60").toProfile()!!.targetWeightKg, 0f)
        assertEquals("Gain muscle", profile.goal.label)
    }

    @Test
    fun `age decides who can have an account and who's in kid mode`() {
        fun at(age: Int) = draft.copy(age = "$age")
        assertEquals(listOf(true, true, false), listOf(5, 17, 18).map { at(it).isTooYoungForAccount })
        assertEquals(listOf(true, false), listOf(13, 14).map { at(it).isKid })
        assertFalse("not until there's a real age", draft.copy(age = "1").isTooYoungForAccount)

        // Kid mode has no target weight or weight goal, even if they were filled in before the age.
        val kid = at(10).copy(target = "5", goal = Goal.LOSE)
        assertTrue(kid.bodyErrors().isEmpty())
        assertEquals(Goal.MAINTAIN, kid.toProfile()!!.goal)
        assertEquals(58.5f, kid.toProfile()!!.targetWeightKg, 0f)
    }
}
