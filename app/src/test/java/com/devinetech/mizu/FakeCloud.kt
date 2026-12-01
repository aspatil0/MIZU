package com.devinetech.mizu

import com.devinetech.mizu.cloud.Cloud
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudException
import com.devinetech.mizu.cloud.CloudProfile
import com.devinetech.mizu.cloud.CloudUser
import com.devinetech.mizu.data.Profile

/** A cloud that lives in memory. Tests must never use the real one. */
class FakeCloud : Cloud {

    /** Everything that was called, in order. */
    val calls = mutableListOf<String>()

    /** Passwords, by lowercase email. */
    val passwords = mutableMapOf<String, String>()
    val profiles = mutableMapOf<String, Profile>()
    var user: CloudUser? = null

    /** Uploaded progress, by uid. */
    val days = mutableMapOf<String, Map<String, Map<String, Any?>>>()
    val states = mutableMapOf<String, Map<String, Any?>>()

    /** Runs partway through each upload. */
    var duringUpload: suspend () -> Unit = {}

    /** Addresses that were sent a reset email. */
    val resets = mutableListOf<String>()

    /** Makes a call fail every time, by its name, until it's removed. */
    val failures = mutableMapOf<String, CloudError>()

    /** Like a connection that drops after the server has done the work. */
    var loseSignUpReply = false

    override var isConfigured = true

    private fun call(name: String) {
        calls += name
        failures[name]?.let { throw CloudException(it) }
    }

    private fun signedIn(): CloudUser = user ?: throw CloudException(CloudError.SIGNED_OUT)

    override suspend fun currentUser(): CloudUser? {
        call("currentUser")
        return user
    }

    override suspend fun signOut() {
        call("signOut")
        user = null
    }

    override suspend fun signUp(email: String, password: String): CloudUser {
        call("signUp")
        val key = email.lowercase()
        if (key in passwords) throw CloudException(CloudError.EMAIL_IN_USE)
        passwords[key] = password
        val created = CloudUser("uid-$key", email)
        user = created
        if (loseSignUpReply) throw CloudException(CloudError.NO_INTERNET)
        return created
    }

    /** Like a project that hides which emails have accounts. */
    override suspend fun signIn(email: String, password: String): CloudUser {
        call("signIn")
        val key = email.lowercase()
        if (passwords[key] != password) throw CloudException(CloudError.WRONG_LOGIN)
        return CloudUser("uid-$key", email).also { user = it }
    }

    override suspend fun sendPasswordReset(email: String) {
        call("sendPasswordReset")
        resets += email
    }

    override suspend fun confirmPassword(password: String) {
        call("confirmPassword")
        if (passwords[signedIn().email.lowercase()] != password) throw CloudException(CloudError.WRONG_LOGIN)
    }

    override suspend fun loadProfile(uid: String): CloudProfile? {
        call("loadProfile")
        return profiles[uid]?.let { CloudProfile(it, 1L) }
    }

    override suspend fun deleteEverything(uid: String) {
        call("deleteEverything")
        erase(uid)
    }

    private fun erase(uid: String) {
        val current = signedIn()
        if (current.uid != uid) throw CloudException(CloudError.SIGNED_OUT)
        days -= uid
        states -= uid
        profiles -= uid
        passwords -= current.email.lowercase()
        user = null
    }

    override suspend fun saveProgress(
        uid: String, days: Map<String, Map<String, Any?>>, state: Map<String, Any?>
    ) {
        call("saveProgress")
        this.days[uid] = this.days[uid].orEmpty() + days
        duringUpload()
        failures["sendProgressState"]?.let { throw CloudException(it) }
        states[uid] = states[uid].orEmpty() + state
    }

    override suspend fun setCrashReports(on: Boolean) = call("setCrashReports $on")

    override suspend fun setPassword(password: String) {
        call("setPassword")
        passwords[signedIn().email.lowercase()] = password
    }

    override suspend fun createProfile(user: CloudUser, profile: Profile, createdAt: Long) {
        call("createProfile")
        profiles.putIfAbsent(user.uid, profile)
    }

    override suspend fun cancelSignUp(uid: String) {
        call("cancelSignUp")
        erase(uid)
    }

    override suspend fun sendVerificationEmail() = call("sendVerificationEmail")
}
