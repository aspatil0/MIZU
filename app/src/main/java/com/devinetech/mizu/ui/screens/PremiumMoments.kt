package com.devinetech.mizu.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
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
import com.devinetech.mizu.data.DropLegend
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.MizuLogo
import com.devinetech.mizu.ui.components.PerkList
import com.devinetech.mizu.ui.components.ProGold
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.components.premiumPerks
import com.devinetech.mizu.ui.drops.LegendDrop
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

/*
 * Premium's two moments: "Welcome, Legend." once a lifetime purchase (or a promo code redeemed in
 * the Play Store) unlocks it here, and the calm "Hayate is waiting" card when a free user has all
 * 20 free legends. Both are skippable with one tap.
 */

/** "Welcome, Legend.": Premium just unlocked. Shown before any other celebration. */
@Composable
fun PremiumWelcome(onDone: () -> Unit) {
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        PremiumWelcomeContent(onDone)
    }
}

/** The welcome without its window (the screenshot tests draw this). */
@Composable
fun PremiumWelcomeContent(onDone: () -> Unit) {
    val view = LocalView.current
    LaunchedEffect(Unit) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    Surface(Modifier.fillMaxSize(), color = MizuColors.Bg, contentColor = MizuColors.Text) {
        Box(Modifier.fillMaxSize().mizuBackdrop()) {
            LightRays(ProGold, Modifier.fillMaxSize(), rays = 14)
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
            ) {
                MizuLogo(Modifier.size(150.dp).border(4.dp, ProGold, CircleShape))
                Text(
                    stringResource(R.string.welcome_legend), color = MizuColors.Text, fontSize = 32.sp,
                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                    modifier = Modifier.semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    }
                )
                Text(stringResource(R.string.welcome_legend_text), color = MizuColors.Muted, fontSize = 16.sp, textAlign = TextAlign.Center)
                PerkList(premiumPerks(), Modifier.fillMaxWidth())
                Button(
                    onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                    colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
                ) { Text(stringResource(R.string.welcome_legend_done), fontSize = 16.sp) }
            }
        }
    }
}

/**
 * "Hayate is waiting." A free user has all 20 free legends: the next one, veiled, with Google Play's
 * price if it's known (never a made-up one), and "Not now". At most once a day (Drops.kt).
 */
@Composable
fun LegendsWaitingCard(legend: DropLegend, price: String?, onUnlock: () -> Unit, onNotNow: () -> Unit) {
    Dialog(onDismissRequest = onNotNow) { LegendsWaitingContent(legend, price, onUnlock, onNotNow) }
}

@Composable
fun LegendsWaitingContent(legend: DropLegend, price: String?, onUnlock: () -> Unit, onNotNow: () -> Unit) {
    Surface(shape = MizuShapes.Card, color = MizuColors.Sheet, contentColor = MizuColors.Text) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDrop(legend, 0f, description = null, modifier = Modifier.width(110.dp), hidden = true, live = false, small = true)
            Text(
                stringResource(R.string.legends_waiting_title, legend.name), fontSize = 22.sp, fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }
            )
            Text(
                if (price != null) stringResource(R.string.legends_waiting_text_price, price) else stringResource(R.string.legends_waiting_text),
                color = MizuColors.Muted, fontSize = 16.sp, textAlign = TextAlign.Center
            )
            Button(
                onClick = onUnlock, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
            ) { Text(stringResource(R.string.premium_see), fontSize = 16.sp) }
            TextButton(onClick = onNotNow, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.not_now), color = MizuColors.Link, fontSize = 16.sp)
            }
        }
    }
}

/** Hayate, the first legend after the free 20: for previews. */
internal val FirstPremiumLegend: DropLegend get() = DropLegends.all[20]
