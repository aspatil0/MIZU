package com.devinetech.mizu.cloud

import com.devinetech.mizu.data.MizuRepository
import com.devinetech.mizu.data.PendingSignUp
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.canHaveAccount
import com.devinetech.mizu.data.withNewAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Signing up, in an order that never leaves an account without a profile:
 *
 *  1. Save the details on this phone as a [PendingSignUp]. The password is never saved.
 *  2. Create the account, and note its uid.
 *  3. Save the profile in the cloud, and wait for the server to confirm it.
 *  4. Only then open the app in account mode.
 *
 * If the app closes partway through, [resumeSignUp] carries on the next time it opens. Every
 * function returns null if it worked, or what went wrong.
 */
class AccountManager(
    private val repo: MizuRepository,
    private val cloud: Cloud,
    private val now: () -> Long = System::currentTimeMillis
) {
    /** Only one thing at a time, so a double tap can't create two accounts. */
    private val lock = Mutex()

    private suspend fun pending(): PendingSignUp? = repo.data.first().pendingSignUp

    private suspend fun clearPending() {
        repo.update { it.copy(pendingSignUp = null) }
    }

    private suspend fun attempt(block: suspend () -> Unit): CloudError? = try {
        block()
        null
    } catch (e: CloudException) {
        e.error
    }

    suspend fun signUp(email: String, password: String, profile: Profile): CloudError? = lock.withLock {
        // Checked before anything else, so nothing about a minor ever reaches the cloud.
        if (!profile.canHaveAccount) return@withLock CloudError.UNDER_AGE
        if (!cloud.isConfigured) return@withLock CloudError.NOT_CONFIGURED

        val address = email.trim()
        val before = pending()
        attempt { clearOldLogin(before, address) }?.let { return@withLock it }
        repo.update { it.copy(pendingSignUp = PendingSignUp(address, profile, now())) }

        val error = attempt {
            val user = unfinishedUser(before, address)?.also { cloud.setPassword(password) }
                ?: cloud.signUp(address, password)
            repo.update { it.copy(pendingSignUp = it.pendingSignUp?.copy(uid = user.uid)) }
        }
        if (error != null) {
            // After a lost connection, the account might still have been created. Keep the
            // details, so resumeSignUp can check.
            if (error != CloudError.NO_INTERNET && error != CloudError.UNKNOWN) clearPending()
            return@withLock error
        }
        saveProfile()
    }

    /**
     * A new sign-up starts signed out, so it can never reuse an older login. If the last try
     * used a different email and did create that account, the account is removed.
     */
    private suspend fun clearOldLogin(before: PendingSignUp?, email: String) {
        if (before == null) {
            cloud.signOut()
        } else if (!before.email.equals(email, ignoreCase = true)) {
            val old = cloud.currentUser()?.takeIf { it.email.equals(before.email, ignoreCase = true) }
            if (old != null) cloud.cancelSignUp(old.uid)
        }
    }

    /**
     * An earlier try may have created the account after its connection timed out. If so, this
     * phone is signed in to it. Reuse it with the latest password, so nobody is told that
     * their own new email is already taken.
     */
    private suspend fun unfinishedUser(before: PendingSignUp?, email: String): CloudUser? {
        if (before == null || !before.email.equals(email, ignoreCase = true)) return null
        return cloud.currentUser()?.takeIf { it.email.equals(email, ignoreCase = true) }
    }

    /** Call when the app opens. Does nothing, and never uses the cloud, unless a sign-up is unfinished. */
    suspend fun resumeSignUp(): CloudError? = lock.withLock {
        val pending = pending() ?: return@withLock null
        if (pending.uid == null) {
            var user: CloudUser? = null
            attempt { user = cloud.currentUser() }?.let { return@withLock it }
            val found = user?.takeIf { it.email.equals(pending.email, ignoreCase = true) }
            if (found == null) {
                clearPending() // the account was never created
                return@withLock null
            }
            repo.update { it.copy(pendingSignUp = it.pendingSignUp?.copy(uid = found.uid)) }
        }
        saveProfile()
    }

    /** "Try again", after the profile couldn't be saved. */
    suspend fun retryProfile(): CloudError? = lock.withLock { saveProfile() }

    private suspend fun saveProfile(): CloudError? {
        val pending = pending() ?: return null
        val uid = pending.uid ?: return CloudError.SIGNED_OUT
        attempt {
            val user = cloud.currentUser()?.takeIf { it.uid == uid } ?: throw CloudException(CloudError.SIGNED_OUT)
            cloud.createProfile(user, pending.profile, pending.createdAt)
        }?.let { return it }
        repo.update { it.withNewAccount(uid, pending, now()) }
        // Nice to have: it doesn't matter if this fails, and login doesn't need it.
        try {
            cloud.sendVerificationEmail()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        return null
    }

    /**
     * Gives up on an unfinished sign-up. Its details stay until the account has been deleted,
     * unless the login no longer works. Nothing more can be done from here then, so nobody gets
     * stuck: logging in later asks for the missing profile.
     */
    suspend fun cancelSignUp(): CloudError? = lock.withLock {
        val uid = pending()?.uid
        if (uid != null) {
            val error = attempt { cloud.cancelSignUp(uid) }
            if (error != null && error != CloudError.SIGNED_OUT) return@withLock error
        }
        clearPending()
        null
    }
}
