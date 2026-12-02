package com.devinetech.mizu.ui.components

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.MizuMood
import kotlin.math.PI
import kotlin.math.sin

/**
 * Mizu's mood art, `res/drawable-nodpi/mizu_mood_<mood>.webp`, or 0 if it hasn't been added yet.
 * Looked up by name so adding the art needs no code (res/raw/keep.xml keeps it).
 */
@SuppressLint("DiscouragedApi")
fun moodArt(context: Context, mood: MizuMood): Int =
    context.resources.getIdentifier("mizu_mood_" + mood.name.lowercase(), "drawable", context.packageName)

private fun saturation(s: Float): FloatArray {
    val r = 0.213f
    val g = 0.715f
    val b = 0.072f
    return floatArrayOf(
        r + (1 - r) * s, g - g * s, b - b * s, 0f, 0f,
        r - r * s, g + (1 - g) * s, b - b * s, 0f, 0f,
        r - r * s, g - g * s, b + (1 - b) * s, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )
}

private val GREY = saturation(0f)

/**
 * The colour change for each mood on the stand-in art made from the logo, as a 4 x 5 colour
 * matrix, or null for none. Notifications use the same numbers. Real mood art is drawn as it is.
 */
fun moodColours(mood: MizuMood): FloatArray? = when (mood) {
    MizuMood.OVERJOYED -> floatArrayOf(1.08f, 0f, 0f, 0f, 14f, 0f, 1.04f, 0f, 0f, 8f, 0f, 0f, 0.9f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    MizuMood.HAPPY, MizuMood.FINE -> null
    MizuMood.GRUMPY -> floatArrayOf(1.1f, 0.1f, 0f, 0f, 18f, 0f, 0.86f, 0f, 0f, 0f, 0f, 0f, 0.78f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    MizuMood.THIRSTY -> saturation(0.6f)
    MizuMood.DRYING -> saturation(0.3f)
    MizuMood.FADED, MizuMood.EVAPORATED -> GREY
}

private val Grey = ColorFilter.colorMatrix(ColorMatrix(GREY))

/**
 * Mizu's face for [mood]. Until the real mood art exists, it's the logo with a colour change and
 * a little animation for each mood: a sparkle, a bob, a shake, a droop. [comeback] runs the
 * colour back in from the bottom once. Decorative: the speech bubble beside it says the mood.
 */
@Composable
fun MoodAvatar(mood: MizuMood, modifier: Modifier = Modifier, comeback: Boolean = false) {
    val context = LocalContext.current
    val art = remember(mood) { moodArt(context, mood) }
    val motion = rememberInfiniteTransition(label = "mood")
    val wave by motion.animateFloat(
        0f, 1f, infiniteRepeatable(tween(if (mood == MizuMood.GRUMPY) 500 else 2400, easing = LinearEasing)),
        label = "wave"
    )
    val back = remember { Animatable(if (comeback) 0f else 1f) }
    LaunchedEffect(comeback) { if (comeback) back.animateTo(1f, tween(1600, easing = FastOutSlowInEasing)) }
    val cracks = remember { Path() }
    val reveal = remember { Path() }
    val ring = Color(0xFFFFD35C)

    Box(
        modifier
            .clearAndSetSemantics {}
            .graphicsLayer {
                val t = (wave * 2 * PI).toFloat()
                val small = when (mood) {
                    MizuMood.FADED -> 0.92f
                    MizuMood.EVAPORATED -> 0.8f
                    else -> 1f
                }
                // A stretch as the colour comes back.
                val stretch = if (back.value < 1f) 0.08f * sin(back.value * PI.toFloat()) else 0f
                scaleX = small * (1f - stretch / 2)
                scaleY = small * (1f + stretch)
                when (mood) {
                    MizuMood.OVERJOYED, MizuMood.HAPPY -> translationY = -6.dp.toPx() * kotlin.math.abs(sin(t))
                    MizuMood.FINE -> translationY = -3.dp.toPx() * sin(t)
                    MizuMood.GRUMPY -> rotationZ = 3f * sin(t)
                    MizuMood.THIRSTY, MizuMood.DRYING -> {
                        rotationZ = -4f + 2f * sin(t)
                        translationY = 3.dp.toPx()
                    }
                    MizuMood.FADED -> translationY = 4.dp.toPx()
                    MizuMood.EVAPORATED -> {
                        translationY = size.height * 0.12f
                        alpha = 0.6f
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (art != 0) {
            Image(painterResource(art), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else {
            val filter = remember(mood) { moodColours(mood)?.let { ColorFilter.colorMatrix(ColorMatrix(it)) } }
            val face = painterResource(R.drawable.ic_launcher_fg)
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val glow = Brush.radialGradient(
                            listOf(ring.copy(alpha = 0.55f), Color.Transparent),
                            radius = size.minDimension * 0.62f
                        )
                        onDrawBehind { if (mood == MizuMood.OVERJOYED) drawCircle(glow, radius = size.minDimension * 0.62f) }
                    }
            ) {
                // The launcher picture is the head with a margin around it: zoom past the margin.
                val zoomed = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .graphicsLayer {
                        scaleX = 1.45f
                        scaleY = 1.45f
                    }
                Image(face, null, zoomed, contentScale = ContentScale.Crop, colorFilter = if (back.value < 1f) Grey else filter)
                // The colour rushing back from the bottom.
                if (back.value < 1f) {
                    Image(
                        face, null,
                        zoomed.drawWithContent {
                            val top = size.height * (1f - back.value)
                            reveal.rewind()
                            reveal.moveTo(0f, top)
                            reveal.quadraticTo(size.width * 0.5f, top - size.height * 0.04f, size.width, top)
                            reveal.lineTo(size.width, size.height)
                            reveal.lineTo(0f, size.height)
                            reveal.close()
                            clipPath(reveal) { this@drawWithContent.drawContent() }
                        },
                        contentScale = ContentScale.Crop,
                        colorFilter = filter
                    )
                }
                if (mood == MizuMood.FADED && back.value >= 1f) {
                    // Dry cracks across the picture.
                    Box(
                        Modifier.fillMaxSize().clip(CircleShape).drawWithCache {
                            val w = size.width
                            val h = size.height
                            cracks.rewind()
                            cracks.moveTo(w * 0.18f, h * 0.30f); cracks.lineTo(w * 0.32f, h * 0.42f)
                            cracks.lineTo(w * 0.28f, h * 0.55f); cracks.lineTo(w * 0.40f, h * 0.66f)
                            cracks.moveTo(w * 0.32f, h * 0.42f); cracks.lineTo(w * 0.45f, h * 0.38f)
                            cracks.moveTo(w * 0.70f, h * 0.22f); cracks.lineTo(w * 0.62f, h * 0.36f)
                            cracks.lineTo(w * 0.74f, h * 0.48f); cracks.lineTo(w * 0.68f, h * 0.62f)
                            cracks.moveTo(w * 0.74f, h * 0.48f); cracks.lineTo(w * 0.86f, h * 0.52f)
                            cracks.moveTo(w * 0.50f, h * 0.74f); cracks.lineTo(w * 0.58f, h * 0.84f)
                            val line = Stroke(w * 0.018f, cap = StrokeCap.Round)
                            onDrawWithContent {
                                drawPath(cracks, Color(0x80303A46), style = line)
                            }
                        }
                    )
                }
            }
        }
        // Little extras: sparkles, an anger mark, sweat drops, z z z.
        val extra = when (mood) {
            MizuMood.OVERJOYED -> "✨"
            MizuMood.GRUMPY -> "💢"
            MizuMood.DRYING -> "💦"
            MizuMood.EVAPORATED -> "z z z"
            else -> null
        }
        if (extra != null) {
            Text(
                extra,
                fontSize = if (mood == MizuMood.EVAPORATED) 14.sp else 22.sp,
                color = Color(0xFF5B6B80),
                modifier = Modifier.align(Alignment.TopEnd).graphicsLayer {
                    val t = (wave * 2 * PI).toFloat()
                    translationY = if (mood == MizuMood.DRYING) 10.dp.toPx() * wave else -4.dp.toPx() * sin(t)
                    alpha = if (mood == MizuMood.DRYING) 1f - wave else 1f
                }
            )
        }
    }
}

