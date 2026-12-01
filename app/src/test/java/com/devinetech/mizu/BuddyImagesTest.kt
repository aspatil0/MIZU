package com.devinetech.mizu

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.ui.characters.ArtFit
import com.devinetech.mizu.ui.characters.BuddyImages
import com.devinetech.mizu.ui.characters.decodeTrimmed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlin.math.max

/**
 * Picture art. `char_test_image.webp` is a sample that's only in debug builds. It has empty
 * space around it, like many AI-made images.
 */
@RunWith(RobolectricTestRunner::class)
class BuddyImagesTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    /** A picture with a solid block at the given place, and nothing else. */
    private fun picture(size: Int, left: Int, top: Int, right: Int, bottom: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        if (right > left) {
            Canvas(bitmap).drawRect(
                left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat(), Paint().apply { color = Color.BLUE }
            )
        }
        return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    @Test
    fun `a picture is found by name alone`() {
        assertNotEquals(0, BuddyImages.resourceFor(app, "test_image"))
        assertEquals("buddies without one use their drawing", 0, BuddyImages.resourceFor(app, "no_such_buddy"))
    }

    @Test
    fun `the sample loads, is trimmed and keeps its transparency`() {
        val bitmap = BuddyImages.loadNow(app, "test_image", BuddyImages.LARGEST)
        assertNotNull(bitmap)
        assertTrue("trimmed from 1024 x 1024", bitmap!!.width < 700 && bitmap.height < 800)
        assertTrue(bitmap.hasAlpha())
        assertEquals("a corner is transparent", 0, Color.alpha(bitmap.getPixel(0, 0)))
        assertTrue("the middle is solid", Color.alpha(bitmap.getPixel(bitmap.width / 2, bitmap.height / 2)) > 250)
    }

    @Test
    fun `small sizes use much less memory, and repeat loads are cached`() {
        val small = BuddyImages.loadNow(app, "test_image", BuddyImages.sizeFor(200))!!
        val large = BuddyImages.loadNow(app, "test_image", BuddyImages.LARGEST)!!
        assertTrue(small.allocationByteCount * 8 < large.allocationByteCount)
        assertTrue(large === BuddyImages.loadNow(app, "test_image", BuddyImages.LARGEST))
    }

    @Test
    fun `loading sizes are never smaller than what's shown`() {
        assertEquals(listOf(256, 256, 512, 1024, 1024), listOf(1, 256, 257, 900, 4000).map(BuddyImages::sizeFor))
    }

    @Test
    fun `empty space is trimmed exactly`() {
        val bytes = picture(400, left = 100, top = 60, right = 300, bottom = 380)
        val bitmap = decodeTrimmed(1024) { bytes.inputStream() }!!
        assertEquals(200, bitmap.width)
        assertEquals(320, bitmap.height)
    }

    @Test
    fun `a broken or empty picture falls back to the drawing`() {
        assertNull(decodeTrimmed(1024) { "not a picture".byteInputStream() })
        val empty = picture(64, 0, 0, 0, 0)
        assertNull(decodeTrimmed(1024) { empty.inputStream() })
    }

    @Test
    fun `any shape fits the box, centred and standing on the ground`() {
        listOf(800 to 1000, 1000 to 500, 300 to 1000, 64 to 64).forEach { (w, h) ->
            val fit = ArtFit(w, h)
            assertTrue("$w x $h", fit.left >= 1.9f && fit.top >= 1.9f && fit.left + fit.width <= 98.1f)
            assertEquals("centred", 50f, fit.left + fit.width / 2, 0.01f)
            assertEquals("same ground line", 117f, fit.top + fit.height, 0.01f)
            assertEquals("not stretched", w / h.toFloat(), fit.width / fit.height, 0.01f)
            assertTrue("as big as it can be", abs(max(fit.width / 96f, fit.height / 115f) - 1f) < 0.01f)
        }
    }

    @Test
    fun `vector drawings never share a name with the pictures`() {
        Buddies.all.forEach { buddy ->
            assertEquals("buddy_${buddy.id}", app.resources.getResourceEntryName(buddy.art))
        }
    }
}
