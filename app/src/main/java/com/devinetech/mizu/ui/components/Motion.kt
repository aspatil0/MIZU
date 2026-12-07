package com.devinetech.mizu.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.res.painterResource
import com.devinetech.mizu.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.util.Locale

/** Two strengths are enough: a tick for choices, and a firm tap for things that get saved. */
@Stable
class Haptics(private val feedback: HapticFeedback) {
    fun tick() = feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    fun confirm() = feedback.performHapticFeedback(HapticFeedbackType.LongPress)
}

@Composable
fun rememberHaptics(): Haptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { Haptics(feedback) }
}

/** A page sliding over the one before it, or back off it again. */
fun slidePage(forward: Boolean): ContentTransform {
    val ease = tween<IntOffset>(320, easing = FastOutSlowInEasing)
    val dir = if (forward) 1 else -1
    return (slideInHorizontally(ease) { it / 4 * dir } + fadeIn(tween(260)))
        .togetherWith(slideOutHorizontally(ease) { -it / 4 * dir } + fadeOut(tween(180)))
}

/** A number whose digits roll up or down like an odometer. TalkBack reads it as one number. */
@Composable
fun RollingNumber(
    value: Int,
    color: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.SemiBold
) {
    val label = String.format(Locale.US, "%,d", value)
    Row(modifier.clearAndSetSemantics { text = AnnotatedString(label) }) {
        label.forEachIndexed { i, char ->
            // Counting places from the right keeps each digit in its column as the number grows.
            key(label.length - i) {
                AnimatedContent(
                    targetState = char to value,
                    transitionSpec = {
                        val up = targetState.second >= initialState.second
                        (slideInVertically(spring(0.7f, 420f)) { if (up) it else -it } + fadeIn(tween(160)))
                            .togetherWith(slideOutVertically(tween(180)) { if (up) -it else it } + fadeOut(tween(140)))
                            .using(SizeTransform(clip = false))
                    },
                    contentKey = { it.first }, // only digits that changed will roll
                    label = "digit"
                ) { (c, _) ->
                    Text(
                        c.toString(), color = color, fontSize = fontSize, fontWeight = fontWeight,
                        fontFamily = HeadingFont, maxLines = 1
                    )
                }
            }
        }
    }
}

/** A placeholder block with light sweeping across it. */
@Composable
private fun Shimmer(modifier: Modifier, shape: Shape = MizuShapes.Control) {
    val sweep = rememberInfiniteTransition(label = "shimmer").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "shimmerSweep"
    )
    Spacer(
        modifier.clip(shape).drawWithCache {
            val band = size.width.coerceAtLeast(1f)
            val light = Brush.linearGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (MizuColors.isDark) 0.09f else 0.7f),
                    Color.Transparent
                ),
                start = Offset.Zero, end = Offset(band, 0f)
            )
            onDrawBehind {
                drawRect(if (MizuColors.isDark) MizuColors.CardHi.copy(alpha = 0.6f) else MizuColors.Line.copy(alpha = 0.6f))
                // Move the canvas rather than building a new brush on every frame.
                val x = (sweep.value * 2f - 1f) * size.width
                drawContext.transform.translate(x, 0f)
                drawRect(light)
                drawContext.transform.translate(-x, 0f)
            }
        }
    )
}

/** Shaped like the Home screen, so nothing jumps when the data arrives. */
@Composable
fun HomeSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .padding(Space.screen)
            .clearAndSetSemantics { contentDescription = "Loading" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        // The menu and the bell
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(2) { Shimmer(Modifier.size(48.dp), CircleShape) }
        }
        // The greeting and the character
        Row(Modifier.fillMaxWidth().height(244.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                Shimmer(Modifier.size(width = 130.dp, height = 32.dp))
                Shimmer(Modifier.size(width = 160.dp, height = 40.dp))
                Shimmer(Modifier.size(width = 120.dp, height = 40.dp))
            }
            Shimmer(Modifier.size(width = 160.dp, height = 204.dp), MizuShapes.Card)
        }
        // Progress, then quick add
        Row(Modifier.height(290.dp), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Shimmer(Modifier.weight(1.4f).fillMaxHeight(), MizuShapes.Card)
            Shimmer(Modifier.weight(1f).fillMaxHeight(), MizuShapes.Card)
        }
        Shimmer(Modifier.fillMaxWidth().weight(1f), MizuShapes.Card)
    }
}

/** A friendly buddy (in Focus, a drop) for when there's nothing to show yet. */
@Composable
fun EmptyState(buddy: Buddy, title: String, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(vertical = Space.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        if (MizuColors.isFocus) {
            Icon(painterResource(R.drawable.sym_drop), null, tint = MizuColors.Accent, modifier = Modifier.size(56.dp))
        } else {
            CharacterCanvas(buddy, 1f, Modifier.height(150.dp))
        }
        Text(
            title, color = MizuColors.Text, fontSize = 20.sp, fontFamily = HeadingFont,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
        )
        Text(text, color = MizuColors.Muted, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}
