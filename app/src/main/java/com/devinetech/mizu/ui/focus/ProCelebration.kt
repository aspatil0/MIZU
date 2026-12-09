package com.devinetech.mizu.ui.focus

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

/** The goal is reached: the new vessel overflows, droplets fly, and the points and any rank up show. */
@Composable
fun ProGoalReached(moment: GoalMoment, onDone: () -> Unit, onEditGoal: () -> Unit) {
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ProGoalReachedContent(moment, onDone, onEditGoal)
    }
}

/** The celebration itself, without its window (the screenshot tests draw this). */
@Composable
fun ProGoalReachedContent(moment: GoalMoment, onDone: () -> Unit, onEditGoal: () -> Unit) {
    val still = rememberReduceMotion()
    val fill = remember { Animatable(if (still) 1f else 0.55f) }
    val burst = remember { Animatable(if (still) 1f else 0f) }
    val rankIn = remember { Animatable(if (still) 1f else 0f) }
    val view = LocalView.current
    LaunchedEffect(Unit) {
        // A two-step haptic: the goal, then the reward.
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
        if (still) return@LaunchedEffect
        fill.animateTo(1.04f, tween(700, easing = FastOutSlowInEasing))
        burst.animateTo(1f, tween(900, easing = LinearEasing))
        delay(80)
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        if (moment.newRank != null) rankIn.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }
    val vessel = moment.vessel
    run {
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
                // "+40 points"
                Text(
                    stringResource(R.string.celebrate_points, moment.points),
                    color = NightText, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.clip(CircleShape).background(Color(0x1FFFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp)
                )
                Box(contentAlignment = Alignment.Center) {
                    // An avatar without a picture yet is shown by the stand-in (pictureFor); the
                    // words below always name what was really collected.
                    val shown = pictureFor(vessel)
                    CrewFill(
                        shown, fill.value, description = shown.proName(), modifier = Modifier.width(200.dp),
                        bumpKey = 1, live = !still
                    )
                    // Calm Pro: no confetti or flying drops; the avatar's own wave is the celebration.
                }
                Text(
                    stringResource(R.string.celebrate_goal), color = NightText, fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, lineHeight = 32.sp,
                    modifier = Modifier.semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    }
                )
                Text(
                    stringResource(R.string.celebrate_vessel, vessel.proName(), vessel.rarityLabel()),
                    color = vessel.rarity.proColor(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                )
                moment.newRank?.let { rank ->
                    Row(
                        Modifier.semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // The insignia flips in, then light sweeps across its metal once.
                        Box(
                            Modifier
                                .graphicsLayer {
                                    rotationY = (1f - rankIn.value) * 90f
                                    alpha = rankIn.value.coerceAtLeast(0.01f)
                                    cameraDistance = 12f * density
                                }
                                .drawWithContent {
                                    drawContent()
                                    val p = rankIn.value
                                    if (p in 0.4f..0.99f) {
                                        val x = (p - 0.4f) / 0.6f * size.width * 2 - size.width
                                        drawCircle(
                                            Brush.linearGradient(
                                                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                                                start = Offset(x, 0f), end = Offset(x + size.width * 0.5f, size.height)
                                            )
                                        )
                                    }
                                }
                        ) { Insignia(rank.name, reached = true, size = 56.dp) }
                        Column {
                            Text(stringResource(R.string.celebrate_rank_up), color = NightMuted, fontSize = 13.sp)
                            Text(rank.name, color = NightText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                moment.milestone?.let {
                    Text(
                        stringResource(R.string.celebrate_streak, it), color = FocusAccents.Aqua,
                        style = focusNumber(18)
                    )
                }
                Spacer(Modifier.heightIn(min = 4.dp))
                Button(
                    onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = NightText, contentColor = Color(0xFF0D2340))
                ) { Text(stringResource(R.string.celebrate_thanks), fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
                TextButton(onClick = onEditGoal, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.celebrate_edit_goal), color = Color(0xFF8CC2FF), fontSize = 15.sp)
                }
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
