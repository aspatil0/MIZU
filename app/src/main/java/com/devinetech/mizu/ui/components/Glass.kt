package com.devinetech.mizu.ui.components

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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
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
    val dark = MizuColors.isDark
    val outer = modifier.fillMaxWidth().softShadow(shape)
    val edge = border ?: if (dark) BorderStroke(1.dp, GlassEdge) else null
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

/** The app background: a soft sky, or deep navy in the dark theme, with faint pools of light. */
fun Modifier.mizuBackdrop(): Modifier = drawWithCache {
    val dark = MizuColors.isDark
    val w = size.width
    val h = size.height
    val base = Brush.verticalGradient(listOf(MizuColors.BgTop, MizuColors.Bg, MizuColors.BgBottom))
    fun pool(color: Color, x: Float, y: Float, radius: Float) =
        Brush.radialGradient(listOf(color, Color.Transparent), Offset(w * x, h * y), (w * radius).coerceAtLeast(1f))

    val first = if (dark) pool(MizuColors.Accent.copy(alpha = 0.11f), 0.85f, 0.04f, 0.9f)
    else pool(Color.White.copy(alpha = 0.85f), 0.15f, 0.06f, 0.8f)
    val second = if (dark) pool(Color(0xFF7C6CFF).copy(alpha = 0.09f), 0f, 0.6f, 0.95f)
    else pool(MizuColors.Accent2.copy(alpha = 0.20f), 1f, 0.22f, 0.75f)
    onDrawBehind {
        drawRect(base)
        drawRect(first)
        drawRect(second)
    }
}
