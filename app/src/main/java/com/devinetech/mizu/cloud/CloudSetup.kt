package com.devinetech.mizu.cloud

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

/**
 * Starts Firebase, but only when someone uses an account.
 *
 * Firebase normally starts whenever the app does. The manifest turns that off, so guests never
 * contact it. Always call [start] before using any Firebase class.
 */
object CloudSetup {

    /** False if the app was built without google-services.json. Accounts are then unavailable. */
    fun isConfigured(context: Context): Boolean =
        FirebaseOptions.fromResource(context.applicationContext) != null

    /** Starts Firebase if it isn't running yet. Null if it isn't configured. */
    @Synchronized
    fun start(context: Context): FirebaseApp? {
        val app = context.applicationContext
        FirebaseApp.getApps(app).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }?.let { return it }
        return FirebaseOptions.fromResource(app)?.let { FirebaseApp.initializeApp(app, it) }
    }
}
