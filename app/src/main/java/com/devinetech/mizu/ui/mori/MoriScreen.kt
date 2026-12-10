package com.devinetech.mizu.ui.mori

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.text.TextPaint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.FULL_GOAL_DAYS
import com.devinetech.mizu.data.MoriForest
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriPlant
import com.devinetech.mizu.data.MoriPlot
import com.devinetech.mizu.data.PLOT_SPOTS
import com.devinetech.mizu.data.STORE_LINK
import com.devinetech.mizu.data.forest
import com.devinetech.mizu.data.coinState
import androidx.compose.ui.semantics.onClick
import com.devinetech.mizu.data.isDayDone
import com.devinetech.mizu.data.moriShareLine
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.badges.BadgeShare
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.focus.CALM_MS
import com.devinetech.mizu.ui.focus.LineIcon
import com.devinetech.mizu.ui.focus.calmEnter
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Mori (森), Pro's fifth tab: the forest grown from goal days. The plot is a diorama to turn, zoom
 * and tap; below it, a card for each plot (swipe between them), the Grove shop and sharing. The
 * rules are all in data/Mori.kt: this only shows them.
 */

/** What Mori's buttons do. */
class MoriActions(
    val onShop: () -> Unit = {},
    /** The coin chip: the coin history. */
    val onCoins: () -> Unit = {},
    val onName: (MoriLand) -> Unit = {},
    val onSeedPlot: (MoriLand) -> Unit = {}
)

@Composable
fun MoriScreen(data: AppData, actions: MoriActions = MoriActions(), startPlot: MoriLand? = null, startPlant: String? = null) {
    val forest = remember(data) { data.forest() }
    val coins = remember(data, forest) { data.coinState(forest = forest) }
    val plots = forest.plots
    val first = plots.indexOfFirst { it.land == (startPlot ?: forest.seedPlot) }.coerceAtLeast(0)
    val pager = rememberPagerState(first) { plots.size }
    val plot = plots[pager.currentPage.coerceIn(0, plots.lastIndex)]
    var openPlant by rememberSaveable { mutableStateOf(startPlant) }
    // Another plot: the open plant's card closes.
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.drop(1).collect { openPlant = null } }
    val level = data.todayLog()?.waterProgress ?: 0f
    val today = data.today()
    // Trees that became full today pulse gold when Mori opens.
    val glowIds = remember(forest, today) {
        if (!data.isDayDone(today)) emptySet() else forest.plants.filter { it.fullOn == today }.map { it.id }.toSet()
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shareLine = moriShareLine(forest.trees, data.streak().days).text()
    val plotName = plot.name ?: stringResource(plot.land.nameRes)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pluralStringResource(R.plurals.mori_header, forest.trees, forest.trees),
                modifier = Modifier.weight(1f).semantics { heading() },
                color = MizuColors.Text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold
            )
            CoinChip(coins.balance, onClick = actions.onCoins)
        }
        // "7 growing · 2 seeds waiting", leaving out whatever is 0 (a fully grown plot says nothing here).
        val sub = listOfNotNull(
            if (forest.growing > 0) stringResource(R.string.mori_growing, forest.growing) else null,
            if (forest.waiting > 0) pluralStringResource(R.plurals.mori_waiting, forest.waiting, forest.waiting) else null
        ).joinToString(" · ")
        if (sub.isNotEmpty()) Text(sub, color = MizuColors.Muted, fontSize = 15.sp)

        Box(Modifier.fillMaxWidth().aspectRatio(1f / 0.95f)) {
            MoriScene(
                plot, forest.thirsty, level,
                description = stringResource(R.string.mori_scene_desc, plotName, plot.trees, plot.growing),
                modifier = Modifier.fillMaxSize(),
                glowIds = glowIds,
                turnLeftLabel = stringResource(R.string.mori_turn_left),
                turnRightLabel = stringResource(R.string.mori_turn_right),
                onPlant = { openPlant = it.id }
            )
            val shown = plot.plants.firstOrNull { it.id == openPlant }
            // AnimatedContent keeps the last plant on screen while its card fades out.
            AnimatedContent(
                targetState = shown,
                transitionSpec = { fadeIn(tween(CALM_MS)) togetherWith fadeOut(tween(CALM_MS)) },
                contentKey = { it?.id },
                modifier = Modifier.align(Alignment.BottomCenter),
                label = "plantCard"
            ) { p -> if (p != null) PlantCard(p, forest.thirsty, onClose = { openPlant = null }) }
        }

        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), pageSpacing = 12.dp) { page ->
            PlotCard(plots[page], forest, actions)
        }
        if (plots.size > 1) PlotDots(pager.currentPage, plots.size) { i -> scope.launch { pager.animateScrollToPage(i) } }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = actions.onShop, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = MizuShapes.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
            ) {
                Icon(painterResource(R.drawable.sym_shop), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.mori_shop_button), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val intent = runCatching {
                            withContext(Dispatchers.IO) {
                                val card = MoriCard.render(context, plot, level, plotName, shareLine)
                                BadgeShare.prepare(context, card, "$shareLine\n$STORE_LINK", "mizu-forest")
                            }
                        }.getOrNull()
                        if (intent != null) runCatching { context.startActivity(intent) }
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = MizuShapes.Pill,
                border = BorderStroke(1.dp, MizuColors.Line)
            ) {
                Icon(painterResource(R.drawable.sym_share), contentDescription = null, tint = MizuColors.Text, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.mori_share), color = MizuColors.Text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (forest.waiting > 0) Notice(
            stringResource(R.string.mori_full_title),
            pluralStringResource(R.plurals.mori_full_text, forest.waiting, forest.waiting)
        )
        if (forest.thirsty && forest.growing > 0) Notice(stringResource(R.string.mori_thirsty_title), stringResource(R.string.mori_thirsty_text))
        MizuCard(Modifier.calmEnter(1).semantics(mergeDescendants = true) {}) {
            SectionLabel(stringResource(R.string.mori_how_title))
            Text(stringResource(R.string.mori_how_1, FULL_GOAL_DAYS), color = MizuColors.Text, fontSize = 15.sp)
            Text(stringResource(R.string.mori_how_2), color = MizuColors.Text, fontSize = 15.sp)
            Text(stringResource(R.string.mori_how_3), color = MizuColors.Muted, fontSize = 14.sp)
        }
    }
}

/** The coins: a small gold coin and the number, which rolls up as coins come in. Tap for the history. */
@Composable
fun CoinChip(coins: Int, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, compact: Boolean = false) {
    val label = pluralStringResource(R.plurals.mori_coins, coins, coins)
    val history = stringResource(R.string.coins_open_history)
    Row(
        modifier
            .clip(MizuShapes.Pill)
            .background(MizuColors.Card)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = history, onClick = onClick) else Modifier)
            .heightIn(min = 40.dp)
            .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = 6.dp)
            .clearAndSetSemantics {
                contentDescription = label
                if (onClick != null) role = Role.Button
                if (onClick != null) this.onClick(history) { onClick(); true }
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Coin(Modifier.size(if (compact) 16.dp else 18.dp))
        Spacer(Modifier.width(if (compact) 4.dp else 6.dp))
        com.devinetech.mizu.ui.components.RollingNumber(coins, MizuColors.Text, if (compact) 15.sp else 16.sp, fontWeight = FontWeight.Medium)
    }
}

/** A flat gold coin with a thin inner ring. Decorative. */
@Composable
fun Coin(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2
        drawCircle(Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFE2A93B)), Offset(0f, 0f), Offset(size.width, size.height)), r)
        drawCircle(Color(0xFFB9831F), r * 0.66f, style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.12f))
    }
}

/** One plot's card: its name, how full it is, and whether new seeds grow there. */
@Composable
private fun PlotCard(plot: MoriPlot, forest: MoriForest, actions: MoriActions) {
    val name = plot.name ?: stringResource(plot.land.nameRes)
    GlassSurface {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name, color = MizuColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f).semantics { heading() }, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = { actions.onName(plot.land) }) {
                    LineIcon(R.drawable.sym_edit, label = stringResource(R.string.mori_rename, name))
                }
            }
            Text(
                stringResource(R.string.mori_plot_planted, plot.plants.size, PLOT_SPOTS) + " · " +
                    pluralStringResource(R.plurals.mori_trees, plot.trees, plot.trees),
                color = MizuColors.Muted, fontSize = 14.sp
            )
            if (forest.seedPlot == plot.land) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 40.dp)) {
                    LineIcon(R.drawable.sym_check, tint = MizuColors.Success)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.mori_seeds_here), color = MizuColors.Success, fontSize = 15.sp)
                }
            } else {
                OutlinedButton(
                    onClick = { actions.onSeedPlot(plot.land) }, shape = MizuShapes.Pill,
                    border = BorderStroke(1.dp, MizuColors.Line), modifier = Modifier.heightIn(min = 44.dp)
                ) { Text(stringResource(R.string.mori_plant_here), color = MizuColors.Text, fontSize = 15.sp) }
            }
        }
    }
}

@Composable
private fun PlotDots(current: Int, count: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        repeat(count) { i ->
            val on by animateColorAsState(if (current == i) MizuColors.Text else MizuColors.Track, tween(CALM_MS), label = "plotDot")
            val label = stringResource(R.string.mori_plot_of, i + 1, count)
            Box(
                Modifier
                    .size(24.dp)
                    .semantics {
                        contentDescription = label
                        selected = current == i
                        role = Role.Tab
                    }
                    .clickable { onPick(i) },
                contentAlignment = Alignment.Center
            ) { Box(Modifier.size(7.dp).clip(CircleShape).background(on)) }
        }
    }
}

/** A tapped plant: its species and stage, when it was planted and when it'll be full. */
@Composable
private fun PlantCard(p: MoriPlant, thirsty: Boolean, onClose: () -> Unit) {
    Surface(
        modifier = Modifier.padding(10.dp).fillMaxWidth(), shape = MizuShapes.Card,
        color = MizuColors.Sheet, contentColor = MizuColors.Text
    ) {
        Row(Modifier.padding(start = 16.dp, top = 10.dp, bottom = 12.dp, end = 4.dp)) {
            Column(Modifier.weight(1f).padding(top = 4.dp).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.mori_plant_title, stringResource(p.species.nameRes), stringResource(p.stage.nameRes)),
                    fontSize = 17.sp, fontWeight = FontWeight.Medium, color = MizuColors.Text
                )
                val planted = if (p.goalDaysGrown <= 1) stringResource(R.string.mori_planted_latest)
                else pluralStringResource(R.plurals.mori_planted_ago, p.goalDaysGrown, p.goalDaysGrown)
                Text(planted, fontSize = 14.sp, color = MizuColors.Muted)
                val full = p.fullOn
                Text(
                    if (full != null) stringResource(R.string.mori_full_since, full.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())))
                    else pluralStringResource(R.plurals.mori_full_in, p.toFull, p.toFull),
                    fontSize = 14.sp, color = MizuColors.Text
                )
                if (thirsty && !p.isFull) Text(stringResource(R.string.mori_plant_thirsty), fontSize = 14.sp, color = MizuColors.Muted)
            }
            IconButton(onClick = onClose) { LineIcon(R.drawable.sym_close, label = stringResource(R.string.mori_close)) }
        }
    }
}

@Composable
private fun Notice(title: String, text: String) {
    MizuCard(Modifier.semantics(mergeDescendants = true) {}) {
        Text(title, color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(text, color = MizuColors.Muted, fontSize = 14.sp)
    }
}

/** Today's small Mori card: the plot's thumbnail and "3 trees · 7 growing · 2 coins". Opens Mori. */
@Composable
fun MoriPreviewCard(data: AppData, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val forest = remember(data) { data.forest() }
    val balance = remember(data, forest) { data.coinState(forest = forest).balance }
    val plot = forest.plot(forest.seedPlot) ?: forest.plots.first()
    val line = listOf(
        pluralStringResource(R.plurals.mori_trees, forest.trees, forest.trees),
        stringResource(R.string.mori_growing, forest.growing),
        pluralStringResource(R.plurals.mori_coins, balance, balance)
    ).joinToString(" · ")
    val title = stringResource(R.string.mori_preview_title)
    GlassSurface(modifier, onClick = onOpen) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .clearAndSetSemantics {
                    contentDescription = "$title. $line"
                    role = Role.Button
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            MoriScene(
                plot, forest.thirsty, data.todayLog()?.waterProgress ?: 0f, description = "",
                modifier = Modifier.size(84.dp), interactive = false, live = false
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel(title)
                Text(line, color = MizuColors.Text, fontSize = 15.sp)
            }
            LineIcon(R.drawable.sym_chevron, tint = MizuColors.Muted)
        }
    }
}

/**
 * The 1080 × 1350 picture people share: the plot on the light sky, "37 trees grown with Mizu ·
 * 42-day streak", the plot's name and "Mizu". Nothing about the body or water totals.
 */
object MoriCard {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    fun render(context: Context, plot: MoriPlot, level: Float, plotName: String, line: String): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val sky = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, HEIGHT.toFloat(), intArrayOf(0xFF8EC5FF.toInt(), 0xFFC9DEFF.toInt(), 0xFFF6D8EC.toInt()), null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), sky)
        val picture = moriPicture(plot, level, 1000, 960).asAndroidBitmap()
        canvas.drawBitmap(picture, (WIDTH - 1000) / 2f, 170f, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        val font = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
        fun text(size: Float, colour: Int, weight: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = size
            color = colour
            textAlign = Paint.Align.CENTER
            runCatching { fontVariationSettings = "'wght' $weight" }
        }
        canvas.drawText(plotName, WIDTH / 2f, 130f, text(44f, 0xFF2E4C76.toInt(), 400))
        val big = text(54f, 0xFF0D2340.toInt(), 500)
        // A long line in another language wraps onto two.
        if (big.measureText(line) <= WIDTH - 120f) canvas.drawText(line, WIDTH / 2f, 1200f, big)
        else {
            val cut = line.lastIndexOf(" · ").takeIf { it > 0 } ?: (line.length / 2)
            canvas.drawText(line.substring(0, cut).trim(), WIDTH / 2f, 1170f, big)
            canvas.drawText(line.substring(cut).removePrefix(" · ").trim(), WIDTH / 2f, 1236f, big)
        }
        canvas.drawText(context.getString(R.string.focus_card_footer), WIDTH / 2f, HEIGHT - 50f, text(38f, 0xFF163F94.toInt(), 500))
        return bitmap
    }
}
