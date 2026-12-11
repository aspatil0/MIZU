package com.devinetech.mizu.ui.screens

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import com.devinetech.mizu.R
import com.devinetech.mizu.billing.PurchaseResult
import com.devinetech.mizu.billing.RestoreResult
import com.devinetech.mizu.data.LIFETIME_PLAN
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.hasAccount
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.ui.MizuViewModel
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.CodeButton
import com.devinetech.mizu.ui.components.GoldTag
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.MizuLogo
import com.devinetech.mizu.ui.components.PerkList
import com.devinetech.mizu.ui.components.ProButton
import com.devinetech.mizu.ui.components.ProGold
import com.devinetech.mizu.ui.components.ProGradient
import com.devinetech.mizu.ui.components.ProTextBrush
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/** Full-screen list of packages. */
@Composable
fun Paywall(
    data: AppData, vm: MizuViewModel, onCode: () -> Unit, onClose: () -> Unit, onAccountNeeded: () -> Unit,
    onPromo: () -> Unit = {}
) {
    val activity = LocalActivity.current
    var message by remember { mutableStateOf<String?>(null) }
    var messageOk by remember { mutableStateOf(false) }
    val noBrowser = stringResource(R.string.pay_no_browser)
    val noPlay = stringResource(R.string.pay_play_unavailable)
    val pending = stringResource(R.string.pay_pending)
    val thanks = stringResource(R.string.pay_thanks)
    val restored = stringResource(R.string.pay_restored)
    val nothing = stringResource(R.string.pay_restore_nothing)
    val price by vm.lifetimePrice.collectAsState()
    if (!vm.usesCodes) LaunchedEffect(Unit) { vm.loadLifetimePrice() }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        PaywallContent(
            current = data.premium,
            usesCodes = vm.usesCodes,
            isKid = data.profile?.isKid == true,
            message = message,
            messageOk = messageOk,
            price = price,
            onBuy = { plan ->
                if (!data.hasAccount) onAccountNeeded()
                else if (activity != null) vm.purchase(activity, plan) { result ->
                    messageOk = result == PurchaseResult.SUCCESS || result == PurchaseResult.PENDING
                    message = when (result) {
                        PurchaseResult.UNAVAILABLE -> if (vm.usesCodes) noBrowser else noPlay
                        PurchaseResult.PENDING -> pending
                        PurchaseResult.SUCCESS -> thanks
                        else -> null
                    }
                    // Bought: "Welcome, Legend." takes over from here.
                    if (result == PurchaseResult.SUCCESS) onClose()
                }
            },
            onPromo = onPromo,
            onRestore = {
                vm.restorePurchases { result ->
                    messageOk = result != RestoreResult.UNAVAILABLE
                    message = when (result) {
                        RestoreResult.RESTORED -> restored
                        RestoreResult.NOTHING -> nothing
                        RestoreResult.UNAVAILABLE -> noPlay
                    }
                }
            },
            onCode = onCode,
            onClose = onClose
        )
    }
}

@Composable
internal fun PaywallContent(
    current: Premium,
    usesCodes: Boolean,
    isKid: Boolean,
    message: String?,
    onBuy: (Premium) -> Unit,
    onCode: () -> Unit,
    onClose: () -> Unit,
    messageOk: Boolean = false,
    /** Google Play's own formatted price, or null while it's unknown: then none is shown. */
    price: String? = null,
    onRestore: () -> Unit = {},
    onPromo: () -> Unit = {}
) {
    // With Google Play there's one product, the lifetime purchase: everything, for good.
    val plans = if (usesCodes) Premium.entries.filter { it != Premium.NONE } else listOf(LIFETIME_PLAN)
    val canUpgrade = current != Premium.LEGEND
    var selected by rememberSaveable {
        mutableStateOf(plans.firstOrNull { it > current && it >= Premium.PRO } ?: Premium.LEGEND)
    }
    val haptics = rememberHaptics()

    Box(Modifier.fillMaxSize().mizuBackdrop()) {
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
                    "Mizu Premium",
                    modifier = Modifier.semantics { heading() },
                    style = TextStyle(brush = ProTextBrush),
                    fontSize = 38.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.pay_sub),
                    color = MizuColors.Text, fontSize = 17.sp, textAlign = TextAlign.Center
                )
            }

            if (usesCodes) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                    plans.forEach { plan ->
                        PlanCard(plan, current, selected = canUpgrade && plan == selected) {
                            haptics.tick()
                            selected = plan
                        }
                    }
                }
            } else {
                LifetimeCard(current)
            }

            if (isKid) {
                Text(
                    stringResource(R.string.pay_parent),
                    color = MizuColors.AmberText, fontSize = 15.sp, textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }
            if (canUpgrade) {
                ProButton(
                    if (!usesCodes && price != null) stringResource(R.string.pay_get_price, price) else stringResource(R.string.pay_get),
                    onClick = {
                        haptics.confirm()
                        onBuy(if (usesCodes) selected else LIFETIME_PLAN)
                    }
                )
                if (!usesCodes) {
                    Text(
                        stringResource(R.string.pay_once),
                        color = MizuColors.Text, fontSize = 15.sp, textAlign = TextAlign.Center
                    )
                }
                if (usesCodes) {
                    Text(
                        stringResource(R.string.pay_contact),
                        color = MizuColors.Text, fontSize = 15.sp, textAlign = TextAlign.Center
                    )
                    CodeButton(onCode)
                }
            }
            if (!usesCodes) {
                TextButton(onClick = onRestore, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.pay_restore), color = MizuColors.Link, fontSize = 16.sp)
                }
                TextButton(onClick = onPromo, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.promo_link), color = MizuColors.Link, fontSize = 16.sp)
                }
            }
            if (message != null) {
                Text(
                    message,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = if (messageOk) MizuColors.Text else MizuColors.Red, fontSize = 15.sp, textAlign = TextAlign.Center
                )
            }
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.not_now), color = MizuColors.Muted, fontSize = 16.sp)
            }
            Text(
                stringResource(R.string.pay_keep),
                color = MizuColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center
            )
        }

        IconButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.TopEnd).systemBarsPadding().padding(Space.s)
        ) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.guide_close), tint = MizuColors.Text)
        }
    }
}

/** Google Play's one product: every package, bought once. */
@Composable
private fun LifetimeCard(current: Premium) {
    val owned = current >= LIFETIME_PLAN
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MizuShapes.Card,
        color = MizuColors.CardHi,
        border = BorderStroke(2.5.dp, ProGradient)
    ) {
        Row(
            Modifier.padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            CharacterCanvas(Buddies.byId(LIFETIME_PLAN.mascot), 1f, Modifier.height(76.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(
                        stringResource(R.string.pay_lifetime), color = MizuColors.Text, fontSize = 21.sp,
                        fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                    )
                    if (owned) GoldTag(stringResource(R.string.premium_your))
                }
                PerkList(com.devinetech.mizu.ui.components.premiumPerks())
            }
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
        MizuLogo(Modifier.padding(bottom = 6.dp).size(176.dp).border(4.dp, ProGold, CircleShape))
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
private fun PlanCard(plan: Premium, current: Premium, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        selected = selected,
        enabled = plan > current,
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
        shape = MizuShapes.Card,
        color = if (selected) MizuColors.CardHi else MizuColors.Card,
        border = if (selected) BorderStroke(2.5.dp, ProGradient) else BorderStroke(1.dp, MizuColors.Line)
    ) {
        Row(
            Modifier.padding(Space.l),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            CharacterCanvas(Buddies.byId(plan.mascot), 1f, Modifier.height(76.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    Text(
                        plan.label, color = MizuColors.Text, fontSize = 21.sp,
                        fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                    )
                    when {
                        plan == current -> GoldTag(stringResource(R.string.premium_your))
                        plan < current -> GoldTag(stringResource(R.string.pay_included))
                    }
                }
                PerkList(plan)
            }
        }
    }
}
