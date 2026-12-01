package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.AccountManager
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudProfile
import com.devinetech.mizu.cloud.CloudUser
import com.devinetech.mizu.cloud.authError
import com.devinetech.mizu.cloud.newUserDoc
import com.devinetech.mizu.cloud.profileFromCloud
import com.devinetech.mizu.data.Account
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.Field
import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.PendingSignUp
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.StartStep
import com.devinetech.mizu.data.loginErrors
import com.devinetech.mizu.data.newPasswordErrors
import com.devinetech.mizu.data.profileMinAge
import com.devinetech.mizu.data.startStep
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.withToday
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

/** Logging in and out, passwords and deleting an account. */
@RunWith(RobolectricTestRunner::class)
class LoginTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val repo = MizuRepository(app)
    private val cloud = FakeCloud()
    private val accounts = AccountManager(repo, cloud) { 1000L }

    private val email = "asha@example.com"
    private val uid = "uid-$email"
    private val password = "river-Lotus42"

    private fun saved() = runBlocking { repo.data.first() }
    private fun save(data: AppData) = runBlocking { repo.update { data } }
    private fun logIn(secret: String = password) = runBlocking { accounts.logIn(" $email ", secret) }

    @Before
    fun setUp() {
        save(AppData(introSeen = true))
        cloud.passwords[email] = password
        cloud.profiles[uid] = sampleProfile
    }

    /** Someone who's logged in and has used the app. */
    private fun loggedIn(): AppData {
        cloud.user = CloudUser(uid, email)
        val data = AppData(
            profile = sampleProfile, collected = listOf("mizu"), premium = Premium.PRO, introSeen = true,
            mode = AppMode.ACCOUNT, account = Account(uid, email, 1L)
        ).withToday()
        save(data)
        return data
    }

    // ---------- Logging in ----------

    @Test
    fun `the same email and password bring back the profile`() {
        assertNull(logIn())
        val d = saved()
        assertEquals(AppMode.ACCOUNT, d.mode)
        assertEquals(sampleProfile, d.profile)
        assertEquals(uid, d.account?.uid)
        assertEquals(StartStep.HOME, d.startStep)
        assertNotNull(d.todayLog())
    }

    @Test
    fun `a wrong password or unknown email changes nothing`() {
        assertEquals(CloudError.WRONG_LOGIN, logIn("wrong-Password1"))
        assertEquals(CloudError.WRONG_LOGIN, runBlocking { accounts.logIn("nobody@example.com", password) })
        assertEquals(AppData(introSeen = true), saved())
        assertNull(cloud.user)
    }

    @Test
    fun `nobody is left half logged in if their profile can't be loaded`() {
        cloud.failures["loadUser"] = CloudError.NO_INTERNET
        assertEquals(CloudError.NO_INTERNET, logIn())
        assertNull(cloud.user)
        assertEquals(AppData(introSeen = true), saved())
        assertEquals("their profile is untouched", sampleProfile, cloud.profiles[uid])
    }

    @Test
    fun `without the Firebase file, login isn't tried`() {
        cloud.isConfigured = false
        assertEquals(CloudError.NOT_CONFIGURED, logIn())
        assertTrue(cloud.calls.isEmpty())
    }

    // ---------- Accounts without a profile ----------

    @Test
    fun `an account without a profile has to finish it first`() {
        cloud.profiles.clear()
        assertNull(logIn())
        assertEquals(StartStep.COMPLETE_PROFILE, saved().startStep)
        assertEquals(AppMode.NONE, saved().mode)

        assertNull(runBlocking { accounts.completeProfile(sampleProfile) })
        assertEquals(sampleProfile, cloud.profiles[uid])
        assertEquals(StartStep.HOME, saved().startStep)
        assertNull(saved().unfinishedAccount)
    }

    @Test
    fun `details kept from an interrupted sign-up are used`() {
        cloud.profiles.clear()
        save(AppData(introSeen = true, pendingSignUp = PendingSignUp(email.uppercase(), sampleProfile, 5L)))
        assertNull(logIn())
        assertEquals(sampleProfile, cloud.profiles[uid])
        assertEquals(StartStep.HOME, saved().startStep)
    }

    @Test
    fun `details kept for a different email are never used`() {
        cloud.profiles.clear()
        save(AppData(introSeen = true, pendingSignUp = PendingSignUp("other@example.com", sampleProfile, 5L)))
        assertNull(logIn())
        assertTrue(cloud.profiles.isEmpty())
        assertEquals(StartStep.COMPLETE_PROFILE, saved().startStep)
        assertNull(saved().pendingSignUp)
    }

    @Test
    fun `someone under 18 can't finish an account, and it's deleted before guest mode`() {
        cloud.profiles.clear()
        logIn()
        val young = sampleProfile.copy(age = 17)
        assertEquals(CloudError.UNDER_AGE, runBlocking { accounts.completeProfile(young) })
        assertTrue(cloud.profiles.isEmpty())

        cloud.failures["cancelSignUp"] = CloudError.NO_INTERNET
        assertEquals(CloudError.NO_INTERNET, runBlocking { accounts.deleteUnfinished() })
        assertEquals(StartStep.COMPLETE_PROFILE, saved().startStep)

        cloud.failures.clear()
        assertNull(runBlocking { accounts.deleteUnfinished() })
        assertTrue(cloud.passwords.isEmpty())
        assertEquals(AppMode.GUEST, saved().mode)
        assertEquals(StartStep.PROFILE, saved().startStep)
    }

    @Test
    fun `leaving an unfinished account signs out and keeps it for later`() {
        cloud.profiles.clear()
        logIn()
        assertNull(runBlocking { accounts.leaveUnfinished() })
        assertNull(cloud.user)
        assertEquals(StartStep.WELCOME, saved().startStep)
        assertTrue(email in cloud.passwords)
    }

    @Test
    fun `a guest who logs in to an account without a profile uses their own`() {
        cloud.profiles.clear()
        val guest = AppData(profile = sampleProfile, introSeen = true, mode = AppMode.GUEST).withToday()
        save(guest)
        assertNull(logIn())
        assertEquals(sampleProfile, cloud.profiles[uid])
        assertEquals("their progress was uploaded", guest.days.keys, cloud.days.getValue(uid).keys)
        assertEquals(AppMode.ACCOUNT, saved().mode)
        assertEquals(guest.days, saved().days)
    }

    // ---------- Passwords ----------

    @Test
    fun `a reset email is sent to the trimmed address`() {
        assertNull(runBlocking { accounts.resetPassword(" $email ") })
        assertEquals(listOf(email), cloud.resets)
        cloud.failures["sendPasswordReset"] = CloudError.TOO_MANY_TRIES
        assertEquals(CloudError.TOO_MANY_TRIES, runBlocking { accounts.resetPassword(email) })
    }

    @Test
    fun `changing the password needs the current one`() {
        loggedIn()
        val new = "cloud-Maple77"
        assertEquals(CloudError.WRONG_PASSWORD, runBlocking { accounts.changePassword("nope-Nope1", new) })
        assertEquals(password, cloud.passwords[email])
        assertNull(runBlocking { accounts.changePassword(password, new) })
        assertEquals(new, cloud.passwords[email])
    }

    // ---------- When a login stops working ----------

    @Test
    fun `logging in again needs the right password and changes nothing on the phone`() {
        val before = loggedIn()
        cloud.user = null
        assertEquals(CloudError.WRONG_PASSWORD, runBlocking { accounts.reconnect("nope-Nope1") })
        assertNull(cloud.user)
        assertNull(runBlocking { accounts.reconnect(password) })
        assertEquals(uid, cloud.user?.uid)
        assertEquals(before, saved())
        assertFalse("nothing is downloaded over it", "loadUser" in cloud.calls)
    }

    @Test
    fun `a different account with the same email is never used`() {
        val before = loggedIn().copy(account = Account("an-older-uid", email, 1L))
        save(AppData())
        save(before)
        cloud.user = null
        assertEquals(CloudError.SIGNED_OUT, runBlocking { accounts.reconnect(password) })
        assertNull(cloud.user)
        assertEquals(CloudError.SIGNED_OUT, runBlocking { accounts.deleteAccount(password) })
        assertEquals("the other account is untouched", sampleProfile, cloud.profiles[uid])
        assertEquals(before, saved())
    }

    @Test
    fun `an account can still be deleted if its login has stopped working`() {
        loggedIn()
        cloud.user = null
        assertEquals(CloudError.WRONG_PASSWORD, runBlocking { accounts.deleteAccount("nope-Nope1") })
        assertNull(runBlocking { accounts.deleteAccount(password) })
        assertTrue(cloud.profiles.isEmpty() && cloud.passwords.isEmpty())
        assertEquals(AppData(introSeen = true), saved())
    }

    // ---------- Logging out and deleting ----------

    @Test
    fun `logging out clears this phone but not the cloud`() {
        loggedIn()
        assertNull(runBlocking { accounts.logOut() })
        assertNull(cloud.user)
        assertEquals(AppData(introSeen = true), saved())
        assertEquals(StartStep.WELCOME, saved().startStep)
        assertEquals(sampleProfile, cloud.profiles[uid])

        assertNull(logIn())
        assertEquals(sampleProfile, saved().profile)
    }

    @Test
    fun `logging out doesn't skip the wait after wrong codes`() {
        save(loggedIn().copy(codeFails = 3, codeLockedUntil = 99))
        runBlocking { accounts.logOut() }
        assertEquals(AppData(introSeen = true, codeFails = 3, codeLockedUntil = 99), saved())
    }

    @Test
    fun `deleting needs the right password`() {
        val before = loggedIn()
        assertEquals(CloudError.WRONG_PASSWORD, runBlocking { accounts.deleteAccount("nope-Nope1") })
        assertEquals(before, saved())
        assertFalse("deleteEverything" in cloud.calls)
    }

    @Test
    fun `deleting removes everything in the cloud and on the phone`() {
        loggedIn()
        assertNull(runBlocking { accounts.deleteAccount(password) })
        assertTrue(cloud.profiles.isEmpty() && cloud.passwords.isEmpty())
        assertNull(cloud.user)
        assertEquals(AppData(introSeen = true), saved())
    }

    @Test
    fun `an unfinished deletion is remembered and can be tried again`() {
        val before = loggedIn()
        cloud.failures["deleteEverything"] = CloudError.NO_INTERNET
        assertEquals(CloudError.NO_INTERNET, runBlocking { accounts.deleteAccount(password) })
        assertEquals(before.copy(deletingAccount = true), saved())

        cloud.failures.clear()
        assertNull(runBlocking { accounts.deleteAccount(password) })
        assertEquals(AppData(introSeen = true), saved())
    }

    @Test
    fun `account users can't change their age to under 18`() {
        assertEquals(18, loggedIn().profileMinAge)
        assertEquals(5, AppData(mode = AppMode.GUEST).profileMinAge)
        assertEquals(5, AppData().profileMinAge)
    }

    // ---------- Reading what's in the cloud ----------

    @Test
    fun `a profile comes back from the cloud exactly as it was`() {
        val doc = newUserDoc(CloudUser(uid, email), sampleProfile, 7L)
        assertEquals(CloudProfile(sampleProfile, 7L), profileFromCloud(doc))
    }

    @Test
    fun `Firestore's own number types and unknown choices still load`() {
        val doc = mapOf(
            "somethingNew" to true,
            "profile" to mapOf(
                "name" to "Asha", "age" to 24L, "heightCm" to 162.0, "weightKg" to 58L, "climate" to "SPACE"
            )
        )
        val loaded = profileFromCloud(doc)!!
        assertEquals(24, loaded.profile.age)
        assertEquals(162, loaded.profile.heightCm)
        assertEquals(58f, loaded.profile.weightKg, 0f)
        assertEquals("no target means no change", 58f, loaded.profile.targetWeightKg, 0f)
        assertEquals(Climate.HOT, loaded.profile.climate)
    }

    @Test
    fun `a profile without the basics can't be read`() {
        assertNull(profileFromCloud(emptyMap()))
        assertNull(profileFromCloud(mapOf("profile" to "oops")))
        assertNull(profileFromCloud(mapOf("profile" to mapOf("name" to "Asha", "age" to "24"))))
    }

    // ---------- Messages ----------

    @Test
    fun `Firebase's error codes get the right message`() {
        mapOf(
            "ERROR_WRONG_PASSWORD" to CloudError.WRONG_PASSWORD,
            "ERROR_USER_NOT_FOUND" to CloudError.NO_ACCOUNT,
            "ERROR_INVALID_CREDENTIAL" to CloudError.WRONG_LOGIN,
            "ERROR_INVALID_EMAIL" to CloudError.INVALID_EMAIL,
            "ERROR_EMAIL_ALREADY_IN_USE" to CloudError.EMAIL_IN_USE,
            "ERROR_WEAK_PASSWORD" to CloudError.WEAK_PASSWORD,
            "ERROR_USER_DISABLED" to CloudError.DISABLED,
            "ERROR_USER_TOKEN_EXPIRED" to CloudError.SIGNED_OUT,
            "ERROR_REQUIRES_RECENT_LOGIN" to CloudError.SIGNED_OUT
        ).forEach { (code, error) -> assertEquals(code, error, authError(code)) }
        assertNull(authError("ERROR_SOMETHING_NEW"))
    }

    @Test
    fun `login and new passwords are checked before they're sent`() {
        assertEquals(setOf(Field.EMAIL, Field.PASSWORD), loginErrors("", "").keys)
        assertTrue("old passwords may not follow today's rules", loginErrors(email, "short").isEmpty())

        assertEquals(setOf(Field.CURRENT_PASSWORD, Field.PASSWORD), newPasswordErrors("", "", "").keys)
        assertEquals(setOf(Field.PASSWORD), newPasswordErrors(password, password, password).keys)
        assertEquals(setOf(Field.CONFIRM), newPasswordErrors(password, "cloud-Maple77", "x").keys)
        assertTrue(newPasswordErrors(password, "cloud-Maple77", "cloud-Maple77").isEmpty())
    }
}
