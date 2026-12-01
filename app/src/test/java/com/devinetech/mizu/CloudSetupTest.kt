package com.devinetech.mizu

import android.app.Application
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.cloud.CloudSetup
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Firebase must never start by itself, so guests don't use it. */
@RunWith(RobolectricTestRunner::class)
class CloudSetupTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun `Firebase doesn't start with the app`() {
        assertTrue(FirebaseApp.getApps(app).isEmpty())
        assertNull(app.packageManager.resolveContentProvider("${app.packageName}.firebaseinitprovider", 0))
    }

    @Test
    fun `crash reports are off until someone uses an account`() {
        val info = app.packageManager.getApplicationInfo(app.packageName, PackageManager.GET_META_DATA)
        assertTrue(info.metaData.containsKey("firebase_crashlytics_collection_enabled"))
        assertFalse(info.metaData.getBoolean("firebase_crashlytics_collection_enabled", true))
    }

    @Test
    fun `Android never backs the app up by itself`() {
        assertEquals(0, app.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    /** Tests run in the app folder. Checking must not start Firebase either. */
    @Test
    fun `the cloud is configured only if google-services_json is there`() {
        assertEquals(File("google-services.json").exists(), CloudSetup.isConfigured(app))
        assertTrue(FirebaseApp.getApps(app).isEmpty())
    }
}
