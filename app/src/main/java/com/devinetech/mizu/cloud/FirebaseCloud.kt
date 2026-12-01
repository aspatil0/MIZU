package com.devinetech.mizu.cloud

import android.content.Context
import com.devinetech.mizu.data.Profile
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** The real cloud. It starts Firebase the first time it's needed, so guests never do. */
class FirebaseCloud(context: Context) : Cloud {

    private val context = context.applicationContext

    override val isConfigured: Boolean get() = CloudSetup.isConfigured(context)

    private fun app(): FirebaseApp =
        CloudSetup.start(context) ?: throw CloudException(CloudError.NOT_CONFIGURED)

    private fun auth() = FirebaseAuth.getInstance(app())
    private fun db() = FirebaseFirestore.getInstance(app())
    private fun userDoc(uid: String) = db().collection("users").document(uid)

    private fun signedIn(): FirebaseUser =
        auth().currentUser ?: throw CloudException(CloudError.SIGNED_OUT)

    private fun FirebaseUser.toCloudUser(typed: String? = null) = CloudUser(uid, email ?: typed.orEmpty())

    /** Runs [block] off the main thread, with a time limit, and turns any failure into a [CloudException]. */
    private suspend fun <T> call(block: suspend () -> T): T = try {
        withContext(Dispatchers.IO) { withTimeout(TIMEOUT_MS) { block() } }
    } catch (e: TimeoutCancellationException) {
        throw CloudException(CloudError.NO_INTERNET, e) // must come first: it's also a CancellationException
    } catch (e: CancellationException) {
        throw e
    } catch (e: CloudException) {
        throw e
    } catch (e: Exception) {
        throw CloudException(e.toCloudError(), e)
    }

    override suspend fun currentUser(): CloudUser? = call { auth().currentUser?.toCloudUser() }

    override suspend fun signOut() {
        call { auth().signOut() }
    }

    override suspend fun signUp(email: String, password: String): CloudUser = call {
        val result = auth().createUserWithEmailAndPassword(email, password).await()
        (result.user ?: throw CloudException(CloudError.UNKNOWN)).toCloudUser(email)
    }

    override suspend fun setPassword(password: String) {
        call { signedIn().updatePassword(password).await() }
    }

    // Transactions need the server. A normal write made offline waits on the phone instead: it
    // never reports a failure, and one that timed out here could still be sent much later.

    override suspend fun createProfile(user: CloudUser, profile: Profile, createdAt: Long) {
        call {
            val doc = userDoc(user.uid)
            db().runTransaction { transaction ->
                if (!transaction.get(doc).exists()) transaction.set(doc, newUserDoc(user, profile, createdAt))
                true
            }.await()
        }
    }

    override suspend fun cancelSignUp(uid: String) {
        call {
            val user = signedIn()
            // Never delete an account other than the unfinished one.
            if (user.uid != uid) throw CloudException(CloudError.SIGNED_OUT)
            val doc = userDoc(uid)
            db().runTransaction { transaction ->
                transaction.delete(doc)
                true
            }.await()
            user.delete().await()
        }
    }

    override suspend fun sendVerificationEmail() {
        call { signedIn().sendEmailVerification().await() }
    }

    private companion object {
        const val TIMEOUT_MS = 20_000L
    }
}

/** The order matters: some of these are subclasses of others. */
internal fun Throwable.toCloudError(): CloudError = when (this) {
    is FirebaseNetworkException -> CloudError.NO_INTERNET
    is FirebaseTooManyRequestsException -> CloudError.TOO_MANY_TRIES
    is FirebaseAuthUserCollisionException -> CloudError.EMAIL_IN_USE
    is FirebaseAuthWeakPasswordException -> CloudError.WEAK_PASSWORD
    is FirebaseAuthRecentLoginRequiredException -> CloudError.SIGNED_OUT
    is FirebaseAuthInvalidUserException -> CloudError.SIGNED_OUT
    is FirebaseAuthInvalidCredentialsException -> CloudError.INVALID_EMAIL
    is FirebaseFirestoreException -> when (code) {
        Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> CloudError.NO_INTERNET
        Code.PERMISSION_DENIED, Code.RESOURCE_EXHAUSTED -> CloudError.NOT_ALLOWED
        Code.UNAUTHENTICATED -> CloudError.SIGNED_OUT
        else -> CloudError.UNKNOWN
    }
    // Transactions can wrap the real reason.
    else -> cause?.takeIf { it !== this }?.toCloudError() ?: CloudError.UNKNOWN
}
