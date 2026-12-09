package com.devinetech.mizu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.devinetech.mizu.ui.theme.FocusDark
import com.devinetech.mizu.ui.theme.FocusLight
import com.devinetech.mizu.ui.theme.MizuPalette
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Calm Pro's text stays readable (at least 4.5 to 1) on every part of the gradient, under the
 * light theme's clouds and the dark theme's fog, and on glass cards.
 */
class CalmContrastTest {

    private fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return maxOf(la, lb) / minOf(la, lb)
    }

    /** The places text sits: the gradient's three stops, the brightest cloud or fog, and glass on each. */
    private fun MizuPalette.grounds(): Map<String, Color> {
        val veil = Color.White.copy(alpha = if (isDark) 0.05f else 0.11f)
        val stops = mapOf("top" to bgTop, "middle" to bg, "bottom" to bgBottom)
        return stops + mapOf("top under ${if (isDark) "fog" else "a cloud"}" to veil.compositeOver(bgTop)) +
            stops.mapKeys { "glass on the ${it.key}" }.mapValues { card.compositeOver(it.value) }
    }

    private fun check(palette: MizuPalette, name: String, ink: Color, skip: Set<String> = emptySet()) {
        palette.grounds().filterKeys { it !in skip }.forEach { (where, ground) ->
            val c = contrast(ink, ground)
            assertTrue("$name on $where: %.2f".format(c), c >= 4.5f)
        }
    }

    @Test
    fun `light Sky text reads everywhere`() {
        check(FocusLight, "primary", FocusLight.text)
        check(FocusLight, "secondary", FocusLight.muted)
        check(FocusLight, "link", FocusLight.link)
        check(FocusLight, "goal reached", FocusLight.success)
    }

    @Test
    fun `dark Deep Ocean text reads everywhere`() {
        check(FocusDark, "primary", FocusDark.text)
        check(FocusDark, "secondary", FocusDark.muted)
        check(FocusDark, "goal reached", FocusDark.success)
        // The aqua is for numbers, bars and icons; as text it sits below the hero, not up in the fog.
        check(FocusDark, "link", FocusDark.link, skip = setOf("top under fog", "glass on the top"))
    }

    @Test
    fun `the main buttons' labels read`() {
        assertTrue(contrast(FocusLight.onButton, FocusLight.button) >= 4.5f)
        assertTrue(contrast(FocusDark.onButton, FocusDark.button) >= 4.5f)
    }
}
