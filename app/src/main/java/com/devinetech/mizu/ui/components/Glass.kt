package com.devinetech.mizu.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.cos
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.devinetech.mizu.R
import kotlin.math.max
import kotlin.math.roundToInt
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

// Dark theme: light catching the top edge of a pane of glass.
private val GlassSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.075f), 0.4f to Color.White.copy(alpha = 0.015f), 1f to Color.Transparent
)
private val GlassEdge = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f))
)

/**
 * The soft shadow under cards: blue in the light theme. It also clips to [shape].
 *
 * Android's own shadows move further down the lower a card is on the screen. On tall screens
 * that leaves a hard-edged strip under the card, so this draws a shadow that never moves.
 */
fun Modifier.softShadow(shape: Shape): Modifier {
    // Pro's glass: no shadow in the dark, and in the light a very soft one (y 8 dp, blur 24 dp,
    // navy at 8 %), drawn only outside the card so the see-through glass isn't doubled up.
    if (MizuColors.isFocus) {
        if (MizuColors.isDark || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return clip(shape)
        return drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val hole = Path().apply { addOutline(outline) }.asAndroidPath()
            val paint = Paint().apply {
                color = Color.White
                asFrameworkPaint().setShadowLayer(12.dp.toPx(), 0f, 8.dp.toPx(), MizuColors.Shadow.copy(alpha = 0.08f).toArgb())
            }
            onDrawBehind {
                drawIntoCanvas {
                    it.nativeCanvas.save()
                    it.nativeCanvas.clipOutPath(hole)
                    it.drawOutline(outline, paint)
                    it.nativeCanvas.restore()
                }
            }
        }.clip(shape)
    }
    // Before Android 9, shadow layers only work on text. Android's own shadows are grey there.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return shadow(8.dp, shape)
    return drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val color = MizuColors.Shadow.copy(alpha = if (MizuColors.isDark) 0.5f else 0.18f)
        val paint = Paint().apply {
            this.color = MizuColors.Card // hidden by the card, but a shadow needs a solid shape
            asFrameworkPaint().setShadowLayer(14.dp.toPx(), 0f, 5.dp.toPx(), color.toArgb())
        }
        onDrawBehind { drawIntoCanvas { it.drawOutline(outline, paint) } }
    }.clip(shape)
}

/**
 * The surface behind every card: white with a soft blue shadow in the light theme, and dark
 * glass in the dark one. [border] marks a card as selected or special.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MizuShapes.Card,
    color: Color = MizuColors.Card,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val focus = MizuColors.isFocus
    val dark = MizuColors.isDark && !focus
    val outer = modifier.fillMaxWidth().softShadow(shape)
    // Pro's glass has no border: it's set apart by its frost alone.
    val edge = border ?: when {
        focus -> null
        dark -> BorderStroke(1.dp, GlassEdge)
        else -> null
    }
    val inner: @Composable () -> Unit = {
        Box((if (dark) Modifier.background(GlassSheen) else Modifier).fillMaxWidth(), content = content)
    }
    if (onClick != null) {
        Surface(
            onClick = onClick, modifier = outer, shape = shape, color = color,
            contentColor = MizuColors.Text, border = edge, content = inner
        )
    } else {
        Surface(
            modifier = outer, shape = shape, color = color,
            contentColor = MizuColors.Text, border = edge, content = inner
        )
    }
}

/**
 * The app background: a painted sky over sunlit water, or a moonlit sea in the dark theme
 * (tools/brand/make_page_backdrops.py, from the island paintings). It fills the screen from the
 * top, so the sky is always behind the status bar and the page title.
 */
@Composable
fun Modifier.mizuBackdrop(): Modifier {
    if (MizuColors.isFocus) return calmBackdrop()
    val image = ImageBitmap.imageResource(if (MizuColors.isDark) R.drawable.scene_page_night else R.drawable.scene_page_day)
    val fallback = MizuColors.Bg
    return drawWithCache {
        val scale = max(size.width / image.width, size.height / image.height)
        val drawn = IntSize((image.width * scale).roundToInt(), (image.height * scale).roundToInt())
        val at = IntOffset(((size.width - drawn.width) / 2).roundToInt(), 0)
        onDrawBehind {
            drawRect(fallback)
            drawImage(image, dstOffset = at, dstSize = drawn, filterQuality = FilterQuality.Medium)
        }
    }
}

/**
 * Pro's full-screen gradient. Light "Sky" (#8EC5FF, #C9DEFF, #F6D8EC) with three big, faint white
 * clouds drifting on a 60-second loop; dark "Deep Ocean" (#2E5566, #1B3644, #0E1C25) with a faint
 * fog at the top. The clouds stand still with Android's "Remove animations". The drift is read
 * while drawing, so it never recomposes the screen.
 */
@Composable
private fun Modifier.calmBackdrop(): Modifier {
    val dark = MizuColors.isDark
    val top = MizuColors.BgTop
    val middle = MizuColors.Bg
    val bottom = MizuColors.BgBottom
    val context = LocalContext.current
    val still = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            ) == 0f
        }.getOrDefault(false)
    }
    val drift = if (still || dark) null else rememberInfiniteTransition(label = "clouds").animateFloat(
        0f, 1f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "drift"
    )
    return drawWithCache {
        val sky = Brush.verticalGradient(0f to top, 0.5f to middle, 1f to bottom)
        val w = size.width
        val h = size.height
        // A cloud is drawn in a 1 x 1 box, then stretched into place.
        val cloud = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0f)), Offset(0.5f, 0.5f), 0.5f
        )
        val fog = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0f)), Offset(w / 2, 0f), 0.75f * w
        )
        onDrawBehind {
            drawRect(sky)
            if (dark) {
                // A faint fog over the top of the ocean.
                drawRect(fog)
                return@onDrawBehind
            }
            val t = (drift?.value ?: 0f) * 2f * PI.toFloat()
            // Three big soft clouds, each on its own slow loop.
            listOf(
                Triple(0.18f, 0.12f, 0.75f), Triple(0.78f, 0.30f, 0.6f), Triple(0.35f, 0.62f, 0.85f)
            ).forEachIndexed { i, (cx, cy, r) ->
                val x = (cx + sin(t + i * 2.1f) * 0.06f) * w
                val y = (cy + cos(t + i * 1.3f) * 0.015f) * h
                val rx = r * w
                withTransform({ translate(x - rx, y - rx * 0.45f); scale(rx * 2f, rx * 0.9f, Offset.Zero) }) {
                    drawCircle(cloud, 0.5f, Offset(0.5f, 0.5f))
                }
            }
        }
    }
}
