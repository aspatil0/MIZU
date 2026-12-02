package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.hasNewDailyBuddy
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.Confetti
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.RarityTag
import com.devinetech.mizu.ui.components.style
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Celebrates a newly collected buddy. Each rarity has its own entrance:
 * Common bounces in, Rare flips like a card, Epic spins in on shockwaves, and Legendary
 * takes over the whole screen.
 */
@Composable
fun BuddyReveal(buddy: Buddy, data: AppData, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        if (buddy.rarity == Rarity.LEGENDARY) LegendaryReveal(buddy, onDismiss)
        else CardReveal(buddy, data, onDismiss)
    }
}

@Composable
internal fun CardReveal(buddy: Buddy, data: AppData, onDismiss: () -> Unit) {
    val style = buddy.rarity.style
    val enter = remember { Animatable(0f) }
    val shock = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        launch { shock.animateTo(1f, tween(1100, easing = LinearOutSlowInEasing)) }
        enter.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 150f))
    }

    Box(
        Modifier.fillMaxSize().background(MizuColors.Scrim).systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 420.dp)
                .graphicsLayer {
                    val t = enter.value
                    alpha = (t * 3f).coerceIn(0f, 1f)
                    when (buddy.rarity) {
                        Rarity.RARE -> {
                            cameraDistance = 14f * density
                            rotationY = (1f - t) * 150f
                        }
                        Rarity.EPIC -> {
                            scaleX = 0.3f + 0.7f * t
                            scaleY = scaleX
                            rotationZ = (1f - t) * -200f
                        }
                        else -> {
                            scaleX = 0.6f + 0.4f * t
                            scaleY = scaleX
                        }
                    }
                },
            shape = RoundedCornerShape(28.dp),
            color = MizuColors.Card,
            border = BorderStroke(2.dp, style.frame)
        ) {
            Column(
                Modifier
                    .background(style.card)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Text(
                    stringResource(R.string.reveal_goal),
                    color = MizuColors.AmberText, fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp, letterSpacing = 1.5.sp, textAlign = TextAlign.Center
                )
                Box(Modifier.size(width = 250.dp, height = 226.dp), contentAlignment = Alignment.Center) {
                    if (buddy.rarity != Rarity.COMMON) LightRays(style.glow, Modifier.fillMaxSize())
                    if (buddy.rarity == Rarity.EPIC) Shockwaves(style.glow, Modifier.fillMaxSize()) { shock.value }
                    CharacterCanvas(
                        buddy, 1f,
                        Modifier.size(width = 172.dp, height = 206.dp).graphicsLayer {
                            val t = enter.value
                            scaleX = 0.4f + 0.6f * t
                            scaleY = scaleX
                        },
                        mood = Mood.HAPPY
                    )
                }
                RevealText(buddy)
                Text(
                    when {
                        data.collected.size >= Buddies.all.size -> stringResource(R.string.reveal_all)
                        data.hasNewDailyBuddy() ->
                            stringResource(R.string.reveal_tomorrow, buddy.name)
                        else -> stringResource(R.string.reveal_streak, buddy.name)
                    },
                    color = MizuColors.Muted, fontSize = 14.sp, textAlign = TextAlign.Center
                )
                RevealButton(stringResource(R.string.reveal_yay), style.glow, onDismiss)
            }
        }
        Confetti(Modifier.matchParentSize())
    }
}

/**
 * About four seconds: a trembling silhouette pulls in light, a white flash, then the buddy
 * bursts out in gold.
 */
@Composable
internal fun LegendaryReveal(buddy: Buddy, onDismiss: () -> Unit) {
    val style = buddy.rarity.style
    val charge = remember { Animatable(0f) }
    val flash = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    val shock = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    var revealed by remember { mutableStateOf(false) }
    // Every effect is centred on the buddy, wherever the text leaves it.
    var buddyY by remember { mutableFloatStateOf(0f) }
    val onBuddy = Modifier.fillMaxSize().graphicsLayer {
        if (buddyY > 0f) translationY = buddyY - size.height / 2f
    }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(Unit) {
        launch {
            // Taps that speed up while the light builds.
            var gap = 320L
            while (!revealed && gap > 60L) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                delay(gap)
                gap = gap * 86 / 100
            }
        }
        charge.animateTo(1f, tween(2000, easing = FastOutLinearInEasing))
        flash.animateTo(1f, tween(140))
        revealed = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        launch { flash.animateTo(0f, tween(900, easing = LinearOutSlowInEasing)) }
        launch { shock.animateTo(1f, tween(1500, easing = LinearOutSlowInEasing)) }
        launch { burst.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 110f)) }
        delay(500)
        words.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1C1030), Color(0xFF3A1E1A), Color(0xFF0E0A1A)))
            ),
        contentAlignment = Alignment.Center
    ) {
        if (revealed) LightRays(style.glow, onBuddy, rays = 16)
        if (!revealed) ChargingLight(style.glow, onBuddy) { charge.value }
        Shockwaves(style.glow, onBuddy) { shock.value }

        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.m, Alignment.CenterVertically)
        ) {
            Text(
                stringResource(R.string.reveal_legendary),
                modifier = Modifier.graphicsLayer { alpha = words.value },
                color = style.glow, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, letterSpacing = 3.sp
            )
            Box(Modifier.onGloballyPositioned { buddyY = it.boundsInRoot().center.y }) {
                CharacterCanvas(
                    buddy,
                    level = if (revealed) 1f else 0f,
                    modifier = Modifier.size(width = 250.dp, height = 300.dp).graphicsLayer {
                        val c = charge.value
                        val s = if (revealed) 0.55f + 0.45f * burst.value else 0.8f - 0.12f * c
                        scaleX = s
                        scaleY = s
                        // Trembles harder as the light builds.
                        translationX = if (revealed) 0f else sin(c * c * 90f) * 5.dp.toPx() * c
                    },
                    silhouette = Color(0xFF06040C),
                    mood = if (revealed) Mood.HAPPY else Mood.NORMAL
                )
            }
            Column(
                Modifier.graphicsLayer {
                    alpha = words.value
                    translationY = (1f - words.value) * 40.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                RevealText(buddy, onDark = true)
                Text(
                    stringResource(R.string.reveal_reward, buddy.streakDays ?: 0, buddy.name),
                    color = MizuColors.OnDark, fontSize = 15.sp, textAlign = TextAlign.Center
                )
                // Only tappable once it can be seen.
                RevealButton(stringResource(R.string.reveal_incredible), style.glow) { if (words.value > 0.5f) onDismiss() }
            }
        }
        if (revealed) Confetti(Modifier.matchParentSize(), originY = 0.42f)
        Canvas(Modifier.fillMaxSize()) {
            if (flash.value > 0f) drawRect(Color.White, alpha = flash.value)
        }
    }
}

@Composable
private fun RevealText(buddy: Buddy, onDark: Boolean = false) {
    val color = if (onDark) MizuColors.OnDark else MizuColors.Text
    Column(
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s)
    ) {
        Text(
            buddy.name, color = color, fontSize = 30.sp, fontFamily = HeadingFont,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
        RarityTag(
            buddy.rarity, fontSize = 12.sp,
            color = if (onDark) buddy.rarity.style.glow else buddy.rarity.style.text
        )
        Text(buddy.story, color = color, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun RevealButton(text: String, color: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(min = 54.dp),
        shape = MizuShapes.Control,
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = MizuColors.Ink)
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
}

/** Three rings that race outwards. [progress] is read while drawing. */
@Composable
private fun Shockwaves(color: Color, modifier: Modifier, progress: () -> Float) {
    Canvas(modifier) {
        val p = progress()
        if (p <= 0f || p >= 1f) return@Canvas
        for (i in 0 until 3) {
            val t = ((p - i * 0.14f) / 0.72f).coerceIn(0f, 1f)
            if (t <= 0f || t >= 1f) continue
            drawCircle(
                color,
                radius = size.maxDimension * 0.6f * t,
                center = center,
                alpha = (1f - t) * 0.8f,
                style = Stroke((1f - t) * 14.dp.toPx() + 1f)
            )
        }
    }
}

/** Sparks spiralling into the middle. */
@Composable
private fun ChargingLight(color: Color, modifier: Modifier, progress: () -> Float) {
    Canvas(modifier) {
        val p = progress()
        val reach = size.minDimension * 0.75f
        val glow = size.minDimension * (0.25f + 0.25f * p)
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.65f * p), Color.Transparent), center, glow), glow
        )
        for (i in 0 until 44) {
            // Each spark loops inwards at its own offset, faster as the charge builds.
            // 0.755 and the golden angle below are unrelated, so the sparks spread out evenly.
            val t = (p * (2.2f + 1.6f * p) + i * 0.755f) % 1f
            val angle = (i * 2.399f) + t * (PI / 2).toFloat()
            val r = reach * (1f - t)
            val at = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
            drawCircle(color, (1.5f + 3f * t).dp.toPx(), at, alpha = t * (0.3f + 0.7f * p))
        }
    }
}
