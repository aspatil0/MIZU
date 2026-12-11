package com.devinetech.mizu.ui.mori

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.FULL_GOAL_DAYS
import com.devinetech.mizu.data.MORI_NAME_MAX
import com.devinetech.mizu.data.MoriForest
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriPlot
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.SPOT_ORDER
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.allMori
import com.devinetech.mizu.data.coinState
import com.devinetech.mizu.data.plotMoment
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.treesMoment
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import java.time.LocalDate

// ---------- The Grove shop ----------

/** What the shop can do. Coins only come from trees, so nothing here costs money. */
class MoriShopActions(
    val onBuyLand: (MoriLand) -> Unit = {},
    val onCoins: () -> Unit = {},
    val onBuyTree: (MoriSpecies) -> Unit = {},
    val onUseTree: (MoriSpecies) -> Unit = {},
    val onBack: () -> Unit = {},
    /** A Premium land or tree tapped without Premium: the paywall. */
    val onPremium: () -> Unit = {}
)

private sealed interface Pending {
    data class Land(val land: MoriLand) : Pending
    data class Tree(val species: MoriSpecies) : Pending
}

/**
 * The Grove shop: new land (each its own palette) and new trees for the next seeds, paid for with
 * coins from full trees. Every purchase is confirmed first.
 */
@Composable
fun MoriShopScreen(data: AppData, actions: MoriShopActions) {
    val forest = remember(data) { data.forest() }
    val balance = remember(data, forest) { data.coinState(forest = forest).balance }
    val premium = data.premium.allMori
    var pendingLand by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingTree by rememberSaveable { mutableStateOf<String?>(null) }
    val pending: Pending? = MoriLand.byId(pendingLand)?.let { Pending.Land(it) } ?: MoriSpecies.byId(pendingTree)?.let { Pending.Tree(it) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader(stringResource(R.string.mori_shop), actions.onBack) { CoinChip(balance, onClick = actions.onCoins) }
        Text(stringResource(R.string.mori_shop_note, com.devinetech.mizu.data.GOAL_COINS, com.devinetech.mizu.data.TREE_COINS), color = MizuColors.Muted, fontSize = 14.sp)

        SectionLabel(stringResource(R.string.mori_shop_land), Modifier.padding(top = 8.dp).semantics { heading() })
        Text(stringResource(R.string.mori_land_hint), color = MizuColors.Muted, fontSize = 14.sp)
        MoriLand.entries.filter { it != MoriLand.HOME }.forEach { land ->
            ShopRow(
                title = stringResource(land.nameRes),
                sub = stringResource(landSub(land)),
                art = { LandPreview(land, Modifier.size(76.dp)) },
                action = {
                    when {
                        forest.owns(land) -> Owned(stringResource(R.string.mori_owned))
                        !premium -> PremiumButton(actions.onPremium)
                        else -> PriceButton(land.price, balance >= land.price, balance) { pendingLand = land.id }
                    }
                }
            )
        }

        SectionLabel(stringResource(R.string.mori_shop_trees), Modifier.padding(top = 8.dp).semantics { heading() })
        Text(stringResource(R.string.mori_tree_hint), color = MizuColors.Muted, fontSize = 14.sp)
        MoriSpecies.entries.forEach { species ->
            ShopRow(
                title = stringResource(species.nameRes),
                sub = if (species.price == 0) stringResource(R.string.mori_free) else pluralStringResource(R.plurals.mori_coins, species.price, species.price),
                art = { TreeIcon(species, Modifier.size(56.dp, 76.dp)) },
                action = {
                    when {
                        forest.species == species -> Owned(stringResource(R.string.mori_in_use))
                        forest.owns(species) -> OutlinedButton(
                            onClick = { actions.onUseTree(species) }, shape = MizuShapes.Pill,
                            border = BorderStroke(1.dp, MizuColors.Line), modifier = Modifier.heightIn(min = 44.dp)
                        ) { Text(stringResource(R.string.mori_use), color = MizuColors.Text, fontSize = 15.sp) }
                        !premium -> PremiumButton(actions.onPremium)
                        else -> PriceButton(species.price, balance >= species.price, balance) { pendingTree = species.id }
                    }
                }
            )
        }
        Spacer(Modifier.heightIn(min = 24.dp))
    }

    pending?.let { p ->
        val name = stringResource(if (p is Pending.Land) p.land.nameRes else (p as Pending.Tree).species.nameRes)
        val price = if (p is Pending.Land) p.land.price else (p as Pending.Tree).species.price
        val close = {
            pendingLand = null
            pendingTree = null
        }
        AlertDialog(
            onDismissRequest = close,
            containerColor = MizuColors.Sheet,
            title = { Text(stringResource(R.string.mori_buy_title, name)) },
            text = { Text(pluralStringResource(R.plurals.mori_buy_text, price, price, balance - price)) },
            confirmButton = {
                TextButton(onClick = {
                    when (p) {
                        is Pending.Land -> actions.onBuyLand(p.land)
                        is Pending.Tree -> actions.onBuyTree(p.species)
                    }
                    close()
                }) { Text(stringResource(R.string.mori_buy), color = MizuColors.Link, fontWeight = FontWeight.Medium) }
            },
            dismissButton = { TextButton(onClick = close) { Text(stringResource(R.string.mori_not_now), color = MizuColors.Link) } }
        )
    }
}

private fun landSub(land: MoriLand): Int = when (land) {
    MoriLand.HOME -> R.string.mori_land_home_sub
    MoriLand.RIVER -> R.string.mori_land_river_sub
    MoriLand.VALLEY -> R.string.mori_land_valley_sub
    MoriLand.GARDEN -> R.string.mori_land_garden_sub
    MoriLand.OASIS -> R.string.mori_land_oasis_sub
    MoriLand.SNOW -> R.string.mori_land_snow_sub
}

@Composable
private fun ShopRow(title: String, sub: String, art: @Composable () -> Unit, action: @Composable () -> Unit) {
    GlassSurface {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            art()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(title, color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(sub, color = MizuColors.Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            action()
        }
    }
}

@Composable
private fun Owned(text: String) {
    Text(text, color = MizuColors.Success, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 8.dp))
}

/** A Premium land or tree, without Premium: a small "Premium" button that opens the paywall. */
@Composable
private fun PremiumButton(onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, shape = MizuShapes.Pill,
        border = BorderStroke(1.dp, MizuColors.Line), modifier = Modifier.heightIn(min = 44.dp)
    ) { Text(stringResource(R.string.premium_label), color = MizuColors.AmberText, fontSize = 15.sp, fontWeight = FontWeight.Medium) }
}

/** "10 coins" to buy, or how many more are needed. */
@Composable
private fun PriceButton(price: Int, enabled: Boolean, balance: Int, onClick: () -> Unit) {
    if (enabled) {
        Button(
            onClick = onClick, shape = MizuShapes.Pill, modifier = Modifier.heightIn(min = 44.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
        ) {
            Coin(Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(price.toString(), fontSize = 15.sp)
        }
    } else {
        val more = (price - balance).coerceAtLeast(1)
        val label = pluralStringResource(R.plurals.mori_need_more, more, more)
        Row(
            Modifier.padding(horizontal = 8.dp).clearAndSetSemantics { contentDescription = label },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Coin(Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(price.toString(), color = MizuColors.Muted, fontSize = 15.sp)
        }
    }
}

/** A sample of [land]: a few grown trees on it, with its stream. */
@Composable
private fun LandPreview(land: MoriLand, modifier: Modifier) {
    val plot = remember(land) { samplePlot(land) }
    MoriScene(plot, thirsty = false, level = 0.8f, description = "", modifier = modifier, interactive = false, live = false)
}

/** A land with [trees] full trees, for previews. Nothing about it is saved. */
internal fun samplePlot(land: MoriLand, trees: Int = 14, species: (Int) -> MoriSpecies = { signature(land) }): MoriPlot {
    val day = LocalDate.of(2026, 1, 1)
    return MoriPlot(land, null, (0 until trees).map { i ->
        MoriPlant("sample$i", species(i), SPOT_ORDER[i], day, 1, FULL_GOAL_DAYS, day)
    })
}

/** The tree each land's preview shows. */
private fun signature(land: MoriLand): MoriSpecies = when (land) {
    MoriLand.HOME -> MoriSpecies.NEEM
    MoriLand.RIVER -> MoriSpecies.BANYAN
    MoriLand.VALLEY, MoriLand.SNOW -> MoriSpecies.PINE
    MoriLand.GARDEN -> MoriSpecies.SAKURA
    MoriLand.OASIS -> MoriSpecies.BAMBOO
}

/** One full tree of [species], on its own. Decorative: its name is next to it. */
@Composable
private fun TreeIcon(species: MoriSpecies, modifier: Modifier) {
    val night = MizuColors.isDark
    val painter = remember(night) { MoriPainter(MoriLand.HOME, night) }
    val plant = remember(species) { MoriPlant("icon_${species.id}", species, 0, LocalDate.of(2026, 1, 1), 1, FULL_GOAL_DAYS, null) }
    Canvas(modifier.clearAndSetSemantics {}) { with(painter) { drawTreeIcon(plant) } }
}

// ---------- Naming a land ----------

/**
 * Names a land. A full page, because a text box in a dialog never settles in the tests. Up to
 * [MORI_NAME_MAX] characters; an empty name goes back to the land's own name.
 */
@Composable
fun MoriNameScreen(data: AppData, land: MoriLand, onSave: (String) -> Unit, onBack: () -> Unit) {
    val forest = remember(data) { data.forest() }
    val plot = forest.plot(land) ?: forest.plots.first()
    val landName = stringResource(plot.land.nameRes)
    var name by rememberSaveable(plot.land) { mutableStateOf(plot.name ?: "") }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ScreenHeader(stringResource(R.string.mori_name_title), onBack)
        MoriScene(
            plot, forest.thirsty, data.todayLog()?.waterProgress ?: 0f, description = "",
            modifier = Modifier.fillMaxWidth().aspectRatio(1.6f).clearAndSetSemantics {}, interactive = false, live = false
        )
        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= MORI_NAME_MAX) name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.mori_name_label)) },
            placeholder = { Text(landName) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            shape = MizuShapes.Control,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MizuColors.Accent, unfocusedBorderColor = MizuColors.Line,
                focusedContainerColor = MizuColors.Card, unfocusedContainerColor = MizuColors.Card,
                focusedLabelColor = MizuColors.Link, unfocusedLabelColor = MizuColors.Muted, cursorColor = MizuColors.Accent
            )
        )
        Text(stringResource(R.string.mori_name_hint, MORI_NAME_MAX, landName), color = MizuColors.Muted, fontSize = 14.sp)
        Button(
            onClick = {
                onSave(name)
                onBack()
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
        ) { Text(stringResource(R.string.mori_save), fontSize = 16.sp) }
    }
}

// ---------- Milestones ----------

/** What a milestone shows: its plot, title and line. */
internal class MomentShown(val plot: MoriPlot, val title: String, val text: String)

@Composable
private fun momentShown(forest: MoriForest, moment: String): MomentShown {
    val land = MoriLand.entries.firstOrNull { plotMoment(it) == moment }
    if (land != null) {
        val plot = forest.plot(land) ?: forest.plots.first()
        val name = plot.name ?: stringResource(land.nameRes)
        return MomentShown(plot, stringResource(R.string.mori_moment_plot, name), stringResource(R.string.mori_moment_plot_text))
    }
    val n = moment.removePrefix("trees_").toIntOrNull() ?: 1
    val plot = forest.homePlot
    return if (moment == treesMoment(1)) MomentShown(plot, stringResource(R.string.mori_moment_first), stringResource(R.string.mori_moment_first_text))
    else MomentShown(plot, stringResource(R.string.mori_moment_trees, n), stringResource(R.string.mori_moment_trees_text))
}

/**
 * A milestone (the 1st, 10th, 50th or 100th tree, or a plot completed): a calm full-screen moment
 * while the camera slowly circles the plot. One light tap, and it's skippable.
 */
@Composable
fun MoriMoment(data: AppData, moment: String, onDone: () -> Unit) {
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        MoriMomentContent(data, moment, onDone)
    }
}

/** The moment without its window (the screenshot tests draw this). */
@Composable
fun MoriMomentContent(data: AppData, moment: String, onDone: () -> Unit) {
    val forest = remember(data) { data.forest() }
    val shown = momentShown(forest, moment)
    val view = LocalView.current
    LaunchedEffect(moment) { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    Surface(Modifier.fillMaxSize(), color = MizuColors.Bg, contentColor = MizuColors.Text) {
        Column(
            Modifier
                .fillMaxSize()
                .mizuBackdrop()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
        ) {
            Text(
                shown.title, color = MizuColors.Text, fontSize = 28.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                }
            )
            MoriScene(
                shown.plot, thirsty = false, level = data.todayLog()?.waterProgress ?: 0f, description = "",
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clearAndSetSemantics {},
                interactive = false, orbit = true
            )
            Text(shown.text, color = MizuColors.Muted, fontSize = 16.sp, textAlign = TextAlign.Center)
            Box(Modifier.heightIn(min = 8.dp))
            Button(
                onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
            ) { Text(stringResource(R.string.mori_moment_done), fontSize = 16.sp) }
        }
    }
}

// ---------- "A tree grew" ----------

/** The small note when coins come in: "+1 coin · Goal reached". */
@Composable
fun CoinToast(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        shape = MizuShapes.Pill, color = MizuColors.Sheet, contentColor = MizuColors.Text
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Coin(Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, fontSize = 15.sp, color = MizuColors.Text)
        }
    }
}
