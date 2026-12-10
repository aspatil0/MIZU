package com.devinetech.mizu.ui.drops

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.devinetech.mizu.R
import com.devinetech.mizu.data.DropElement
import com.devinetech.mizu.data.DropLegend
import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.data.DropRarity
import com.devinetech.mizu.ui.focus.rememberReduceMotion
import com.devinetech.mizu.ui.theme.MizuShapes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.launch

/*
 * The unlock: once today's goal fills the drop, the legend breaks free with an effect for its
 * rarity, then its card. Always dark (like Pro's other celebrations), always skippable (tap), and
 * with "Remove animations" it simply fades in.
 *
 *  Common     ripple and a soft glow
 *  Rare       + a shine sweeping across the glass
 *  Advanced   + particles of its element in its colour
 *  Elite      + the glass cracks, light leaks out, and it heals
 *  Legendary  the glass shatters, the legend comes out, the shards re-form as a gold frame
 *  Mythic     full screen: dim, water spirals up, shatter, the portrait and its name in gold
 */

private val Night = Color(0xFF0E1C25)
private val NightTop = Color(0xFF1B3644)
private val NightText = Color(0xFFEAF3F7)
private val NightMuted = Color(0xFFBACCD6)
internal val Gold = Color(0xFFFFD35C)
private val GoldDeep = Color(0xFFE2A93B)

/** The first legend everyone meets, with his own slower moment. */
private const val RONIN = "ronin"

/** How long each rarity's effect runs, in milliseconds. */
private fun DropRarity.millis(): Int = when (this) {
    DropRarity.COMMON -> 1600
    DropRarity.RARE -> 1900
    DropRarity.ADVANCED -> 2300
    DropRarity.ELITE -> 2700
    DropRarity.LEGENDARY -> 3200
    DropRarity.MYTHIC -> 4600
}

/** Where the card appears, as a share of the effect. */
private const val CARD_AT = 0.82f

@Composable
fun DropUnlock(legend: DropLegend, onSetActive: () -> Unit, onViewCrew: () -> Unit, onDone: () -> Unit) {
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DropUnlockContent(legend, onSetActive, onViewCrew, onDone)
    }
}

/** The unlock without its window. [freezeAt] holds it at one moment (0 to 1), for the screenshots. */
@Composable
fun DropUnlockContent(
    legend: DropLegend, onSetActive: () -> Unit, onViewCrew: () -> Unit, onDone: () -> Unit, freezeAt: Float? = null
) {
    val still = rememberReduceMotion()
    val rarity = legend.rarity
    val progress = remember { Animatable(freezeAt ?: if (still) 1f else 0f) }
    val view = LocalView.current
    LaunchedEffect(Unit) {
        if (freezeAt != null) return@LaunchedEffect
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        if (still) return@LaunchedEffect
        // Ronin, everyone's first legend, takes his time: a slow push-in under the moon.
        val total = if (legend.id == RONIN) 2800 else rarity.millis()
        if (rarity >= DropRarity.LEGENDARY) {
            // The shatter lands with a deeper tap.
            progress.animateTo(0.32f, tween((total * 0.32f).toInt(), easing = LinearEasing))
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            progress.animateTo(1f, tween((total * 0.68f).toInt(), easing = LinearEasing))
        } else progress.animateTo(1f, tween(total, easing = LinearEasing))
    }
    val skip = remember { MutableInteractionSource() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val p = progress.value
    val mythicPortrait = rarity == DropRarity.MYTHIC && p > 0.5f

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NightTop, Night)))
            // Tap anywhere to skip to the card.
            .clickable(interactionSource = skip, indication = null, enabled = p < CARD_AT) {
                scope.launch { progress.snapTo(1f) }
            }
    ) {
        if (rarity == DropRarity.MYTHIC) MythicStage(legend, p)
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
            if (!mythicPortrait) EffectDrop(legend, p)
            else Box(Modifier.heightIn(min = 300.dp))
            UnlockCard(legend, cardAlpha(p, still), onSetActive, onViewCrew, onDone)
        }
    }
}

private fun cardAlpha(p: Float, still: Boolean): Float = if (still) 1f else ((p - CARD_AT) / (1f - CARD_AT)).coerceIn(0f, 1f)

private fun ease(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return 1f - (1f - c) * (1f - c) * (1f - c)
}

/** Where [p] is within [from]..[to], from 0 to 1. */
private fun phase(p: Float, from: Float, to: Float): Float = ((p - from) / (to - from)).coerceIn(0f, 1f)

/** The drop, and the effect drawn over and around it. */
@Composable
private fun EffectDrop(legend: DropLegend, p: Float) {
    val rarity = legend.rarity
    val breaks = rarity >= DropRarity.ELITE
    // Elite and up stay dark until the glass gives way; the rest fill their last bit.
    val reveal = when (rarity) {
        DropRarity.ELITE -> phase(p, 0.42f, 0.5f)
        DropRarity.LEGENDARY, DropRarity.MYTHIC -> phase(p, 0.3f, 0.36f)
        else -> 0.85f + 0.15f * ease(phase(p, 0f, 0.3f))
    }
    val shards = remember { Path() }
    // Legendary: shake as it strains, then the glass is gone until the shards come back as gold.
    val shake = if (breaks && p < 0.3f) sin(p * 140f) * 4f * phase(p, 0.1f, 0.3f) else 0f
    val glassGone = rarity >= DropRarity.LEGENDARY && p in 0.3f..0.86f
    val gold = rarity == DropRarity.LEGENDARY && p > 0.86f
    Box(
        Modifier
            .width(250.dp)
            .graphicsLayer {
                translationX = shake * density
                if (legend.id == RONIN) {
                    val s = 0.8f + 0.2f * ease(p)
                    scaleX = s
                    scaleY = s
                }
            }
            .drawWithContent {
                val r = dropRect(size)
                drawBehindFx(legend, p, r)
                drawContent()
                drawOverFx(legend, p, r, shards)
            }
    ) {
        LegendDrop(
            legend, reveal, description = null,
            rim = when {
                gold -> Gold
                glassGone -> Color.Transparent
                else -> null
            },
            live = true,
            glass = !glassGone
        )
    }
}

/** Behind the drop: the glow and the rings of the ripple. */
private fun DrawScope.drawBehindFx(legend: DropLegend, p: Float, r: Rect) {
    val sig = legend.signature
    if (legend.id == RONIN) {
        // A soft full moon rising behind him.
        val moon = ease(phase(p, 0f, 0.5f))
        val c = Offset(r.right - r.width * 0.05f, r.top + r.height * 0.2f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFEAF2FF).copy(alpha = 0.5f * moon), Color(0x00EAF2FF)), c, r.width * 0.9f), r.width * 0.9f, c)
        drawCircle(Color(0xFFF2F6FF).copy(alpha = 0.22f * moon), r.width * 0.3f, c)
    }
    val glow = ease(phase(p, 0.1f, 0.6f)) * (1f - 0.4f * phase(p, 0.7f, 1f))
    drawCircle(
        Brush.radialGradient(listOf(sig.copy(alpha = 0.45f * glow), Color.Transparent), r.center, r.width * 1.3f),
        r.width * 1.3f, r.center
    )
    // Rings spreading on the water below.
    for (i in 0 until 3) {
        val u = phase(p, 0.25f + i * 0.12f, 0.85f + i * 0.05f)
        if (u <= 0f || u >= 1f) continue
        val w = r.width * (0.6f + 1.4f * u)
        val h = w * 0.18f
        drawOval(
            sig.copy(alpha = 0.55f * (1f - u)), Offset(r.center.x - w / 2, r.bottom + r.height * 0.05f - h / 2), Size(w, h),
            style = Stroke(width = 2.5f)
        )
    }
}

/** Over the drop: the shine, particles, cracks and shards, by rarity. */
private fun DrawScope.drawOverFx(legend: DropLegend, p: Float, r: Rect, path: Path) {
    val rarity = legend.rarity
    val sig = legend.signature
    if (rarity >= DropRarity.RARE && rarity <= DropRarity.ELITE) {
        // A shine sweeping across the glass.
        val u = phase(p, if (rarity == DropRarity.ELITE) 0.55f else 0.32f, if (rarity == DropRarity.ELITE) 0.8f else 0.62f)
        if (u > 0f && u < 1f) clipPath(dropPath(r, path)) {
            val x = r.left - r.width * 0.6f + u * r.width * 2.2f
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                    start = Offset(x, r.top), end = Offset(x + r.width * 0.45f, r.bottom)
                ),
                r.topLeft, r.size
            )
        }
    }
    if (rarity == DropRarity.ELITE) drawCracks(r, sig, grow = ease(phase(p, 0.12f, 0.42f)), fade = phase(p, 0.5f, 0.78f))
    if (rarity >= DropRarity.LEGENDARY) drawCracks(r, sig, grow = ease(phase(p, 0.12f, 0.3f)), fade = phase(p, 0.3f, 0.34f))
    if (rarity >= DropRarity.ADVANCED) drawParticles(legend.element, if (rarity >= DropRarity.LEGENDARY) lerp(sig, Gold, 0.4f) else sig, r, phase(p, 0.3f, 1f))
    if (rarity == DropRarity.LEGENDARY) {
        val out = ease(phase(p, 0.3f, 0.56f))
        val back = ease(phase(p, 0.6f, 0.86f))
        drawShards(r, path, out * (1f - back), if (back > 0f) lerp(lerp(sig, Color.White, 0.55f), Gold, back) else lerp(sig, Color.White, 0.55f), back > 0.99f)
    }
    if (rarity == DropRarity.MYTHIC && p < 0.5f) {
        drawSpiral(r, sig, phase(p, 0.05f, 0.42f))
        drawShards(r, path, ease(phase(p, 0.3f, 0.5f)) * 2.2f, lerp(sig, Color.White, 0.55f), false)
    }
}

/** Cracks running out from one point, with light leaking through, then healing. */
private fun DrawScope.drawCracks(r: Rect, sig: Color, grow: Float, fade: Float) {
    if (grow <= 0f || fade >= 1f) return
    val alpha = 1f - fade
    val ox = r.left + r.width * 0.56f
    val oy = r.top + r.height * 0.55f
    val leak = lerp(sig, Color.White, 0.6f)
    for (k in 0 until 7) {
        var x = ox
        var y = oy
        val base = k * 2f * PI.toFloat() / 7f + hash(k, 5) * 0.6f
        val segments = (5 * grow).toInt().coerceAtLeast(1)
        for (s in 0 until segments) {
            val a = base + (hash(k, s, 6) - 0.5f) * 0.9f
            val len = r.width * (0.07f + 0.05f * hash(s, k, 7))
            val nx = x + cos(a) * len
            val ny = y + sin(a) * len
            drawLine(leak.copy(alpha = 0.35f * alpha), Offset(x, y), Offset(nx, ny), r.width * 0.035f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.95f * alpha), Offset(x, y), Offset(nx, ny), r.width * 0.008f, StrokeCap.Round)
            x = nx
            y = ny
        }
    }
    drawCircle(Color.White.copy(alpha = 0.5f * alpha * grow), r.width * 0.06f, Offset(ox, oy))
}

/** A point on the drop's outline, going round from the tip (0) back to it (1). */
private fun dropPoint(r: Rect, s: Float): Offset {
    val w = r.width
    val rad = w / 2
    val cx = r.left + rad
    val cy = r.bottom - rad
    fun cubic(t: Float, a: Offset, b: Offset, c: Offset, d: Offset): Offset {
        val u = 1 - t
        return a * (u * u * u) + b * (3 * u * u * t) + c * (3 * u * t * t) + d * (t * t * t)
    }
    val tip = Offset(cx, r.top)
    return when {
        s < 0.2f -> cubic(s / 0.2f, tip, Offset(cx - w * 0.10f, r.top + r.height * 0.16f), Offset(r.left, cy - rad * 0.95f), Offset(r.left, cy))
        // The round bottom, from the left side, under, to the right (y grows downwards).
        s < 0.8f -> {
            val a = PI.toFloat() - (s - 0.2f) / 0.6f * PI.toFloat()
            Offset(cx + cos(a) * rad, cy + sin(a) * rad)
        }
        else -> cubic((s - 0.8f) / 0.2f, Offset(r.right, cy), Offset(r.right, cy - rad * 0.95f), Offset(cx + w * 0.10f, r.top + r.height * 0.16f), tip)
    }
}

/**
 * The glass as 14 shards: triangles from the middle to the outline. [spread] 0 is the whole drop;
 * 1 is flown apart (they turn and fall a little). [frame] draws them back as a solid frame.
 */
private fun DrawScope.drawShards(r: Rect, path: Path, spread: Float, colour: Color, frame: Boolean) {
    if (spread <= 0.001f && !frame) return
    val n = 14
    val c = Offset(r.center.x, r.top + r.height * 0.6f)
    for (i in 0 until n) {
        val a = dropPoint(r, i / n.toFloat())
        val b = dropPoint(r, (i + 1) / n.toFloat())
        val dir = (a + b) / 2f - c
        val len = sqrt(dir.x * dir.x + dir.y * dir.y).coerceAtLeast(1f)
        val fly = dir / len * (r.width * (0.5f + 0.6f * hash(i, 11)) * spread) + Offset(0f, r.height * 0.25f * spread * spread)
        val turn = (hash(i, 12) - 0.5f) * 2.4f * spread
        // Each shard is the glass near the edge (the outer quarter), turned about its own middle as it flies.
        val inA = c + (a - c) * 0.75f
        val inB = c + (b - c) * 0.75f
        val sc = (a + b + inA + inB) / 4f
        val cosT = cos(turn)
        val sinT = sin(turn)
        fun moved(o: Offset): Offset {
            val d = o - sc
            return sc + Offset(d.x * cosT - d.y * sinT, d.x * sinT + d.y * cosT) + fly
        }
        path.reset()
        val p0 = moved(inA)
        val p1 = moved(a)
        val p2 = moved(b)
        val p3 = moved(inB)
        path.moveTo(p0.x, p0.y)
        path.lineTo(p1.x, p1.y)
        path.lineTo(p2.x, p2.y)
        path.lineTo(p3.x, p3.y)
        path.close()
        // Tinted glass with a bright cut edge where it broke from the outline.
        if (!frame) drawPath(path, colour.copy(alpha = 0.32f))
        drawPath(path, colour.copy(alpha = 0.85f), style = Stroke(width = r.width * (if (frame) 0.02f else 0.006f)))
        if (!frame) drawLine(Color.White.copy(alpha = 0.9f), p1, p2, r.width * 0.01f, StrokeCap.Round)
    }
}

/** Particles of the legend's element bursting out, then drifting. */
private fun DrawScope.drawParticles(element: DropElement, colour: Color, r: Rect, u: Float) {
    if (u <= 0f || u >= 1f) return
    val c = Offset(r.center.x, r.top + r.height * 0.55f)
    val light = lerp(colour, Color.White, 0.35f)
    for (i in 0 until 36) {
        val a = hash(i, 21) * 2f * PI.toFloat()
        val dist = r.width * (0.4f + 1.1f * hash(i, 22)) * ease(u)
        val fall = when (element) {
            DropElement.PETALS, DropElement.LEAVES, DropElement.SNOW -> r.height * 0.35f * u * u
            DropElement.EMBERS, DropElement.BUBBLES -> -r.height * 0.3f * u
            else -> 0f
        }
        val sway = if (element == DropElement.PETALS || element == DropElement.LEAVES) sin(u * 9f + i) * r.width * 0.05f else 0f
        val pos = c + Offset(cos(a) * dist + sway, sin(a) * dist * 0.8f + fall)
        val alpha = (1f - u) * (0.6f + 0.4f * hash(i, 23))
        val s = r.width * (0.012f + 0.014f * hash(i, 24))
        when (element) {
            DropElement.SPARKS -> drawLine(light.copy(alpha = alpha), pos, pos + Offset(cos(a), sin(a)) * s * 3f, s * 0.6f, StrokeCap.Round)
            DropElement.STARS -> {
                val tw = s * (1.5f + sin(u * 20f + i))
                drawLine(Color.White.copy(alpha = alpha), pos - Offset(tw, 0f), pos + Offset(tw, 0f), 1.5f)
                drawLine(Color.White.copy(alpha = alpha), pos - Offset(0f, tw), pos + Offset(0f, tw), 1.5f)
                drawCircle(light.copy(alpha = alpha), s * 0.5f, pos)
            }
            DropElement.BUBBLES -> drawCircle(Color.White.copy(alpha = alpha), s, pos, style = Stroke(1.5f))
            DropElement.SNOW -> drawCircle(Color.White.copy(alpha = alpha), s * 0.8f, pos)
            DropElement.EMBERS -> {
                drawCircle(light.copy(alpha = alpha * 0.4f), s * 2f, pos)
                drawCircle(light.copy(alpha = alpha), s * 0.7f, pos)
            }
            DropElement.PETALS, DropElement.LEAVES -> drawOval(
                (if (element == DropElement.PETALS) lerp(colour, Color(0xFFFFC2D6), 0.5f) else lerp(colour, Color(0xFF8FE36A), 0.4f)).copy(alpha = alpha),
                pos - Offset(s * 1.4f, s * 0.7f), Size(s * 2.8f, s * 1.4f)
            )
        }
    }
}

/** Mythic: water spiralling up around the drop. */
private fun DrawScope.drawSpiral(r: Rect, sig: Color, u: Float) {
    if (u <= 0f) return
    val water = lerp(sig, Color(0xFF9EE7FF), 0.5f)
    for (i in 0 until 48) {
        val k = i / 48f
        val rise = (u * 1.3f - k * 0.5f).coerceIn(0f, 1f)
        if (rise <= 0f) continue
        val angle = rise * 6f * PI.toFloat() + k * 9f
        val radius = r.width * (0.75f - 0.25f * rise)
        val front = sin(angle)
        val pos = Offset(r.center.x + cos(angle) * radius, r.bottom + r.height * 0.05f - rise * r.height * 1.15f + front * r.width * 0.06f)
        drawCircle(water.copy(alpha = (0.35f + 0.45f * (front + 1f) / 2f) * (1f - rise * 0.5f)), r.width * (0.014f + 0.012f * (front + 1f)), pos)
    }
}

/** Mythic's full screen: the screen dims, then the portrait fills it and the name appears in gold. */
@Composable
private fun MythicStage(legend: DropLegend, p: Float) {
    val image = rememberDropImage(legend, small = false)
    val dim = ease(phase(p, 0f, 0.15f))
    val portrait = ease(phase(p, 0.5f, 0.7f))
    val name = ease(phase(p, 0.68f, 0.86f))
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent {
                drawRect(Color.Black.copy(alpha = 0.55f * dim))
                if (portrait > 0f && image != null) {
                    // The portrait covers the screen, cropped from its middle.
                    val scale = maxOf(size.width / image.width, size.height * 0.78f / image.height)
                    val w = image.width * scale
                    val h = image.height * scale
                    drawImage(
                        image, androidx.compose.ui.unit.IntOffset.Zero, androidx.compose.ui.unit.IntSize(image.width, image.height),
                        androidx.compose.ui.unit.IntOffset(((size.width - w) / 2).toInt(), 0),
                        androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()), alpha = portrait
                    )
                    drawRect(
                        Brush.verticalGradient(listOf(Color.Transparent, Night.copy(alpha = portrait)), size.height * 0.35f, size.height * 0.8f)
                    )
                }
                drawContent()
            },
        contentAlignment = Alignment.Center
    ) {
        if (name > 0f) Text(
            legend.name.uppercase(), textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer {
                alpha = name
                translationY = (1f - name) * 24.dp.toPx()
            }.padding(bottom = 140.dp),
            style = TextStyle(
                brush = Brush.linearGradient(listOf(Gold, Color(0xFFFFF3C4), GoldDeep)),
                fontSize = 46.sp, fontWeight = FontWeight.Medium, letterSpacing = 6.sp
            )
        )
    }
}

/** "Unlocked: Ronin, The Samurai", with Set as active and View in Crew. */
@Composable
private fun UnlockCard(legend: DropLegend, alpha: Float, onSetActive: () -> Unit, onViewCrew: () -> Unit, onDone: () -> Unit) {
    val rim = legend.rarity.rim()
    Column(
        Modifier.graphicsLayer {
            this.alpha = alpha
            translationY = (1f - alpha) * 8.dp.toPx()
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(stringResource(R.string.drop_unlocked), color = NightMuted, fontSize = 15.sp)
            Text(
                stringResource(R.string.drop_name_title, legend.name, legend.title), color = NightText, fontSize = 26.sp,
                fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }
            )
            Text(
                stringResource(R.string.drop_rarity_day, stringResource(legend.rarity.nameRes), legend.day, DropLegends.COUNT),
                color = lerp(rim, Color.White, 0.2f), fontSize = 15.sp
            )
        }
        if (alpha > 0.5f) {
            Button(
                onClick = onSetActive, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = NightText, contentColor = Night)
            ) { Text(stringResource(R.string.drop_set_active), fontSize = 16.sp) }
            OutlinedButton(
                onClick = onViewCrew, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                border = BorderStroke(1.dp, NightMuted.copy(alpha = 0.5f))
            ) { Text(stringResource(R.string.drop_view_crew), color = NightText, fontSize = 16.sp) }
            TextButton(onClick = onDone, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.drop_later), color = NightMuted, fontSize = 16.sp)
            }
        }
    }
}
