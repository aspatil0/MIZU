package com.devinetech.mizu.ui.badges

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.BadgeDef
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.focus.FOCUS_MOTION_MS
import com.devinetech.mizu.ui.focus.Medal
import com.devinetech.mizu.ui.theme.FocusAccents
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import java.time.LocalDate

/*
 * Focus's badge screens: calm. The medal fades and scales in, light passes over it once, and
 * the phone gives one tap. No confetti, rays or glow.
 */

/** Focus's "Badge earned" screen. Same choices as the Playful one. */
@Composable
internal fun FocusBadgeUnlock(
    def: BadgeDef,
    earned: LocalDate?,
    celebrate: Boolean,
    showName: Boolean,
    onShowName: (Boolean) -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onClose: () -> Unit,
    more: Boolean,
    message: String?,
    nameAvailable: Boolean,
    animate: Boolean
) {
    val moving = celebrate && animate
    val reveal = remember { Animatable(if (moving) 0f else 1f) }
    val shine = remember { Animatable(if (moving) 0f else 1f) }
    val haptics = rememberHaptics()
    LaunchedEffect(Unit) {
        if (!moving) return@LaunchedEffect
        reveal.animateTo(1f, tween(FOCUS_MOTION_MS, easing = FastOutSlowInEasing))
        haptics.confirm()
        shine.animateTo(1f, tween(FOCUS_MOTION_MS * 3, easing = LinearEasing))
    }
    Page {
        Text(
            stringResource(if (celebrate) R.string.focus_badge_earned else R.string.focus_badge_title),
            color = NightMuted, fontSize = 15.sp,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        Box(
            Modifier
                .padding(vertical = 16.dp)
                .graphicsLayer {
                    alpha = reveal.value
                    val s = 0.85f + 0.15f * reveal.value
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center
        ) {
            Medal(def.tier, def.category, earned = true, size = 168.dp)
            // One band of light across the medal, then gone.
            Box(
                Modifier
                    .size(168.dp)
                    .clip(CircleShape)
                    .drawWithContent {
                        val p = shine.value
                        if (p <= 0f || p >= 1f) return@drawWithContent
                        val x = -size.width + p * size.width * 2
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                                start = Offset(x, 0f), end = Offset(x + size.width * 0.6f, size.height)
                            )
                        )
                    }
            )
        }
        Text(
            def.name, color = NightText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }
        )
        Text(def.tag, color = NightMuted, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
        Text(
            listOfNotNull(tierLabel(def.tier), earnedOn(earned)).joinToString(" · "),
            color = NightText, fontSize = 14.sp, fontWeight = FontWeight.Medium
        )
        if (nameAvailable) Row(
            Modifier
                .heightIn(min = 48.dp)
                .toggleable(value = showName, role = Role.Switch, onValueChange = onShowName)
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.badge_show_name), color = NightText, fontSize = 15.sp)
            Switch(checked = showName, onCheckedChange = null)
        }
        message?.let {
            Text(
                it, color = Color(0xFF2EE6A6), fontSize = 15.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        Buttons(onShare, onDownload)
        TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(if (more) R.string.badge_next else R.string.badge_skip), color = NightLink, fontSize = 16.sp)
        }
    }
}

/** Focus's summary of several badges at once. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FocusBadgeSummary(badges: List<BadgeDef>, already: Boolean, onShare: () -> Unit, onClose: () -> Unit, message: String?) {
    Page {
        Text(
            pluralStringResource(
                if (already) R.plurals.focus_badge_summary else R.plurals.focus_badge_summary_more, badges.size, badges.size
            ),
            color = NightText, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            badges.forEach { b ->
                Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Medal(b.tier, b.category, earned = true, size = 64.dp)
                    Text(
                        b.name, color = NightText, fontSize = 12.sp, textAlign = TextAlign.Center,
                        maxLines = 2, lineHeight = 15.sp, modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        message?.let { Text(it, color = Color(0xFF2EE6A6), fontSize = 15.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        Button(
            onClick = onShare, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Control,
            colors = ButtonDefaults.buttonColors(containerColor = FocusAccents.Orange, contentColor = FocusAccents.OnOrange)
        ) { Text(stringResource(R.string.badge_share), fontWeight = FontWeight.SemiBold) }
        TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.badge_skip), color = NightLink, fontSize = 16.sp)
        }
    }
}

/** A plain full-screen page, centred, that scrolls with large text. */
// Celebrations are dark in both themes (like Pro's goal reached), so these colours are fixed.
private val Night = Color(0xFF050608)
private val NightText = Color(0xFFF2F5F9)
private val NightMuted = Color(0xFF8A94A3)
private val NightLink = Color(0xFF8CC2FF)
private val NightLine = Color(0xFF1D232C)

@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Night)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) { content() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Buttons(onShare: () -> Unit, onDownload: () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onShare, modifier = Modifier.heightIn(min = 52.dp).width(150.dp), shape = MizuShapes.Control,
            colors = ButtonDefaults.buttonColors(containerColor = FocusAccents.Orange, contentColor = FocusAccents.OnOrange)
        ) { Text(stringResource(R.string.badge_share), fontWeight = FontWeight.SemiBold) }
        OutlinedButton(
            onClick = onDownload, modifier = Modifier.heightIn(min = 52.dp).width(150.dp), shape = MizuShapes.Control,
            border = BorderStroke(1.dp, NightLine)
        ) { Text(stringResource(R.string.badge_download), color = NightText, fontWeight = FontWeight.SemiBold) }
    }
}
