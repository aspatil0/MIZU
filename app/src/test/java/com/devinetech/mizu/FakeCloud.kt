package com.devinetech.mizu

import com.devinetech.mizu.cloud.Cloud
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.CloudException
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
        val current = signedIn()
        if (current.uid != uid) throw CloudException(CloudError.SIGNED_OUT)
        profiles -= uid
        passwords -= current.email.lowercase()
        user = null
    }

    override suspend fun sendVerificationEmail() = call("sendVerificationEmail")
}
