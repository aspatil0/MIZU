package com.devinetech.mizu.ui.drops

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.text.TextPaint
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.res.ResourcesCompat
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.DropLegend
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.DropRarity
import com.devinetech.mizu.data.DropState
import com.devinetech.mizu.data.MAX_STARS
import com.devinetech.mizu.data.describe
import com.devinetech.mizu.data.isNewDrop
import com.devinetech.mizu.data.shareText
import com.devinetech.mizu.data.unlockDay
import com.devinetech.mizu.ui.badges.BadgeShare
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.focus.CrewFilter
import com.devinetech.mizu.ui.focus.ThinProgress
import com.devinetech.mizu.ui.focus.readableSignature
import com.devinetech.mizu.ui.focus.rememberReduceMotion
import com.devinetech.mizu.ui.focus.rememberTilt
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Crew > Avatars: the 60 Drop Legends, grouped by rarity. Unlocked ones are their full drop, with
 * the active one marked and Ascension stars once all 60 are in. Locked ones are a frosted dark
 * drop with the goal day they unlock on. Tap an unlocked one for its showroom.
 */

@Composable
private fun DropRarity.label(): String = stringResource(nameRes)

/** The collection, as rows of a LazyColumn (Crew's list). */
internal fun LazyListScope.dropCollection(
    data: AppData, state: DropState, filter: CrewFilter, onFilter: (CrewFilter) -> Unit, onOpen: (DropLegend) -> Unit
) {
    item(key = "drops_header") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val label = stringResource(R.string.drop_collected, state.unlocked, DropLegends.COUNT)
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.clearAndSetSemantics { contentDescription = label }) {
                Text("${state.unlocked}", style = focusNumber(36), color = MizuColors.Text)
                Text(
                    " / ${DropLegends.COUNT} " + stringResource(R.string.pro_crew_collected), color = MizuColors.Muted,
                    fontSize = 15.sp, modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            ThinProgress(state.unlocked / DropLegends.COUNT.toFloat())
            Text(
                stringResource(if (state.allCollected) R.string.drop_ascend_note else R.string.drop_daily_note),
                color = MizuColors.Muted, fontSize = 14.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CrewFilter.entries.forEach { f ->
                    val on = f == filter
                    val text = stringResource(
                        when (f) {
                            CrewFilter.ALL -> R.string.cc_filter_all
                            CrewFilter.COLLECTED -> R.string.cc_filter_collected
                            CrewFilter.LOCKED -> R.string.cc_filter_locked
                        }
                    )
                    Box(
                        Modifier
                            .clip(MizuShapes.Pill)
                            .background(if (on) com.devinetech.mizu.ui.components.proPicked else MizuColors.Inset)
                            .clickable(role = Role.Tab) { onFilter(f) }
                            .semantics { contentDescription = text + if (on) ", selected" else "" }
                            .heightIn(min = 40.dp)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(text, color = if (on) MizuColors.Text else MizuColors.Muted, fontSize = 14.sp) }
                }
            }
        }
    }
    DropRarity.entries.forEach { rarity ->
        val inRarity = DropLegends.all.filter { it.rarity == rarity }
        val shown = inRarity.filter {
            when (filter) {
                CrewFilter.ALL -> true
                CrewFilter.COLLECTED -> state.isUnlocked(it)
                CrewFilter.LOCKED -> !state.isUnlocked(it)
            }
        }
        if (shown.isEmpty()) return@forEach
        item(key = "rarity_${rarity.name}") {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(rarity.rim()))
                Spacer(Modifier.width(8.dp))
                Text(rarity.label(), color = MizuColors.Text, fontSize = 18.sp, modifier = Modifier.weight(1f).semantics { heading() })
                Text(
                    stringResource(R.string.cc_tier_count, inRarity.count { state.isUnlocked(it) }, inRarity.size),
                    color = MizuColors.Muted, fontSize = 14.sp
                )
            }
        }
        shown.chunked(3).forEachIndexed { r, row ->
            item(key = "rarity_${rarity.name}_$r") {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { DropTile(it, data, state, Modifier.weight(1f).fillMaxHeight()) { onOpen(it) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** One tile: the full drop, name and title (unlocked), or a frosted drop and "Day 23" (locked). */
@Composable
private fun DropTile(legend: DropLegend, data: AppData, state: DropState, modifier: Modifier, onOpen: () -> Unit) {
    val unlocked = state.isUnlocked(legend)
    val active = state.active == legend
    val new = data.isNewDrop(legend, state)
    val stars = state.stars(legend)
    // Past the free 20 without Premium: a small "Premium" label.
    val premiumOnly = !unlocked && state.needsPremium(legend)
    val premiumText = stringResource(R.string.premium_label)
    val label = legend.describe(unlocked).text() + (if (premiumOnly) ", $premiumText" else "") +
        (if (active) ", " + stringResource(R.string.cc_state_active) else "") +
        (if (stars > 0) ", " + stringResource(R.string.drop_stars_label, stars, MAX_STARS) else "")
    GlassSurface(
        modifier = modifier
            .then(if (unlocked) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .clearAndSetSemantics {
                contentDescription = label
                if (unlocked) role = Role.Button
            },
        color = if (active) MizuColors.CardHi else MizuColors.Card
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box {
                LegendDrop(
                    legend, if (unlocked) 1f else 0f, description = null, modifier = Modifier.fillMaxWidth(0.82f),
                    hidden = !unlocked, live = false, small = true
                )
                if (new) Box(Modifier.align(Alignment.TopEnd).size(9.dp).clip(CircleShape).background(MizuColors.Accent))
            }
            Text(
                if (unlocked) legend.name else stringResource(R.string.drop_day, legend.day),
                color = if (unlocked) MizuColors.Text else MizuColors.Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (unlocked) Text(
                legend.title.removePrefix("The "), color = MizuColors.Muted, fontSize = 12.sp, maxLines = 2,
                textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis
            )
            if (premiumOnly) Text(
                premiumText, color = MizuColors.AmberText, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.clip(CircleShape).background(MizuColors.Card).padding(horizontal = 8.dp, vertical = 2.dp)
            )
            if (active) Text(stringResource(R.string.cc_active), color = MizuColors.Link, fontSize = 12.sp)
            if (stars > 0) Text("★".repeat(stars) + "☆".repeat(MAX_STARS - stars), color = Gold, fontSize = 13.sp)
        }
    }
}

/**
 * The showroom: one unlocked legend, big, on its own glow, leaning a little with the phone. Swipe
 * for the others. Set it as active, or share its card.
 */
@Composable
fun DropShowroom(
    data: AppData, state: DropState, start: DropLegend, onSetActive: (DropLegend) -> Unit, onSeen: (DropLegend) -> Unit, onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DropShowroomContent(data, state, start, onSetActive, onSeen, onClose)
    }
}

@Composable
fun DropShowroomContent(
    data: AppData, state: DropState, start: DropLegend, onSetActive: (DropLegend) -> Unit, onSeen: (DropLegend) -> Unit, onClose: () -> Unit
) {
    val unlocked = DropLegends.all.filter { state.isUnlocked(it) }
    if (unlocked.isEmpty()) return
    val pager = rememberPagerState(unlocked.indexOf(start).coerceAtLeast(0)) { unlocked.size }
    val shown = unlocked[pager.currentPage.coerceIn(0, unlocked.lastIndex)]
    LaunchedEffect(shown.id) { onSeen(shown) }
    val still = rememberReduceMotion()
    val tilt by rememberTilt(still)
    val bob = if (still) null else rememberInfiniteTransition(label = "bob").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Reverse), label = "bobbing"
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rarityText = stringResource(R.string.drop_rarity_day, stringResource(shown.rarity.nameRes), shown.day, DropLegends.COUNT)
    val date = state.unlockDay(shown)
    val dateText = if (date != null) stringResource(R.string.drop_unlocked_on, date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())))
    else stringResource(R.string.drop_carried_over)
    val stars = state.stars(shown)
    val shareLine = shown.shareText().text()

    Box(Modifier.fillMaxSize().mizuBackdrop()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { page ->
                val legend = unlocked[page]
                val glow = legend.signature
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .drawBehind {
                            // The glow moves a little against the drop, for depth.
                            val c = center.copy(x = center.x - tilt.x * 14.dp.toPx(), y = center.y - tilt.y * 10.dp.toPx())
                            drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.42f), glow.copy(alpha = 0f)), c, size.minDimension * 0.6f), size.minDimension * 0.6f, c)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LegendDrop(
                        legend, 1f, description = legend.describe(true).text(),
                        modifier = Modifier
                            .width(250.dp)
                            .graphicsLayer {
                                translationY = (bob?.value ?: 0f) * 6.dp.toPx() + tilt.y * 8.dp.toPx()
                                translationX = tilt.x * 10.dp.toPx()
                                rotationY = tilt.x * 7f
                            }
                    )
                }
            }
            Text(shown.name, color = MizuColors.Text, fontSize = 30.sp, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Text(shown.title, color = MizuColors.Muted, fontSize = 17.sp)
            Box(Modifier.width(56.dp).height(2.dp).clip(MizuShapes.Pill).background(readableSignature(shown.signature, MizuColors.isDark, MizuColors.Text)))
            Text(rarityText, color = MizuColors.Text, fontSize = 15.sp)
            Text(dateText, color = MizuColors.Muted, fontSize = 14.sp)
            if (state.allCollected) Text(
                stringResource(R.string.drop_stars_label, stars, MAX_STARS) + "  " + "★".repeat(stars) + "☆".repeat(MAX_STARS - stars),
                color = MizuColors.Text, fontSize = 15.sp
            )
            Spacer(Modifier.height(6.dp))
            if (state.active == shown) Text(stringResource(R.string.cc_active), color = MizuColors.Link, fontSize = 15.sp)
            else Button(
                onClick = { onSetActive(shown) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
            ) { Text(stringResource(R.string.drop_set_active), fontSize = 16.sp) }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val intent = runCatching {
                            withContext(Dispatchers.IO) {
                                val card = DropCard.render(context, shown, rarityText, dateText, stars.takeIf { state.allCollected })
                                BadgeShare.prepare(context, card, "$shareLine\n${com.devinetech.mizu.data.STORE_LINK}", "mizu-legend")
                            }
                        }.getOrNull()
                        if (intent != null) runCatching { context.startActivity(intent) }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                border = BorderStroke(1.dp, MizuColors.Line)
            ) { Text(stringResource(R.string.cc_share), color = MizuColors.Text, fontSize = 16.sp) }
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.crew_close), color = MizuColors.Link, fontSize = 16.sp)
            }
        }
    }
}

/**
 * The 1080 × 1350 picture people share: the legend in its glass drop on the night sky, its name,
 * title, rarity and when it unlocked, and "Mizu 水" at the bottom. Nothing about the body or water.
 */
object DropCard {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    fun render(context: Context, legend: DropLegend, rarityText: String, dateText: String, stars: Int?): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val sig = legend.signature.toArgb()
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, HEIGHT.toFloat(), intArrayOf(0xFF1B3644.toInt(), 0xFF0E1C25.toInt(), 0xFF081219.toInt()), null, Shader.TileMode.CLAMP)
        })
        val cx = WIDTH / 2f
        val glowY = 520f
        canvas.drawCircle(cx, glowY, 520f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, glowY, 520f, intArrayOf((0x80 shl 24) or (sig and 0xFFFFFF), 0), null, Shader.TileMode.CLAMP)
        })

        // The drop, the same shape as on screen, with the picture inside and the rarity rim.
        val h = 760f
        val w = h * DROP_ASPECT
        val r = androidx.compose.ui.geometry.Rect(cx - w / 2, 120f, cx + w / 2, 120f + h)
        val outline = dropPath(r).asAndroidPath()
        canvas.save()
        canvas.clipPath(outline)
        canvas.drawColor(0xFF0B1A2A.toInt())
        DropImages.loadNow(context, legend, small = false)?.asAndroidBitmap()?.let { art ->
            val g = w * 0.05f
            canvas.drawBitmap(art, null, android.graphics.RectF(r.left - g, r.top - g * 1.3f, r.right + g, r.bottom + g * 1.3f), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        canvas.drawPath(outline, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 50f
            color = 0x47000000
        })
        canvas.restore()
        canvas.drawPath(outline, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            color = legend.rarity.rim().toArgb()
        })

        val font = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
        fun text(size: Float, colour: Int, weight: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = size
            color = colour
            textAlign = Paint.Align.CENTER
            runCatching { fontVariationSettings = "'wght' $weight" }
        }
        canvas.drawText(legend.name, cx, 1000f, text(82f, 0xFFEAF3F7.toInt(), 500))
        canvas.drawText(legend.title, cx, 1062f, text(42f, 0xFFBACCD6.toInt(), 400))
        val rimText = readableOnNight(legend.rarity.rim().toArgb())
        canvas.drawText(rarityText, cx, 1130f, text(38f, rimText, 500))
        val line = if (stars != null) "$dateText  ·  " + "★".repeat(stars) + "☆".repeat(MAX_STARS - stars) else dateText
        canvas.drawText(line, cx, 1182f, text(34f, 0xFFBACCD6.toInt(), 400))
        // The brand: "Mizu 水".
        canvas.drawText(context.getString(R.string.drop_card_brand), cx, HEIGHT - 70f, text(46f, 0xFF7FD3F0.toInt(), 500))
        return bitmap
    }

    /** The rim colours are all light enough on the night sky; this keeps a dark one readable anyway. */
    private fun readableOnNight(colour: Int): Int {
        val r = (colour shr 16) and 0xFF
        val g = (colour shr 8) and 0xFF
        val b = colour and 0xFF
        return if (0.3 * r + 0.59 * g + 0.11 * b < 110) 0xFFEAF3F7.toInt() else colour
    }
}
