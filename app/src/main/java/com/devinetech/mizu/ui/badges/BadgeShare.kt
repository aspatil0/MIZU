package com.devinetech.mizu.ui.badges

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

/**
 * Shares or saves a badge card. Nothing leaves the phone unless the person picks an app in the
 * share sheet: the picture is written to the app's private cache and handed over through a
 * FileProvider link that only the chosen app can open.
 */
object BadgeShare {
    private const val FOLDER = "Mizu"

    /** The FileProvider's authority, matching AndroidManifest.xml. */
    fun authority(context: Context) = "${context.packageName}.files"

    /**
     * Writes [bitmap] to the cache and returns the share sheet for it, with [text]. Call off the
     * main thread, then start the returned intent on it.
     */
    fun prepare(context: Context, bitmap: Bitmap, text: String, fileName: String): Intent {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        // Only the newest card is kept: older ones are never needed again.
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "$fileName.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_TEXT, text)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri(null, uri)
        return Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Whether saving needs the storage permission first (Android 9 and older). */
    val needsPermission: Boolean get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    /** Saves [bitmap] to Pictures/Mizu. Returns whether it worked. Call off the main thread. */
    fun save(context: Context, bitmap: Bitmap, fileName: String): Boolean = runCatching {
        val name = "$fileName-${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/$FOLDER")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            try {
                val ok = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } == true
                if (!ok) {
                    resolver.delete(uri, null, null)
                    return false
                }
                resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), FOLDER).apply { mkdirs() }
            val file = File(dir, name)
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf("image/png"), null)
        }
        true
    }.getOrDefault(false)
}
