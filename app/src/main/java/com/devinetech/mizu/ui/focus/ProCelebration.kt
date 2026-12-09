package com.devinetech.mizu.ui.focus

import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.drawBehind
import com.devinetech.mizu.data.crew
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devinetech.mizu.R
import com.devinetech.mizu.data.GoalMoment
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.ui.theme.FocusAccents
import com.devinetech.mizu.ui.theme.focusNumber
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/*
 * Pro's celebrations: one dark, full-screen template (dark in the light theme too) for a goal
 * reached, the vessel it collects, a rank up and a streak milestone. The motion lasts under two
 * seconds, everything can be skipped, and "remove animations" keeps it still.
 */

// The celebration is always dark, so its colours are fixed rather than the theme's.
// Calm Pro: the celebration is the dark "Deep Ocean" in both themes, with light text.
private val Night = Color(0xFF1B3644)
private val NightTop = Color(0xFF2E5566)
private val NightBottom = Color(0xFF0E1C25)
private val NightText = Color(0xFFEAF3F7)
private val NightMuted = Color(0xFFBACCD6)

/**
 * The goal is reached and a crew avatar unlocks: its silhouette fills with water from the bottom
 * (1.5 s), then its name, tier and lore fade in, with "Set as active" and "Later".
 */
@Composable
fun ProGoalReached(moment: GoalMoment, onDone: () -> Unit, onEditGoal: () -> Unit, onSetActive: () -> Unit = onDone) {
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ProGoalReachedContent(moment, onDone, onEditGoal, onSetActive)
    }
}

/** The reveal itself, without its window (the screenshot tests draw this). */
@Composable
fun ProGoalReachedContent(
    moment: GoalMoment, onDone: () -> Unit, @Suppress("UNUSED_PARAMETER") onEditGoal: () -> Unit, onSetActive: () -> Unit = onDone
) {
    val still = rememberReduceMotion()
    val fill = remember { Animatable(if (still) 1f else 0f) }
    val words = remember { Animatable(if (still) 1f else 0f) }
    val view = LocalView.current
    LaunchedEffect(Unit) {
        // One light tap: calm, not a fanfare.
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (still) return@LaunchedEffect
        fill.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
        words.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
    }
    val vessel = moment.vessel
    val avatar = vessel.crew
    val glow = Color(avatar.colour)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NightTop, Night, NightBottom)))) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Text(
                stringResource(R.string.celebrate_goal) + " · " + stringResource(R.string.celebrate_points, moment.points),
                color = NightMuted, fontSize = 15.sp, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Box(
                Modifier.size(280.dp).drawBehind {
                    // The avatar's own colour glows behind it as the water rises.
                    val r = size.minDimension * (0.35f + 0.15f * fill.value)
                    drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.5f * fill.value), glow.copy(alpha = 0f)), center, r), r, center)
                },
                contentAlignment = Alignment.Center
            ) {
                CrewFill(vessel, fill.value, description = avatar.name, modifier = Modifier.width(230.dp), live = false)
            }
            Column(
                Modifier.graphicsLayer {
                    alpha = words.value
                    translationY = (1f - words.value) * 8.dp.toPx()
                }.semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    avatar.name, color = NightText, fontSize = 30.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )
                Text(avatar.tier.label + " · " + stringResource(avatar.rarity.nameRes), color = NightMuted, fontSize = 15.sp)
                Box(Modifier.width(56.dp).height(2.dp).clip(CircleShape).background(glow))
                if (avatar.lore != 0) Text(
                    stringResource(avatar.lore), color = NightText, fontSize = 17.sp, lineHeight = 24.sp, textAlign = TextAlign.Center
                )
                moment.newRank?.let { rank ->
                    Text(stringResource(R.string.celebrate_rank_up) + ": " + rank.name, color = NightMuted, fontSize = 14.sp)
                }
                moment.milestone?.let {
                    Text(stringResource(R.string.celebrate_streak, it), color = FocusAccents.Aqua, fontSize = 15.sp)
                }
            }
            Spacer(Modifier.heightIn(min = 4.dp))
            Button(
                onClick = onSetActive, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = NightText, contentColor = Color(0xFF0D2340))
            ) { Text(stringResource(R.string.cc_set_active), fontWeight = FontWeight.Medium, fontSize = 17.sp) }
            TextButton(onClick = onDone, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cc_later), color = Color(0xFF8CC2FF), fontSize = 16.sp)
            }
        }
    }
}

/** Droplets flying out of the top of the vessel and falling, as [t] goes from 0 to 1. Decorative. */
@Composable
private fun Droplets(t: Float, modifier: Modifier) {
    val count = 22
    Spacer(
        modifier.clearAndSetSemantics {}.drawWithContent {
            if (t <= 0f || t >= 1f) return@drawWithContent
            val cx = size.width / 2
            val top = size.height * 0.28f
            for (i in 0 until count) {
                // Fixed angles and speeds, so the burst looks the same every time.
                val angle = Math.toRadians(-90.0 + (i - count / 2f) * 7.5)
                val speed = size.height * (0.55f + (i * 37 % 11) / 22f)
                val x = cx + cos(angle).toFloat() * speed * t
                val y = top + sin(angle).toFloat() * speed * t + size.height * 1.1f * t * t
                val r = 3.dp.toPx() + (i % 4) * 1.dp.toPx()
                drawCircle(Color(0xFF8CC2FF).copy(alpha = 1f - t), r, Offset(x, y))
            }
        }
    )
}
