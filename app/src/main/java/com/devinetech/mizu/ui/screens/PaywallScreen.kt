package com.devinetech.mizu.ui.screens

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.devinetech.mizu.BuildConfig
import com.devinetech.mizu.billing.ProOffer
import com.devinetech.mizu.billing.ProPlan
import com.devinetech.mizu.billing.PurchaseResult
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.FREE_BUDDY_COUNT
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.ProButton
import com.devinetech.mizu.ui.components.ProGold
import com.devinetech.mizu.ui.components.ProGradient
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/** Full-screen paywall. Closes by itself once Pro is unlocked. */
@Composable
fun Paywall(data: AppData, vm: MizuViewModel, onClose: () -> Unit) {
    val offers by vm.proOffers.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(data.proUnlocked) { if (data.proUnlocked) onClose() }

    val onResult: (PurchaseResult) -> Unit = { result ->
        busy = false
        message = when (result) {
            PurchaseResult.SUCCESS, PurchaseResult.CANCELLED -> null
            PurchaseResult.NOTHING_TO_RESTORE -> "No earlier purchase was found."
            PurchaseResult.UNAVAILABLE -> "Mizu Pro isn't on sale yet. Please check back soon!"
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PaywallContent(
            offers = offers,
            isKid = data.profile?.isKid == true,
            testMode = BuildConfig.DEBUG,
            busy = busy,
            message = message,
            onBuy = { plan ->
                if (activity != null && !busy) {
                    busy = true
                    vm.purchase(activity, plan, onResult)
                }
            },
            onRestore = {
                if (!busy) {
                    busy = true
                    vm.restorePurchases(onResult)
                }
            },
            onClose = onClose
        )
    }
}

@Composable
internal fun PaywallContent(
    offers: List<ProOffer>,
    isKid: Boolean,
    testMode: Boolean,
    busy: Boolean,
    message: String?,
    onBuy: (ProPlan) -> Unit,
    onRestore: () -> Unit,
    onClose: () -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(ProPlan.YEARLY) }
    val haptics = rememberHaptics()

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF3A2450), Color(0xFF1B1D3A), MizuColors.Bg)))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(bottom = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            Hero()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.xs)
            ) {
                Text(
                    "Mizu Pro",
                    modifier = Modifier.semantics { heading() },
                    style = TextStyle(brush = ProGradient),
                    fontSize = 42.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                )
                Text(
                    "Meet the whole crew and make Mizu yours",
                    color = MizuColors.Text, fontSize = 17.sp, textAlign = TextAlign.Center
                )
            }

            Comparison()

            Column(
                Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                offers.forEach { offer ->
                    PlanRow(offer, offer.plan == selected) {
                        haptics.tick()
                        selected = offer.plan
                    }
                }
            }

            if (isKid) {
                Text(
                    "Please ask a parent or guardian before buying anything.",
                    color = MizuColors.Amber, fontSize = 15.sp, textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }
            ProButton(
                when {
                    busy -> "One moment…"
                    testMode -> "Unlock for testing (no payment)"
                    else -> "Continue"
                },
                onClick = {
                    haptics.confirm()
                    onBuy(selected)
                }
            )
            if (message != null) {
                Text(
                    message,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MizuColors.Text, fontSize = 15.sp, textAlign = TextAlign.Center
                )
            }
            Row {
                TextButton(onClick = onRestore) { Text("Restore purchases", color = MizuColors.Muted) }
                TextButton(onClick = onClose) { Text("Not now", color = MizuColors.Muted) }
            }
            Text(
                "Every buddy you've collected is yours to keep, with or without Pro.",
                color = MizuColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center
            )
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(Space.s)
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = MizuColors.Text)
        }
    }
}

/** Five Legendary buddies, with the golden one in front. */
@Composable
private fun Hero() {
    Box(
        Modifier.fillMaxWidth().height(250.dp).clearAndSetSemantics {},
        contentAlignment = Alignment.BottomCenter
    ) {
        LightRays(ProGold, Modifier.fillMaxSize(), rays = 14)
        HeroBuddy("nebula", x = -118, height = 104, lean = -10f)
        HeroBuddy("blaze", x = 118, height = 104, lean = 10f)
        HeroBuddy("aqua_rex", x = -72, height = 146, lean = -5f)
        HeroBuddy("tsuru", x = 72, height = 146, lean = 5f)
        HeroBuddy("mizu_legend", x = 0, height = 200, lean = 0f)
    }
}

@Composable
private fun HeroBuddy(id: String, x: Int, height: Int, lean: Float) {
    CharacterCanvas(
        Buddies.byId(id), 1f,
        Modifier.offset(x = x.dp).height(height.dp).graphicsLayer { rotationZ = lean }
    )
}

@Composable
private fun Comparison() {
    GlassSurface(border = BorderStroke(1.dp, ProGold.copy(alpha = 0.4f))) {
        Column(
            Modifier.padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Row(Modifier.clearAndSetSemantics {}) {
                Box(Modifier.weight(1f))
                ColumnTitle("Free", MizuColors.Muted)
                ColumnTitle("Pro", ProGold)
            }
            CompareRow("Buddies to collect", free = "$FREE_BUDDY_COUNT", pro = "${Buddies.all.size}")
            CompareRow("Legendary streak rewards", free = null, pro = "${Buddies.legendary.size}")
            CompareRow("Fill themes", free = "Buddy", pro = "All 3")
            CompareRow("Reminders", free = "Basic", pro = "Custom")
            CompareRow("Discipline score", free = null, pro = "✓")
        }
    }
}

@Composable
private fun ColumnTitle(text: String, color: Color) {
    Text(
        text, modifier = Modifier.size(width = 72.dp, height = 22.dp), color = color, fontSize = 15.sp,
        fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
    )
}

/** [free] is null when the feature isn't included. */
@Composable
private fun CompareRow(feature: String, free: String?, pro: String) {
    val spokenPro = if (pro == "✓") "included" else pro
    Row(
        Modifier.clearAndSetSemantics {
            contentDescription = "$feature. Free: ${free ?: "not included"}. Pro: $spokenPro."
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(feature, color = MizuColors.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text(
            free ?: "–", color = MizuColors.Muted, fontSize = 15.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp).size(width = 68.dp, height = 24.dp)
        )
        Text(
            pro, color = ProGold, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp).size(width = 68.dp, height = 24.dp)
        )
    }
}

@Composable
private fun PlanRow(offer: ProOffer, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        selected = selected,
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
        shape = MizuShapes.Card,
        color = if (selected) Color(0xFF3A3048) else MizuColors.Card,
        border = if (selected) BorderStroke(2.dp, ProGradient) else BorderStroke(1.dp, MizuColors.Line)
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(horizontal = Space.l, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (selected) ProGold else MizuColors.Line),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        Icons.Filled.Check, contentDescription = null,
                        tint = MizuColors.AmberInk, modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    offer.plan.label, color = MizuColors.Text, fontSize = 18.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                Text(offer.plan.sub, color = MizuColors.Muted, fontSize = 14.sp)
            }
            Text(
                offer.price ?: "Price coming soon",
                color = if (offer.price != null) MizuColors.Text else MizuColors.Muted,
                fontSize = if (offer.price != null) 17.sp else 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
