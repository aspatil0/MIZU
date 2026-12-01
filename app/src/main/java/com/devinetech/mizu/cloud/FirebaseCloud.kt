package com.devinetech.mizu.cloud

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.BOARD_SIZE
import com.devinetech.mizu.data.BoardEntry
import com.devinetech.mizu.data.DayLog
import com.devinetech.mizu.data.Profile
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreException.Code
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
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

    override val isOnline: Boolean
        get() {
            val manager = context.getSystemService(ConnectivityManager::class.java) ?: return true
            val network = manager.activeNetwork ?: return false
            return manager.getNetworkCapabilities(network)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }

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
        call {
            auth().signOut()
            // Firestore keeps copies of what it reads on the phone. Its data can only be cleared
            // once it's been stopped, and it starts again the next time it's needed.
            val firestore = db()
            firestore.terminate().await()
            firestore.clearPersistence().await()
        }
    }

    override suspend fun signUp(email: String, password: String): CloudUser = call {
        val result = auth().createUserWithEmailAndPassword(email, password).await()
        (result.user ?: throw CloudException(CloudError.UNKNOWN)).toCloudUser(email)
    }

    override suspend fun signIn(email: String, password: String): CloudUser = call {
        val result = auth().signInWithEmailAndPassword(email, password).await()
        (result.user ?: throw CloudException(CloudError.UNKNOWN)).toCloudUser(email)
    }

    override suspend fun sendPasswordReset(email: String) {
        call {
            try {
                auth().sendPasswordResetEmail(email).await()
            } catch (_: FirebaseAuthInvalidUserException) {
                // Looks the same as success, so nobody can check who has an account.
            }
        }
    }

    override suspend fun confirmPassword(password: String) {
        call {
            val user = signedIn()
            val email = user.email ?: throw CloudException(CloudError.SIGNED_OUT)
            user.reauthenticate(EmailAuthProvider.getCredential(email, password)).await()
        }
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

    override suspend fun loadUser(uid: String): Map<String, Any?>? = call {
        val doc = userDoc(uid).get(Source.SERVER).await()
        if (doc.exists()) doc.data else null
    }

    override suspend fun loadDays(uid: String, after: String?): List<Pair<String, Map<String, Any?>>> = call {
        val first = userDoc(uid).collection("days").orderBy(FieldPath.documentId()).limit(PAGE)
        val page = (if (after == null) first else first.startAfter(after)).get(Source.SERVER).await()
        page.documents.map { it.id to it.data.orEmpty() }
    }

    override suspend fun syncDays(uid: String, days: Map<String, DayLog>): Map<String, DayLog> = call {
        val refs = days.keys.associateWith { userDoc(uid).collection("days").document(it) }
        db().runTransaction { transaction ->
            // Firestore needs every read to come before the first write. It can also run this
            // more than once, so it must not change anything else.
            checkExists(transaction.get(userDoc(uid)))
            val merged = days.mapValues { (date, day) ->
                mergeDay(date, day, transaction.get(refs.getValue(date)).data)
            }
            merged.forEach { (date, day) -> transaction.set(refs.getValue(date), day.toCloud()) }
            merged
        }.await()
    }

    override suspend fun syncState(uid: String, data: AppData, now: Long): Map<String, Any?> = call {
        val ref = userDoc(uid)
        db().runTransaction { transaction ->
            val merged = mergeUser(data, transaction.get(ref).data, now)
            transaction.set(ref, merged, SetOptions.merge())
            merged
        }.await()
    }

    /** If users/{uid} is missing, the account was deleted on another phone. See [mergeUser]. */
    private fun checkExists(user: DocumentSnapshot) {
        if (!user.exists()) throw CloudException(CloudError.SIGNED_OUT)
    }

    override suspend fun loadBoard(weekId: String): List<BoardEntry> = call {
        val query = db().collection("leaderboard")
            .whereEqualTo("weekId", weekId)
            .orderBy("weeklyPoints", Query.Direction.DESCENDING)
            .limit(BOARD_SIZE.toLong())
        val found = try {
            query.get(Source.SERVER).await()
        } catch (e: FirebaseFirestoreException) {
            // The index in firestore.indexes.json hasn't been created, or isn't ready yet.
            if (e.code == Code.FAILED_PRECONDITION) throw CloudException(CloudError.NOT_READY, e)
            throw e
        }
        found.documents.mapNotNull { boardEntryFromCloud(it.id, it.data.orEmpty()) }
    }

    override suspend fun publishEntry(uid: String, entry: BoardEntry?): BoardEntry? = call {
        val ref = db().collection("leaderboard").document(uid)
        val published = db().runTransaction { transaction ->
            val user = transaction.get(userDoc(uid))
            checkExists(user)
            val allowed = entry != null && !isHidden(user.data)
            if (entry != null && allowed) transaction.set(ref, entry.toCloud()) else transaction.delete(ref)
            allowed
        }.await()
        if (published) entry else null
    }

    override suspend fun deleteEverything(uid: String) {
        val user = call { signedIn() }
        if (user.uid != uid) throw CloudException(CloudError.SIGNED_OUT)
        // Each page has its own time limit, so a long history can't run out of time.
        do {
            val page = call { userDoc(uid).collection("days").limit(PAGE).get(Source.SERVER).await() }
            call {
                db().runTransaction { transaction ->
                    page.documents.forEach { transaction.delete(it.reference) }
                    true
                }.await()
            }
        } while (page.size() >= PAGE)
        call {
            db().runTransaction { transaction ->
                transaction.delete(db().collection("leaderboard").document(uid))
                transaction.delete(userDoc(uid))
                true
            }.await()
        }
        // Last: without the login, nothing that was left could be deleted.
        call { user.delete().await() }
    }

    override suspend fun setCrashReports(on: Boolean) {
        call {
            app()
            FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(on)
            if (!on) FirebaseCrashlytics.getInstance().deleteUnsentReports()
        }
    }

    override suspend fun saveProgress(
        uid: String, days: Map<String, Map<String, Any?>>, state: Map<String, Any?>
    ) {
        if (call { signedIn() }.uid != uid) throw CloudException(CloudError.SIGNED_OUT)
        // In small groups, each with its own time limit, so a long history can't run out of time.
        days.entries.sortedBy { it.key }.chunked(DAYS_AT_ONCE).forEach { group ->
            call {
                db().runTransaction { transaction ->
                    group.forEach { (date, day) ->
                        transaction.set(userDoc(uid).collection("days").document(date), day)
                    }
                    true
                }.await()
            }
        }
        call {
            db().runTransaction { transaction ->
                transaction.set(userDoc(uid), state, SetOptions.merge())
                true
            }.await()
        }
    }

    /** It also checks the uid, so it can't delete any account except the unfinished one. */
    override suspend fun cancelSignUp(uid: String) = deleteEverything(uid)

    override suspend fun sendVerificationEmail() {
        call { signedIn().sendEmailVerification().await() }
    }

    private companion object {
        const val TIMEOUT_MS = 20_000L
        const val PAGE = 200L
        const val DAYS_AT_ONCE = 50
    }
}

internal fun Throwable.toCloudError(): CloudError = when (this) {
    is CloudException -> error // thrown inside a transaction
    is FirebaseNetworkException -> CloudError.NO_INTERNET
    is FirebaseTooManyRequestsException -> CloudError.TOO_MANY_TRIES
    is FirebaseAuthException -> authError(errorCode) ?: CloudError.UNKNOWN
    // A transaction wraps whatever stopped it.
    is FirebaseFirestoreException -> (cause as? CloudException)?.error ?: when (code) {
        Code.UNAVAILABLE, Code.DEADLINE_EXCEEDED -> CloudError.NO_INTERNET
        Code.PERMISSION_DENIED, Code.RESOURCE_EXHAUSTED -> CloudError.NOT_ALLOWED
        Code.UNAUTHENTICATED -> CloudError.SIGNED_OUT
        else -> CloudError.UNKNOWN
    }
    // Transactions can wrap the real reason.
    else -> cause?.takeIf { it !== this }?.toCloudError() ?: CloudError.UNKNOWN
}

/**
 * Firebase Auth's error codes. Projects that hide which emails have accounts use
 * ERROR_INVALID_CREDENTIAL for both a wrong password and an unknown email.
 */
internal fun authError(code: String): CloudError? = when (code) {
    "ERROR_EMAIL_ALREADY_IN_USE" -> CloudError.EMAIL_IN_USE
    "ERROR_INVALID_EMAIL" -> CloudError.INVALID_EMAIL
    "ERROR_WEAK_PASSWORD" -> CloudError.WEAK_PASSWORD
    "ERROR_WRONG_PASSWORD" -> CloudError.WRONG_PASSWORD
    "ERROR_USER_NOT_FOUND" -> CloudError.NO_ACCOUNT
    "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_LOGIN_CREDENTIALS" -> CloudError.WRONG_LOGIN
    "ERROR_USER_DISABLED" -> CloudError.DISABLED
    "ERROR_TOO_MANY_REQUESTS" -> CloudError.TOO_MANY_TRIES
    "ERROR_USER_TOKEN_EXPIRED", "ERROR_INVALID_USER_TOKEN", "ERROR_USER_MISMATCH",
    "ERROR_REQUIRES_RECENT_LOGIN" -> CloudError.SIGNED_OUT
    else -> null
}
