package com.devinetech.mizu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

/** Light catching the top edge of a pane of glass. */
private val GlassSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.075f), 0.4f to Color.White.copy(alpha = 0.015f), 1f to Color.Transparent
)
private val GlassEdge = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f))
)
private val ShadowColor = Color(0xFF02060C)

/**
 * The surface behind every card: a soft shadow, a gentle sheen and a bright top edge.
 * [border] replaces that edge, to mark something as selected or special.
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
    val outer = modifier
        .fillMaxWidth()
        .shadow(10.dp, shape, ambientColor = ShadowColor, spotColor = ShadowColor)
    val edge = border ?: BorderStroke(1.dp, GlassEdge)
    val inner: @Composable () -> Unit = {
        Box(Modifier.background(GlassSheen).fillMaxWidth(), content = content)
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = outer, shape = shape, color = color, border = edge, content = inner)
    } else {
        Surface(modifier = outer, shape = shape, color = color, border = edge, content = inner)
    }
}

/** The app background: deep navy, with faint pools of light for the glass to sit on. */
fun Modifier.mizuBackdrop(): Modifier = drawWithCache {
    val base = Brush.verticalGradient(listOf(Color(0xFF12233A), MizuColors.Bg, Color(0xFF0B1524)))
    val aqua = Brush.radialGradient(
        listOf(MizuColors.Aqua.copy(alpha = 0.11f), Color.Transparent),
        center = Offset(size.width * 0.85f, size.height * 0.04f),
        radius = (size.width * 0.9f).coerceAtLeast(1f)
    )
    val violet = Brush.radialGradient(
        listOf(Color(0xFF7C6CFF).copy(alpha = 0.09f), Color.Transparent),
        center = Offset(0f, size.height * 0.6f),
        radius = (size.width * 0.95f).coerceAtLeast(1f)
    )
    onDrawBehind {
        drawRect(base)
        drawRect(aqua)
        drawRect(violet)
    }
}
