package com.devinetech.mizu.ui.intro

import com.devinetech.mizu.data.DropLegends
import com.devinetech.mizu.ui.drops.LegendDrop

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Icon
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.animation.core.animateFloat

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.BadgeCategory
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.INTRO_GLASS_ML
import com.devinetech.mizu.data.INTRO_GOAL_ML
import com.devinetech.mizu.data.IntroFacts
import com.devinetech.mizu.data.IntroPage
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.introDemoPoints
import com.devinetech.mizu.ui.characters.rememberBuddyPainter
import com.devinetech.mizu.ui.fill.FillArt
import com.devinetech.mizu.ui.fill.LiquidFill
import com.devinetech.mizu.ui.focus.CrewFill
import com.devinetech.mizu.ui.focus.Medal
import com.devinetech.mizu.ui.focus.ProgressRing
import com.devinetech.mizu.ui.focus.rememberReduceMotion
import com.devinetech.mizu.ui.theme.ProFont
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The intro: four pages before the goal setup, on Calm Pro's sky. 1: a live demo of the crystal
 * avatar filling. 2: a painted cover, Playful's island beside Pro's legend, and two glowing cards to
 * pick the style. 3: a few
 * sourced facts about the water in the body. 4: the brand, with 水 forming from droplets.
 *
 * Its colours are its own (the brief's), not the theme's, so pages 3 and 4 can switch to Playful's
 * the moment it's picked. Animations run only on the page on screen, and "Remove animations"
 * turns loops and parallax off. Nothing tried here is saved.
 */

/** The intro's colours: Pro's sky, or Playful's brighter day. Text is at least 4.5 to 1 on both. */
private class Look(
    val top: Color, val middle: Color, val bottom: Color,
    val text: Color, val muted: Color, val glass: Color, val accent: Color,
    val button: Brush, val onButton: Color
)

private val ProLook = Look(
    Color(0xFF8EC5FF), Color(0xFFC9DEFF), Color(0xFFF6D8EC),
    Color(0xFF0D2340), Color(0xFF2E4C76), Color(0x9EFFFFFF), Color(0xFF2F7BFF),
    // Deep enough for white text (5.3 to 1), in the water's blue.
    Brush.horizontalGradient(listOf(Color(0xFF1F64E0), Color(0xFF2A6FE2))), Color.White
)

private val PlayfulLook = Look(
    Color(0xFFBFE6FF), Color(0xFFE1F1FF), Color(0xFFFFF1DC),
    Color(0xFF0B2A5B), Color(0xFF3A5478), Color(0xCCFFFFFF), Color(0xFF2F8CFF),
    Brush.horizontalGradient(listOf(Color(0xFF1F63D6), Color(0xFF2468DE))), Color.White
)

/**
 * Page 2's cover: white text on the painting, and a button from water blue to violet (white text
 * reads on both ends: 5.3 and 7 to 1).
 */
private val CoverLook = Look(
    Color(0xFF6CC7FB), Color(0xFF5B86E6), Color(0xFF0B1440),
    Color.White, Color(0xEBFFFFFF), Color(0x33FFFFFF), Color(0xFF9BE7FF),
    Brush.horizontalGradient(listOf(Color(0xFF1F64E0), Color(0xFF5B3FD6))), Color.White
)

/** Page 1 is Pro's, page 2 the cover's; 3 and 4 follow the pick. */
private fun lookFor(page: Int, style: AppStyle) = when {
    page == 1 -> CoverLook
    page >= 2 && style == AppStyle.PLAYFUL -> PlayfulLook
    else -> ProLook
}

/**
 * The intro. [closeLabel] is "Skip" (or "Close" from Settings), [lastLabel] the last page's button.
 * [onLogin] shows "I already have an account" on the last page; [onStyle] hears page 2's pick.
 */
@Composable
fun IntroScreen(
    closeLabel: String,
    lastLabel: String,
    onClose: () -> Unit,
    pager: PagerState,
    onLogin: (() -> Unit)? = null,
    style: AppStyle = AppStyle.FOCUS,
    onStyle: (AppStyle) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val still = rememberReduceMotion()
    val last = IntroPage.entries.lastIndex
    val current = pager.currentPage
    val look = lookFor(current, style)
    fun goTo(page: Int) = scope.launch { pager.animateScrollToPage(page.coerceIn(0, last)) }
    androidx.activity.compose.BackHandler(enabled = current > 0) { goTo(current - 1) }

    Box(Modifier.fillMaxSize()) {
        Backdrop(pager, style, still)
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val pageLabel = stringResource(R.string.intro_page, current + 1, last + 1)
                Row(Modifier.clearAndSetSemantics { contentDescription = pageLabel }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(last + 1) { i -> ProgressDrop(i <= current, look, still) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(closeLabel, color = look.text, fontSize = 16.sp, fontFamily = ProFont)
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { i ->
                // The leaving page slides a little further and fades; the next one comes in behind it.
                val visible by remember(i) {
                    androidx.compose.runtime.derivedStateOf { abs(pager.currentPage - i + pager.currentPageOffsetFraction) < 0.5f }
                }
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        val offset = (pager.currentPage - i) + pager.currentPageOffsetFraction
                        if (!still) {
                            translationX = offset * 24.dp.toPx()
                            alpha = 1f - (abs(offset) * 0.6f).coerceIn(0f, 0.6f)
                        }
                    }
                ) {
                    val pageLook = lookFor(i, style)
                    when (IntroPage.entries[i]) {
                        IntroPage.SIP -> SipPage(pageLook, visible, still)
                        IntroPage.STYLES -> StylesPage(pageLook, visible, still, style, onStyle)
                        IntroPage.MATTERS -> MattersPage(pageLook, visible, still)
                        IntroPage.WAY -> WayPage(pageLook, visible, still, style)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PillButton(
                    if (current == last) lastLabel else stringResource(R.string.intro_continue), look,
                    onClick = { if (current == last) onClose() else goTo(current + 1) }
                )
                if (current == last && onLogin != null) TextButton(onClick = onLogin, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.intro_have_account), color = look.text, fontSize = 16.sp, fontFamily = ProFont)
                }
            }
        }
    }
}

// ---------- Shared pieces ----------

/** The full-width pill: the water's gradient, white text, 56 dp tall. */
@Composable
private fun PillButton(text: String, look: Look, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(CircleShape)
            .background(look.button)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(text, color = look.onButton, fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = ProFont) }
}

/** One of the four drops at the top; it fills with water when its page is reached. */
@Composable
private fun ProgressDrop(filled: Boolean, look: Look, still: Boolean) {
    val level by animateFloatAsState(if (filled) 1f else 0f, if (still) tween(0) else tween(400, easing = FastOutSlowInEasing), label = "drop")
    val accent = look.accent
    val line = look.muted
    Spacer(
        Modifier.size(width = 16.dp, height = 20.dp).drawWithCache {
            val w = size.width
            val h = size.height
            val drop = Path().apply {
                moveTo(w / 2, 0f)
                cubicTo(w * 0.9f, h * 0.38f, w, h * 0.6f, w, h * 0.68f)
                cubicTo(w, h * 0.88f, w * 0.78f, h, w / 2, h)
                cubicTo(w * 0.22f, h, 0f, h * 0.88f, 0f, h * 0.68f)
                cubicTo(0f, h * 0.6f, w * 0.1f, h * 0.38f, w / 2, 0f)
                close()
            }
            val outline = Stroke(1.2.dp.toPx())
            onDrawBehind {
                if (level > 0f) clipRect(top = h * (1f - level)) { drawPath(drop, accent) }
                drawPath(drop, line.copy(alpha = 0.7f), style = outline)
            }
        }
    )
}

/**
 * Fades and lifts an element into place when its page settles: [order] staggers them 60 ms apart
 * (350 ms each, easing out, rising 12 dp). With "Remove animations" it's simply there.
 */
@Composable
private fun Modifier.stagger(order: Int, visible: Boolean, still: Boolean): Modifier {
    val shown = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(visible) {
        if (visible && !still && shown.value < 1f) {
            delay(order * 60L)
            shown.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
        }
    }
    return graphicsLayer {
        alpha = shown.value
        translationY = (1f - shown.value) * 12.dp.toPx()
    }
}

/** "Track every sip," (light, secondary) / "watch your hero fill up." (regular, primary), and the body. */
@Composable
private fun Words(page: IntroPage, look: Look, visible: Boolean, still: Boolean, order: Int) {
    val first = stringResource(page.first)
    val second = stringResource(page.second)
    val body = stringResource(page.body)
    // One TalkBack stop per page: the headline and the body together.
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = look.muted, fontWeight = FontWeight.Light)) { append(first) }
                append("\n")
                withStyle(SpanStyle(color = look.text, fontWeight = FontWeight.Normal)) { append(second) }
            },
            fontSize = 30.sp, lineHeight = 36.sp, fontFamily = ProFont,
            modifier = Modifier.stagger(order, visible, still)
        )
        Text(
            body, color = look.muted, fontSize = 15.sp, lineHeight = 21.sp, fontFamily = ProFont,
            modifier = Modifier.stagger(order + 1, visible, still)
        )
    }
}

/** A page's scrolling column, so 200 % text wraps and nothing is cut off. */
@Composable
private fun PageColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) { content() }
}

/** The sky behind every page, with soft clouds that drift (and move slower than the pages), or page 4's water. */
@Composable
private fun Backdrop(pager: PagerState, style: AppStyle, still: Boolean) {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        var start = 0L
        while (true) withFrameNanos { now ->
            if (start == 0L) start = now
            time = (now - start) / 1_000_000_000f
        }
    }
    val water = painterResource(R.drawable.intro_water)
    Box(
        Modifier.fillMaxSize().drawBehind {
            val position = pager.currentPage + pager.currentPageOffsetFraction
            val look = if (position >= 1.5f && style == AppStyle.PLAYFUL) PlayfulLook else ProLook
            drawRect(Brush.verticalGradient(0f to look.top, 0.5f to look.middle, 1f to look.bottom))
            // Three big soft clouds, drifting on a 60 s loop and shifting slower than the pages.
            val w = size.width
            val h = size.height
            val t = time / 60f * 2f * PI.toFloat()
            val parallax = if (still) 0f else -position * w * 0.12f
            listOf(Triple(0.2f, 0.14f, 0.7f), Triple(0.82f, 0.34f, 0.55f), Triple(0.35f, 0.7f, 0.8f)).forEachIndexed { i, (cx, cy, r) ->
                val c = Offset((cx + sin(t + i * 2.1f) * 0.05f) * w + parallax, (cy + cos(t + i * 1.3f) * 0.012f) * h)
                val rad = r * w
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.11f), Color.White.copy(alpha = 0f)), c, rad), rad, c)
            }
        }
    ) {
        // Page 2's painted cover fades in as it comes near.
        run {
            val near by remember { androidx.compose.runtime.derivedStateOf { (1f - abs(1f - (pager.currentPage + pager.currentPageOffsetFraction))).coerceIn(0f, 1f) } }
            CoverArt({ near }, { time }, still)
        }
        // Page 4's water fades in as it comes near.
        run {
            val near by remember { androidx.compose.runtime.derivedStateOf { (1f - abs(3f - (pager.currentPage + pager.currentPageOffsetFraction))).coerceIn(0f, 1f) } }
            Image(
                water, null, Modifier.fillMaxSize().graphicsLayer { alpha = near }, contentScale = ContentScale.Crop
            )
        }
    }
}

// ---------- Page 1: Every sip counts ----------

@Composable
private fun SipPage(look: Look, visible: Boolean, still: Boolean) {
    // Ronin in his glass drop, exactly as Today shows the first legend, so the demo is the real app.
    val ronin = remember { DropLegends.byId("ronin") ?: DropLegends.all.first() }
    var ml by remember { mutableIntStateOf(0) }
    var drinks by remember { mutableIntStateOf(0) }
    var userTook by remember { mutableStateOf(false) }
    val press = remember { Animatable(1f) }
    val shine = remember { Animatable(1f) }
    val reward = remember { Animatable(0f) }
    val medal = remember { Animatable(0f) }
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val shown by animateIntAsState(ml, tween(if (still) 0 else 450, easing = FastOutSlowInEasing), label = "ml")

    suspend fun celebrate() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (still) {
            reward.snapTo(1f)
            medal.snapTo(1f)
            return
        }
        shine.snapTo(0f)
        scope.launch { shine.animateTo(1f, tween(1400, easing = LinearEasing)) }
        reward.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
        medal.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

    suspend fun add() {
        if (ml >= INTRO_GOAL_ML) {
            ml = 0
            reward.snapTo(0f)
            medal.snapTo(0f)
        }
        if (!still) {
            press.animateTo(0.9f, tween(90))
            press.animateTo(1f, tween(160))
        }
        ml += INTRO_GLASS_ML
        drinks++
        if (ml >= INTRO_GOAL_ML) celebrate()
    }

    // The demo plays itself on this page, until the user taps. No loop with "Remove animations".
    LaunchedEffect(visible, userTook, still) {
        if (!visible || userTook || still) return@LaunchedEffect
        delay(900)
        while (true) {
            add()
            delay(if (ml >= INTRO_GOAL_ML) 3200 else 650)
        }
    }

    PageColumn {
        Box(Modifier.size(250.dp).stagger(0, visible, still), contentAlignment = Alignment.Center) {
            ProgressRing(ml / INTRO_GOAL_ML.toFloat(), Modifier.fillMaxSize(), stroke = 4.dp)
            LegendDrop(
                ronin, ml / INTRO_GOAL_ML.toFloat(), null,
                Modifier
                    .width(124.dp)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        val r = shine.value
                        if (r < 1f) {
                            val x = -size.width * 0.6f + r * size.width * 2.2f
                            drawRect(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.6f), Color.Transparent),
                                    start = Offset(x, 0f), end = Offset(x + size.width * 0.45f, size.height)
                                ),
                                blendMode = BlendMode.SrcAtop
                            )
                        }
                    },
                live = visible && !still, bumpKey = drinks, grow = true
            )
            // "+160 points · Goal reached", then the first goal's medal drops in.
            if (reward.value > 0f) Text(
                stringResource(R.string.intro_sip_toast, introDemoPoints()), color = look.text, fontSize = 13.sp, fontFamily = ProFont,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer { alpha = reward.value; translationY = (1f - reward.value) * 10.dp.toPx() }
                    .clip(CircleShape).background(look.glass).padding(horizontal = 12.dp, vertical = 6.dp)
            )
            if (medal.value > 0f) {
                val def = remember { badgeDef("first_goal") }
                Column(
                    Modifier.align(Alignment.BottomEnd).graphicsLayer {
                        alpha = medal.value.coerceIn(0f, 1f)
                        translationY = (1f - medal.value) * -60.dp.toPx()
                    },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Medal(BadgeTier.BRONZE, BadgeCategory.FIRST_STEPS, earned = true, size = 44.dp)
                    Text(def?.name ?: "", color = look.text, fontSize = 11.sp, fontFamily = ProFont)
                }
            }
        }
        Text(
            formatMl(shown) + " ml", color = look.text, fontSize = 48.sp, fontWeight = FontWeight.Light, fontFamily = ProFont,
            modifier = Modifier.stagger(1, visible, still)
        )
        // The "+250 ml" chip: it taps itself in the demo, and the user can tap it too.
        val addLabel = stringResource(R.string.intro_sip_add_label)
        Box(
            Modifier
                .stagger(2, visible, still)
                .graphicsLayer { scaleX = press.value; scaleY = press.value }
                .clip(CircleShape)
                .background(look.glass)
                .clickable(role = Role.Button) {
                    userTook = true
                    scope.launch { add() }
                }
                .semantics { contentDescription = addLabel }
                .heightIn(min = 48.dp)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) { Text(stringResource(R.string.intro_sip_add), color = look.text, fontSize = 16.sp, fontFamily = ProFont) }
        Words(IntroPage.SIP, look, visible, still, order = 3)
    }
}

// ---------- Page 2: Choose your experience ----------

/**
 * The cover behind page 2: a sky from Playful's day into Pro's night, the painting (Playful's
 * island and crew on the left, Pro's legend and dragon on the right) faded into it, a deep sea at
 * the bottom for the cards, and sparkles and petals drifting. The painting has no words in it:
 * every word on the page is real text.
 */
@Composable
private fun CoverArt(near: () -> Float, time: () -> Float, still: Boolean) {
    val art = ImageBitmap.imageResource(R.drawable.intro_choose)
    Spacer(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = near()
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val sky = Brush.horizontalGradient(listOf(Color(0xFF6CC7FB), Color(0xFF5B86E6), Color(0xFF3A2F96)))
                // A little paler towards the top, as the painting's own sky is, so the two meet softly.
                val haze = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.16f), 0.3f to Color.White.copy(alpha = 0f))
                val bandW = w * 1.12f
                val bandH = bandW * art.height / art.width
                // It starts behind the name, so its fade-in happens under the words, not in the open.
                val bandTop = h * 0.09f
                val bandLeft = (w - bandW) / 2f
                val band = Rect(bandLeft, bandTop, bandLeft + bandW, bandTop + bandH)
                // The painting's top and bottom melt into the sky.
                // An eased fade at both ends (no straight ramp, which the eye sees as a line).
                val melt = Brush.verticalGradient(
                    0f to Color.Transparent, 0.07f to Color.Black.copy(alpha = 0.1f), 0.16f to Color.Black.copy(alpha = 0.45f),
                    0.26f to Color.Black.copy(alpha = 0.85f), 0.34f to Color.Black,
                    0.76f to Color.Black, 0.86f to Color.Black.copy(alpha = 0.6f), 0.94f to Color.Black.copy(alpha = 0.15f), 1f to Color.Transparent,
                    startY = band.top, endY = band.bottom
                )
                val sea = Brush.verticalGradient(
                    0f to Color.Transparent, 0.5f to Color.Transparent, 0.78f to Color(0xB0102A66), 1f to Color(0xF00B1440)
                )
                val layer = Paint()
                val sparkle = Color(0xFFEAF8FF)
                val petal = Color(0xFFFFB8D6)
                onDrawBehind {
                    drawRect(sky)
                    drawRect(haze)
                    drawIntoCanvas { it.saveLayer(Rect(0f, 0f, w, h), layer) }
                    drawImage(
                        art, IntOffset.Zero, IntSize(art.width, art.height),
                        IntOffset(band.left.toInt(), band.top.toInt()), IntSize(band.width.toInt(), band.height.toInt()),
                        filterQuality = FilterQuality.High
                    )
                    // Over the whole layer: the picture's edge rows land on whole pixels, which can fall just
                    // outside the band, and must be faded too (the gradient is clear above and below it).
                    drawRect(melt, blendMode = BlendMode.DstIn)
                    drawIntoCanvas { it.restore() }
                    drawRect(sea)
                    // Sparkles rising slowly everywhere, and petals drifting down on Pro's side.
                    val t = if (still) 0f else time()
                    for (i in 0 until 22) {
                        val seed = (i * 0.618034f) % 1f
                        val y = (1f - ((t * (0.012f + 0.01f * ((i * 7) % 5) / 5f) + seed * 1.7f) % 1f)) * h
                        val x = ((i * 0.381966f) % 1f) * w + sin(t * 0.6f + i) * w * 0.02f
                        val twinkle = 0.4f + 0.6f * (0.5f + 0.5f * sin(t * 2.2f + i * 1.7f))
                        val r = (1.2f + (i % 3)) * density
                        drawCircle(sparkle.copy(alpha = 0.18f * twinkle), r * 3.2f, Offset(x, y))
                        drawCircle(sparkle.copy(alpha = 0.9f * twinkle), r, Offset(x, y))
                    }
                    for (i in 0 until 9) {
                        val seed = (i * 0.754877f) % 1f
                        val p = (t * (0.02f + 0.008f * (i % 3)) + seed) % 1f
                        val x = w * (0.55f + 0.45f * ((i * 0.5698f) % 1f)) - p * w * 0.25f + sin(t + i) * w * 0.02f
                        val y = p * h
                        val a = t * 1.3f + i
                        val rx = 4.5f * density
                        rotate(a * 57.3f, Offset(x, y)) {
                            drawOval(petal.copy(alpha = 0.75f * (1f - p * 0.5f)), Offset(x - rx, y - rx * 0.55f), Size(rx * 2, rx * 1.1f))
                        }
                    }
                }
            }
    )
}

@Composable
private fun StylesPage(look: Look, visible: Boolean, still: Boolean, style: AppStyle, onStyle: (AppStyle) -> Unit) {
    val glow = Shadow(Color(0xA6BFE9FF), Offset.Zero, 28f)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Short screens get a smaller name and less room for the painting, so the cards are in view.
        val compact = maxHeight < 600.dp
        // Room for the painting between the name and the cards (it sits at the same place on the cover).
        val gap = (maxHeight - if (compact) 400.dp else 470.dp).coerceIn(16.dp, (maxWidth * 0.6f).coerceIn(160.dp, 300.dp))
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // The app icon, glowing, with the name and the three words.
            Box(
                Modifier.size(if (compact) 56.dp else 76.dp).stagger(0, visible, still).drawBehind {
                    drawCircle(
                        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0f)), center, size.minDimension * 0.62f),
                        size.minDimension * 0.62f
                    )
                },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painterResource(R.drawable.ic_pro_icon), null,
                    Modifier.size(if (compact) 42.dp else 58.dp).clip(CircleShape).graphicsLayer {
                        scaleX = 1.5f
                        scaleY = 1.5f
                    }
                )
            }
            Text(
                stringResource(R.string.app_name), color = Color.White, fontFamily = ProFont,
                style = TextStyle(fontSize = if (compact) 32.sp else 44.sp, fontWeight = FontWeight.Medium, shadow = glow, letterSpacing = 0.5.sp),
                modifier = Modifier.stagger(1, visible, still)
            )
            Text(
                stringResource(R.string.intro_tagline), color = Color.White.copy(alpha = 0.92f), fontFamily = ProFont,
                style = TextStyle(fontSize = 17.sp, shadow = Shadow(Color(0x800B1440), Offset.Zero, 12f)),
                modifier = Modifier.stagger(2, visible, still)
            )
            Spacer(Modifier.height(gap))
            Text(
                stringResource(R.string.intro_styles_a) + " " + stringResource(R.string.intro_styles_b),
                color = Color.White, fontFamily = ProFont, textAlign = TextAlign.Center,
                style = TextStyle(fontSize = if (compact) 21.sp else 25.sp, fontWeight = FontWeight.Medium, shadow = glow),
                modifier = Modifier.stagger(3, visible, still).semantics { heading() }
            )
            Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max).stagger(4, visible, still),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StyleCard(AppStyle.PLAYFUL, style == AppStyle.PLAYFUL, still, compact, Modifier.weight(1f).fillMaxHeight()) { onStyle(AppStyle.PLAYFUL) }
                StyleCard(AppStyle.FOCUS, style == AppStyle.FOCUS, still, compact, Modifier.weight(1f).fillMaxHeight()) { onStyle(AppStyle.FOCUS) }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                stringResource(R.string.intro_styles_body), color = look.muted, fontFamily = ProFont, fontSize = 14.sp,
                textAlign = TextAlign.Center, modifier = Modifier.stagger(5, visible, still)
            )
        }
    }
}

/** One style's card: frosted glass in its own colours, with a soft glow round it. The picked one glows brighter and breathes. */
@Composable
private fun StyleCard(style: AppStyle, picked: Boolean, still: Boolean, compact: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val playful = style == AppStyle.PLAYFUL
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
    val glowColour = if (playful) Color(0xFF9BE7FF) else Color(0xFFC08BFF)
    val rim = if (playful) listOf(Color.White, Color(0xFF9BE7FF), Color.White) else listOf(Color(0xFFC49BFF), Color(0xFFFF8AD8), Color(0xFF7FD3F0))
    val fill = if (playful) listOf(Color(0xF2FFFBEA), Color(0xEBDDF4FF)) else listOf(Color(0xEB3A2C8C), Color(0xF21B1650))
    val ink = if (playful) Color(0xFF0B2A5B) else Color.White
    val body = if (playful) Color(0xFF2C4870) else Color(0xFFDCD6FF)
    val strength by animateFloatAsState(if (picked) 1f else 0.35f, if (still) tween(0) else tween(450), label = "cardGlow")
    val breath = if (still || !picked) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "breath").animateFloat(
        0.78f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "breathing"
    )
    Box(
        modifier
            .drawBehind {
                // The glow: the card's shape blurred outwards (Android 9 and up draw the blur).
                val g = strength * (breath?.value ?: 1f)
                val radius = 28.dp.toPx()
                drawIntoCanvas { canvas ->
                    val paint = Paint().also {
                        val p = it.asFrameworkPaint()
                        p.isAntiAlias = true
                        p.color = glowColour.copy(alpha = 0.85f * g).toArgb()
                        p.maskFilter = android.graphics.BlurMaskFilter(22.dp.toPx(), android.graphics.BlurMaskFilter.Blur.OUTER)
                    }
                    canvas.drawRoundRect(0f, 0f, size.width, size.height, radius, radius, paint)
                }
            }
            .clip(shape)
            .background(Brush.verticalGradient(fill))
            .border(if (picked) 2.dp else 1.dp, Brush.linearGradient(rim), shape)
            .selectable(selected = picked, role = Role.RadioButton, onClick = onPick)
            .padding(horizontal = 12.dp, vertical = if (compact) 12.dp else 18.dp)
            .graphicsLayer { alpha = if (picked) 1f else 0.9f },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)) {
            Icon(
                painterResource(if (playful) R.drawable.sym_gamepad else R.drawable.sym_rank_legend), null,
                tint = if (playful) Color(0xFF1D3B6E) else Color(0xFFF5DDFF), modifier = Modifier.size(if (compact) 26.dp else 34.dp)
            )
            Text(
                stringResource(if (playful) R.string.intro_pick_playful else R.string.intro_pick_pro), color = ink, fontFamily = ProFont,
                fontSize = if (compact) 20.sp else 25.sp, fontWeight = FontWeight.Medium
            )
            Text(
                stringResource(if (playful) R.string.intro_card_playful else R.string.intro_card_pro), color = body, fontFamily = ProFont,
                fontSize = if (compact) 12.sp else 14.sp, lineHeight = if (compact) 16.sp else 19.sp, textAlign = TextAlign.Center
            )
        }
        if (picked) Box(
            Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-8).dp).size(22.dp).clip(CircleShape)
                .background(if (playful) Color(0xFF1F64E0) else Color(0xFFFF8AD8)),
            contentAlignment = Alignment.Center
        ) { Icon(painterResource(R.drawable.sym_check), null, tint = Color.White, modifier = Modifier.size(16.dp)) }
    }
}

// ---------- Page 3: Why it matters ----------

@Composable
private fun MattersPage(look: Look, visible: Boolean, still: Boolean) {
    val body = painterResource(R.drawable.intro_body)
    val dots = remember { Animatable(if (still) 1f else 0f) }
    val lines = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(visible) {
        if (!visible || still) return@LaunchedEffect
        delay(250)
        dots.animateTo(1f, tween(900, easing = LinearEasing))
        lines.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    // Where the dots and the cards are on screen, for the thin lines between them.
    val spots = remember { mutableStateListOf<Offset?>(null, null, null, null) }
    val cards = remember { mutableStateListOf<Rect?>(null, null, null, null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val accent = look.accent
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.boundsInRoot().topLeft }) {
        PageColumn {
            BoxWithConstraints(
                Modifier.fillMaxWidth()
                    .height((androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.27f).coerceIn(160f, 260f).dp)
                    .stagger(0, visible, still)
                    .onGloballyPositioned { box ->
                        val r = box.boundsInRoot()
                        // The picture is square and centred.
                        val side = minOf(r.width, r.height)
                        val left = r.left + (r.width - side) / 2
                        IntroFacts.all.forEachIndexed { i, f ->
                            val spot = if (f.spotX != null && f.spotY != null) Offset(left + f.spotX * side, r.top + f.spotY * side) else null
                            if (spots[i] != spot) spots[i] = spot
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(body, null, Modifier.fillMaxHeight().aspectRatio(1f))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IntroFacts.all.chunked(2).forEachIndexed { r, row ->
                    Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEachIndexed { c, fact ->
                            val i = r * 2 + c
                            FactCard(
                                fact.text, fact.source, i, look, visible, still,
                                Modifier.weight(1f).stagger(1 + i, visible, still).onGloballyPositioned {
                                    val bounds = it.boundsInRoot()
                                    if (cards[i] != bounds) cards[i] = bounds
                                }
                            )
                        }
                    }
                }
            }
            Text(stringResource(R.string.intro_footnote), color = look.muted, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = ProFont, textAlign = TextAlign.Center)
            Words(IntroPage.MATTERS, look, visible, still, order = 5)
        }
        // Glowing dots on the body, one by one, each joined to its card by a thin line.
        Spacer(
            Modifier.fillMaxSize().clearAndSetSemantics {}.drawBehind {
                spots.forEachIndexed { i, spot ->
                    val card = cards[i] ?: return@forEachIndexed
                    if (spot == null) return@forEachIndexed
                    val appear = (dots.value * 3f - i).coerceIn(0f, 1f)
                    if (appear <= 0f) return@forEachIndexed
                    val p = spot - origin
                    val reach = lines.value
                    val ink = accent.copy(alpha = 0.55f)
                    val width = 1.dp.toPx()
                    val first = cards[0]
                    val second = cards[1]
                    if (reach > 0f) {
                        if (i < 2 || first == null || second == null) {
                            val target = Offset(card.center.x, card.top) - origin
                            drawLine(ink, p, Offset(p.x + (target.x - p.x) * reach, p.y + (target.y - p.y) * reach), width)
                        } else {
                            // Down the gap to the card's side, then a short step into it.
                            val y = card.top + 22.dp.toPx() - origin.y
                            val gap = Offset((first.right + second.left) / 2 - origin.x, y)
                            val edge = Offset((if (i % 2 == 0) card.right else card.left) - origin.x, y)
                            val a = (p - gap).getDistance()
                            val b = (gap - edge).getDistance()
                            val go = reach * (a + b)
                            if (go <= a) drawLine(ink, p, p + (gap - p) * (go / a), width)
                            else {
                                drawLine(ink, p, gap, width)
                                drawLine(ink, gap, gap + (edge - gap) * ((go - a) / b).coerceAtMost(1f), width)
                            }
                        }
                    }
                    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * appear), accent.copy(alpha = 0f)), p, 14.dp.toPx()), 14.dp.toPx(), p)
                    drawCircle(Color.White.copy(alpha = appear), 3.5.dp.toPx(), p)
                }
            }
        )
    }
}

/** One fact: a thin line icon that draws itself, the fact, and its source. */
@Composable
private fun FactCard(text: Int, source: Int, icon: Int, look: Look, visible: Boolean, still: Boolean, modifier: Modifier) {
    val drawn = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(visible) {
        if (visible && !still) {
            delay(400L + icon * 120L)
            drawn.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        }
    }
    val piece = remember { Path() }
    val measure = remember { PathMeasure() }
    val accent = look.accent
    Column(
        modifier
            .fillMaxHeight()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(look.glass)
            .semantics(mergeDescendants = true) {}
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Spacer(
            Modifier.size(28.dp).drawWithCache {
                val parts = lineIcon(icon, size)
                val pen = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    parts.forEach { part ->
                        measure.setPath(part, false)
                        piece.reset()
                        measure.getSegment(0f, measure.length * drawn.value, piece, true)
                        drawPath(piece, accent, style = pen)
                    }
                }
            }
        )
        Text(stringResource(text), color = look.text, fontSize = 14.sp, lineHeight = 19.sp, fontFamily = ProFont)
        Text(stringResource(source), color = look.muted, fontSize = 11.sp, lineHeight = 14.sp, fontFamily = ProFont)
    }
}

/** The four line icons, one path per stroke: a kidney, a head, a thermometer, a bowl. */
private fun lineIcon(which: Int, size: Size): List<Path> {
    val w = size.width
    val h = size.height
    return when (which) {
        0 -> listOf(Path().apply { // a kidney bean
            moveTo(w * 0.62f, h * 0.15f)
            cubicTo(w * 0.15f, h * 0.05f, w * 0.05f, h * 0.65f, w * 0.38f, h * 0.88f)
            cubicTo(w * 0.62f, h * 1.0f, w * 0.9f, h * 0.8f, w * 0.78f, h * 0.6f)
            cubicTo(w * 0.66f, h * 0.45f, w * 0.52f, h * 0.5f, w * 0.55f, h * 0.38f)
            cubicTo(w * 0.58f, h * 0.26f, w * 0.8f, h * 0.25f, w * 0.62f, h * 0.15f)
        })
        1 -> listOf(Path().apply { // a head in profile
            moveTo(w * 0.3f, h * 0.95f)
            lineTo(w * 0.3f, h * 0.75f)
            cubicTo(w * 0.1f, h * 0.65f, w * 0.1f, h * 0.15f, w * 0.5f, h * 0.08f)
            cubicTo(w * 0.85f, h * 0.05f, w * 0.95f, h * 0.35f, w * 0.85f, h * 0.48f)
            lineTo(w * 0.92f, h * 0.62f)
            lineTo(w * 0.82f, h * 0.66f)
            lineTo(w * 0.8f, h * 0.82f)
            lineTo(w * 0.6f, h * 0.82f)
            lineTo(w * 0.6f, h * 0.95f)
        })
        2 -> listOf( // a thermometer
            Path().apply {
                moveTo(w * 0.42f, h * 0.62f)
                lineTo(w * 0.42f, h * 0.15f)
                cubicTo(w * 0.42f, h * 0.02f, w * 0.58f, h * 0.02f, w * 0.58f, h * 0.15f)
                lineTo(w * 0.58f, h * 0.62f)
            },
            Path().apply { addOval(Rect(Offset(w * 0.32f, h * 0.6f), Size(w * 0.36f, h * 0.36f))) }
        )
        else -> listOf( // a bowl with steam
            Path().apply {
                moveTo(w * 0.1f, h * 0.5f)
                lineTo(w * 0.9f, h * 0.5f)
                cubicTo(w * 0.85f, h * 0.85f, w * 0.15f, h * 0.85f, w * 0.1f, h * 0.5f)
            },
            Path().apply {
                moveTo(w * 0.4f, h * 0.38f)
                cubicTo(w * 0.32f, h * 0.28f, w * 0.48f, h * 0.2f, w * 0.4f, h * 0.08f)
            },
            Path().apply {
                moveTo(w * 0.62f, h * 0.38f)
                cubicTo(w * 0.54f, h * 0.28f, w * 0.7f, h * 0.2f, w * 0.62f, h * 0.08f)
            }
        )
    }
}

// ---------- Page 4: The Mizu way ----------

@Composable
private fun WayPage(look: Look, visible: Boolean, still: Boolean, style: AppStyle) {
    val form = remember { Animatable(if (still) 1f else 0f) }
    val word = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(visible) {
        if (!visible || still) return@LaunchedEffect
        delay(200)
        form.animateTo(1f, tween(1700, easing = LinearEasing))
        word.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
    }
    Box(Modifier.fillMaxSize()) {
        Ripples(visible && !still)
        PageColumn {
            if (style == AppStyle.PLAYFUL) com.devinetech.mizu.ui.characters.CharacterCanvas(
                Buddies.byId("mizu"), 1f, Modifier.height(72.dp).stagger(0, visible, still)
            )
            Kanji({ form.value }, look.accent, look.text, Modifier.size(170.dp))
            Column(
                Modifier.graphicsLayer { alpha = word.value }.semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Mizu", color = look.text, fontSize = 40.sp, fontWeight = FontWeight.Light, fontFamily = ProFont)
                Text(stringResource(R.string.intro_kanji), color = look.muted, fontSize = 13.sp, fontFamily = ProFont)
            }
            Row(Modifier.stagger(1, visible, still), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    R.drawable.sym_drop to R.string.intro_hydrate,
                    R.drawable.sym_meals to R.string.intro_nourish,
                    R.drawable.sym_trend_up to R.string.intro_rise
                ).forEach { (icon, label) ->
                    Row(
                        Modifier.clip(CircleShape).background(look.glass).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        androidx.compose.material3.Icon(painterResource(icon), null, tint = look.text, modifier = Modifier.size(16.dp))
                        Text(stringResource(label), color = look.text, fontSize = 14.sp, fontFamily = ProFont)
                    }
                }
            }
            // The words sit on glass, so they read over the water.
            Box(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(look.glass).padding(18.dp)
            ) { Words(IntroPage.WAY, look, visible, still, order = 2) }
        }
    }
}

/** 水's four strokes on a 100 x 100 grid. */
private fun kanjiStrokes(s: Float): List<Path> = listOf(
    Path().apply { moveTo(50f * s, 8f * s); lineTo(50f * s, 86f * s); quadraticTo(50f * s, 94f * s, 42f * s, 90f * s) },
    Path().apply { moveTo(18f * s, 38f * s); lineTo(40f * s, 38f * s); quadraticTo(32f * s, 62f * s, 12f * s, 80f * s) },
    Path().apply { moveTo(82f * s, 24f * s); quadraticTo(72f * s, 38f * s, 58f * s, 46f * s) },
    Path().apply { moveTo(56f * s, 50f * s); quadraticTo(70f * s, 72f * s, 90f * s, 86f * s) }
)

/**
 * 水 forming: droplets fall into place along its strokes as [t] goes from 0 to about 0.75, then the
 * strokes themselves fade in and the drops fade out.
 */
@Composable
private fun Kanji(progress: () -> Float, water: Color, ink: Color, modifier: Modifier) {
    Spacer(
        modifier.clearAndSetSemantics {}.drawWithCache {
            val s = size.minDimension / 100f
            val strokes = kanjiStrokes(s)
            val measure = PathMeasure()
            // Points along the strokes, a few per stroke by length.
            val points = ArrayList<Offset>()
            strokes.forEach { p ->
                measure.setPath(p, false)
                val n = (measure.length / (9f * s)).toInt().coerceAtLeast(3)
                for (k in 0..n) points += measure.getPosition(measure.length * k / n)
            }
            val inkBrush = Brush.verticalGradient(listOf(water, ink))
            val pen = Stroke(7f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind {
            val t = progress()
            val strokeIn = ((t - 0.75f) / 0.25f).coerceIn(0f, 1f)
            points.forEachIndexed { i, target ->
                val start = i / points.size.toFloat() * 0.5f
                val f = ((t - start) / 0.3f).coerceIn(0f, 1f)
                if (f <= 0f) return@forEachIndexed
                val eased = 1f - (1f - f) * (1f - f)
                val y = -20f * s + (target.y + 20f * s) * eased
                drawCircle(water.copy(alpha = (1f - strokeIn) * 0.9f), 3.2f * s, Offset(target.x, y))
            }
            if (strokeIn > 0f) strokes.forEach { p -> drawPath(p, inkBrush, alpha = strokeIn, style = pen) }
            }
        }
    )
}

/** Slow ripples over page 4's water: an AGSL shader on Android 13 and up, simple rings before. */
@Composable
private fun Ripples(live: Boolean) {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(live) {
        if (!live) return@LaunchedEffect
        var start = 0L
        while (true) withFrameNanos { now ->
            if (start == 0L) start = now
            time = (now - start) / 1_000_000_000f
        }
    }
    val shader = remember { if (Build.VERSION.SDK_INT >= 33) runCatching { rippleShader() }.getOrNull() else null }
    Spacer(
        Modifier.fillMaxSize().clearAndSetSemantics {}.drawBehind {
            if (shader != null && Build.VERSION.SDK_INT >= 33) {
                val ok = runCatching {
                    shader.setFloatUniform("size", size.width, size.height)
                    shader.setFloatUniform("time", time)
                    drawRect(ShaderBrush(shader))
                }.isSuccess
                if (ok) return@drawBehind
            }
            // Rings that grow and fade, on a slow loop.
            for (k in 0 until 3) {
                val p = ((time / 6f) + k / 3f) % 1f
                drawCircle(
                    Color.White.copy(alpha = (1f - p) * 0.12f), size.width * (0.1f + p * 0.7f), Offset(size.width / 2, size.height * 0.32f),
                    style = Stroke(1.5.dp.toPx())
                )
            }
        }
    )
}

@androidx.annotation.RequiresApi(33)
private fun rippleShader() = android.graphics.RuntimeShader(
    """
    uniform float2 size;
    uniform float time;
    half4 main(float2 p) {
        float2 c = size * float2(0.5, 0.32);
        float d = distance(p, c);
        float w = sin(d * 0.045 - time * 1.6);
        float a = smoothstep(0.9, 1.0, w) * 0.10 * max(0.0, 1.0 - d / size.y);
        return half4(a, a, a, a);
    }
    """.trimIndent()
)
