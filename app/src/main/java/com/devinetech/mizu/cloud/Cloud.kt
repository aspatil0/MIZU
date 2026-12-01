package com.devinetech.mizu.cloud

import android.content.Context
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Profile

/** Everything that can go wrong, with a friendly message for each. */
enum class CloudError(val message: String) {
    EMAIL_IN_USE("This email already has an account. Log in instead?"),
    INVALID_EMAIL("That email doesn't look right. Please check it."),
    WEAK_PASSWORD("Please choose a stronger password."),
    WRONG_PASSWORD("That password isn't right. Please try again."),
    NO_ACCOUNT("We couldn't find an account with that email."),
    WRONG_LOGIN("That email and password don't match. Check them, or reset your password."),
    DISABLED("This account has been turned off."),
    UNDER_AGE("Accounts are only for people aged 18 or over."),
    NO_INTERNET("We couldn't connect. Check your internet and try again."),
    TOO_MANY_TRIES("Too many tries. Please wait a few minutes, then try again."),
    NOT_ALLOWED("The cloud couldn't save this. Please try again later."),
    SIGNED_OUT("You're no longer signed in. Please log in again."),
    UNSAVED("Some progress isn't in the cloud yet. Connect to the internet and try again, or you'll lose it."),
    UPDATE_NEEDED("Your progress was saved by a newer version of Mizu. Please update the app."),
    NOT_READY("The leaderboard isn't ready yet. Please try again later."),
    NOT_CONFIGURED("Cloud not configured"),
    UNKNOWN("Something went wrong. Please try again.")
}

class CloudException(val error: CloudError, cause: Throwable? = null) : Exception(error.message, cause)

data class CloudUser(val uid: String, val email: String)

/** An account's profile, as saved in the cloud. */
data class CloudProfile(val profile: Profile, val createdAt: Long)

/**
 * Accounts and cloud storage. [FirebaseCloud] is the real one, and tests use a fake one. Every
 * function that fails throws a [CloudException]. Never call any of them for a guest.
 */
interface Cloud {

    /** False if the app was built without Firebase's file. Checking this doesn't start Firebase. */
    val isConfigured: Boolean

    /** Whether the phone seems to have internet. Checking this doesn't start Firebase. */
    val isOnline: Boolean

    /** Who's signed in on this phone. Works offline. */
    suspend fun currentUser(): CloudUser?

    /** Also clears any cloud data kept on this phone. */
    suspend fun signOut()

    /** Creates an account and signs in to it. Always follow it with [createProfile]. */
    suspend fun signUp(email: String, password: String): CloudUser

    suspend fun signIn(email: String, password: String): CloudUser

    /** Never reveals whether the email has an account. */
    suspend fun sendPasswordReset(email: String)

    /** Checks the password of the account that's signed in. Needed before changing or deleting it. */
    suspend fun confirmPassword(password: String)

    /** Changes the password of the account that's signed in. */
    suspend fun setPassword(password: String)

    /**
     * Saves a new account's profile. It returns only once the server has saved it, and does
     * nothing if the account already has one, so it's safe to try again.
     */
    suspend fun createProfile(user: CloudUser, profile: Profile, createdAt: Long)

    /**
     * Everything in users/{uid}, or null if the server says there's nothing there. Like
     * [loadDays], it never uses a copy on the phone, so being offline can't look like missing data.
     */
    suspend fun loadUser(uid: String): Map<String, Any?>?

    /** The next page of days after the date [after], oldest first. It's empty after the last page. */
    suspend fun loadDays(uid: String, after: String?): List<Pair<String, Map<String, Any?>>>

    /**
     * Joins each day with its cloud copy and saves it, in one transaction, using [mergeDay].
     * Returns the saved days once the server has confirmed them.
     */
    suspend fun syncDays(uid: String, days: Map<String, DayLog>): Map<String, DayLog>

    /** The same for users/{uid}, using [mergeUser]. Returns what was saved. */
    suspend fun syncState(uid: String, data: AppData, now: Long): Map<String, Any?>

    /** The best players of a week. Anything that isn't allowed is left out. */
    suspend fun loadBoard(weekId: String): List<BoardEntry>

    /**
     * Saves this user's public entry, or deletes it if [entry] is null. It also deletes it if
     * users/{uid} says they're hidden, so a phone that doesn't know yet can't put them back.
     * Returns the entry as it is now, or null if there isn't one. It fails if users/{uid} is gone.
     */
    suspend fun publishEntry(uid: String, entry: BoardEntry?): BoardEntry?

    /** Deletes all the account's data, then the account itself. It's safe to try again. */
    suspend fun deleteEverything(uid: String)

    /** Crash reports are only for account users. */
    suspend fun setCrashReports(on: Boolean)

    /**
     * Saves [days], by date, then [state], which is everything else. It returns only once the
     * server has saved it all. Saving the same days again replaces them, so it's safe to retry.
     */
    suspend fun saveProgress(uid: String, days: Map<String, Map<String, Any?>>, state: Map<String, Any?>)

    /** Deletes an unfinished sign-up: anything that was saved, then the account. */
    suspend fun cancelSignUp(uid: String)

    suspend fun sendVerificationEmail()
}

/** The only place that chooses the implementation. Tests replace [create]. */
object Clouds {
    @Volatile
    var create: (Context) -> Cloud = { FirebaseCloud(it) }
}
