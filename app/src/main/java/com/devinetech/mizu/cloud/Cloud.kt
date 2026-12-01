package com.devinetech.mizu.cloud

import android.content.Context
import com.devinetech.mizu.data.Profile

/** Everything that can go wrong, with a friendly message for each. */
enum class CloudError(val message: String) {
    EMAIL_IN_USE("This email already has an account. Log in instead?"),
    INVALID_EMAIL("That email doesn't look right. Please check it."),
    WEAK_PASSWORD("Please choose a stronger password."),
    UNDER_AGE("Accounts are only for people aged 18 or over."),
    NO_INTERNET("We couldn't connect. Check your internet and try again."),
    TOO_MANY_TRIES("Too many tries. Please wait a few minutes, then try again."),
    NOT_ALLOWED("The cloud couldn't save this. Please try again later."),
    SIGNED_OUT("You're no longer signed in. Please log in again."),
    NOT_CONFIGURED("Cloud not configured"),
    UNKNOWN("Something went wrong. Please try again.")
}

class CloudException(val error: CloudError, cause: Throwable? = null) : Exception(error.message, cause)

data class CloudUser(val uid: String, val email: String)

/**
 * Accounts and cloud storage. [FirebaseCloud] is the real one, and tests use a fake one. Every
 * function that fails throws a [CloudException]. Never call any of them for a guest.
 */
interface Cloud {

    /** False if the app was built without Firebase's file. Checking this doesn't start Firebase. */
    val isConfigured: Boolean

    /** Who's signed in on this phone. Works offline. */
    suspend fun currentUser(): CloudUser?

    suspend fun signOut()

    /** Creates an account and signs in to it. Always follow it with [createProfile]. */
    suspend fun signUp(email: String, password: String): CloudUser

    /** Changes the password of the account that's signed in. */
    suspend fun setPassword(password: String)

    /**
     * Saves a new account's profile. It returns only once the server has saved it, and does
     * nothing if the account already has one, so it's safe to try again.
     */
    suspend fun createProfile(user: CloudUser, profile: Profile, createdAt: Long)

    /** Deletes an unfinished sign-up: its profile, if that was saved, then the account. */
    suspend fun cancelSignUp(uid: String)

    suspend fun sendVerificationEmail()
}

/** The only place that chooses the implementation. Tests replace [create]. */
object Clouds {
    @Volatile
    var create: (Context) -> Cloud = { FirebaseCloud(it) }
}
