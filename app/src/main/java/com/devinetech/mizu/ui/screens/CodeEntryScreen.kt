package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CodeLimits
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.RedeemResult
import com.devinetech.mizu.data.codeWaitMs
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.Confetti
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.PerkList
import com.devinetech.mizu.ui.components.ProButton
import com.devinetech.mizu.ui.components.ProGold
import com.devinetech.mizu.ui.components.ProTextBrush
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import com.devinetech.mizu.ui.components.mizuBackdrop
import kotlinx.coroutines.delay

/** Enter a code, then celebrate. */
@Composable
fun CodeEntry(data: AppData, vm: MizuViewModel, onClose: () -> Unit) {
    var unlocked by rememberSaveable { mutableStateOf<Premium?>(null) }
    var failures by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<RedeemResult?>(null) }
    var checking by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val plan = unlocked
        if (plan != null) {
            PremiumCelebration(plan, onClose)
        } else {
            CodeEntryContent(
                result = result,
                failures = failures,
                waitMs = rememberCodeWait(data),
                enabled = !checking,
                onCode = { code ->
                    checking = true
                    vm.redeemCode(code) { outcome ->
                        checking = false
                        result = outcome
                        when (outcome) {
                            is RedeemResult.Unlocked -> unlocked = outcome.plan
                            is RedeemResult.Invalid, is RedeemResult.Locked -> failures++
                            is RedeemResult.AlreadyIncluded -> Unit
                        }
                    }
                },
                onClose = onClose
            )
        }
    }
}

/** Counts down the wait after too many wrong codes. */
@Composable
private fun rememberCodeWait(data: AppData): Long {
    var wait by remember { mutableLongStateOf(data.codeWaitMs(System.currentTimeMillis())) }
    LaunchedEffect(data.codeLockedUntil) {
        do {
            wait = data.codeWaitMs(System.currentTimeMillis())
            delay(250)
        } while (wait > 0)
    }
    return wait
}

/** @param failures goes up with each wrong code, which shakes and clears the boxes. */
@Composable
internal fun CodeEntryContent(
    result: RedeemResult?,
    failures: Int,
    waitMs: Long,
    enabled: Boolean,
    onCode: (String) -> Unit,
    onClose: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    val shake = remember { Animatable(0f) }
    val haptics = rememberHaptics()
    val locked = waitMs > 0

    LaunchedEffect(failures) {
        if (failures == 0) return@LaunchedEffect
        haptics.confirm()
        for (x in listOf(1f, -1f, 0.75f, -0.75f, 0.4f, -0.4f, 0f)) shake.animateTo(x, tween(55))
        code = ""
    }
    LaunchedEffect(result) { if (result is RedeemResult.AlreadyIncluded) code = "" }

    Box(Modifier.fillMaxSize().mizuBackdrop()) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
        ) {
            CharacterCanvas(Buddies.byId("inspector_ink"), 1f, Modifier.height(150.dp))
            Text(
                stringResource(R.string.code_title), modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 28.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.code_sub, CodeLimits.LENGTH),
                color = MizuColors.Muted, fontSize = 16.sp, textAlign = TextAlign.Center
            )
            PinInput(
                value = code,
                enabled = enabled && !locked,
                error = locked || (result is RedeemResult.Invalid && code.isEmpty()),
                onChange = {
                    code = it
                    if (it.length == CodeLimits.LENGTH) onCode(it)
                },
                modifier = Modifier.graphicsLayer { translationX = shake.value * 14.dp.toPx() }
            )
            Text(
                message(result, waitMs),
                modifier = Modifier.heightIn(min = 44.dp).semantics {
                    // Announce each result, but not every second of the countdown.
                    if (!locked) liveRegion = LiveRegionMode.Assertive
                },
                color = if (result is RedeemResult.AlreadyIncluded && !locked) MizuColors.Text else MizuColors.Red,
                fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.not_now), color = MizuColors.Muted, fontSize = 16.sp)
            }
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(Space.s)
        ) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.guide_close), tint = MizuColors.Text) }
    }
}

@Composable
private fun message(result: RedeemResult?, waitMs: Long): String = when {
    waitMs > 0 -> stringResource(R.string.code_wait, ((waitMs + 999) / 1000).toInt())
    result is RedeemResult.Invalid ->
        if (result.triesLeft == 1) stringResource(R.string.code_invalid_one)
        else stringResource(R.string.code_invalid_many, result.triesLeft)
    result is RedeemResult.AlreadyIncluded -> stringResource(R.string.code_already, result.current.label)
    else -> ""
}

/** One text field drawn as separate boxes, so typing, pasting and TalkBack work normally. */
@Composable
private fun PinInput(
    value: String, enabled: Boolean, error: Boolean, onChange: (String) -> Unit, modifier: Modifier
) {
    val codeLabel = stringResource(R.string.code_label, CodeLimits.LENGTH)
    val focus = remember { FocusRequester() }
    LaunchedEffect(enabled) { if (enabled) runCatching { focus.requestFocus() } }
    BasicTextField(
        value = value,
        onValueChange = { typed ->
            val digits = typed.filter { it in '0'..'9' }.take(CodeLimits.LENGTH)
            if (digits != value) onChange(digits)
        },
        modifier = modifier
            .focusRequester(focus)
            .semantics { contentDescription = codeLabel },
        enabled = enabled,
        singleLine = true,
        textStyle = TextStyle(color = Color.Transparent),
        cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        decorationBox = { field ->
            Box(contentAlignment = Alignment.Center) {
                // Kept so the keyboard and TalkBack work. It's invisible: the boxes show the digits.
                Box(Modifier.size(1.dp)) { field() }
                Row(
                    Modifier.clearAndSetSemantics {},
                    horizontalArrangement = Arrangement.spacedBy(Space.m)
                ) {
                    repeat(CodeLimits.LENGTH) { i -> PinBox(value.getOrNull(i), i == value.length, enabled, error) }
                }
            }
        }
    )
}

@Composable
private fun PinBox(digit: Char?, active: Boolean, enabled: Boolean, error: Boolean) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(digit) {
        if (digit != null) {
            pop.snapTo(1.18f)
            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 420f))
        }
    }
    val edge = when {
        error -> MizuColors.Red
        active && enabled -> MizuColors.Accent
        digit != null -> MizuColors.Amber
        else -> MizuColors.Line
    }
    Surface(
        modifier = Modifier.size(width = 60.dp, height = 72.dp).graphicsLayer {
            scaleX = pop.value
            scaleY = pop.value
        },
        shape = MizuShapes.Control,
        color = MizuColors.Card,
        border = BorderStroke(if (active || error) 2.5.dp else 1.5.dp, edge)
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                digit != null -> Text(
                    digit.toString(), color = MizuColors.Text, fontSize = 32.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                !enabled && error -> Icon(
                    Icons.Filled.Lock, contentDescription = null, tint = MizuColors.Red,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun PremiumCelebration(plan: Premium, onClose: () -> Unit) {
    val pop = remember { Animatable(0.3f) }
    val haptics = rememberHaptics()
    LaunchedEffect(Unit) {
        haptics.confirm()
        pop.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 150f))
    }
    Box(Modifier.fillMaxSize().mizuBackdrop(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
        ) {
            Box(Modifier.size(width = 280.dp, height = 250.dp), contentAlignment = Alignment.Center) {
                LightRays(ProGold, Modifier.fillMaxSize(), rays = 16)
                CharacterCanvas(
                    Buddies.byId(plan.mascot), 1f,
                    Modifier.height(230.dp).graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    },
                    mood = Mood.HAPPY
                )
            }
            Text(
                stringResource(R.string.code_unlocked, plan.label),
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
                style = TextStyle(brush = ProTextBrush),
                fontSize = 32.sp, lineHeight = 38.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            )
            Text(
                stringResource(R.string.code_thanks),
                color = MizuColors.Text, fontSize = 17.sp, textAlign = TextAlign.Center
            )
            Box(Modifier.widthIn(max = 420.dp)) { PerkList(plan) }
            ProButton(stringResource(R.string.code_go), onClose, Modifier.fillMaxWidth().widthIn(max = 420.dp))
        }
        Confetti(Modifier.matchParentSize())
    }
}
