package com.devinetech.mizu.ui.focus

import android.content.Context
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.CrewAvatar
import com.devinetech.mizu.data.CrewAvatars
import com.devinetech.mizu.data.CrewTier
import com.devinetech.mizu.data.CrewUnlock
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.crew
import com.devinetech.mizu.data.crewCollectedAt
import com.devinetech.mizu.data.crewDaysOf
import com.devinetech.mizu.data.crewUnlock
import com.devinetech.mizu.data.hasCrew
import com.devinetech.mizu.data.isNewCrew
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.shownVessel
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.ui.badges.BadgeShare
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Pro's Crew > Avatars: the 60 crystal avatars as a collection. A header with the count and a thin
 * bar, filter chips (All, Collected, Locked), and the six tiers, Recruit to Legend, each with its
 * count. Collected tiles show the avatar full; locked ones a frosted silhouette of the real picture
 * with "???" and how it unlocks. Tapping a collected one opens the showroom.
 */

/** Which avatars the grid shows. */
enum class CrewFilter { ALL, COLLECTED, LOCKED }

/**
 * [c] made readable as small text on Pro's glass: moved towards the theme's text colour just until
 * it reaches 4.5 to 1, so each avatar keeps its own hue (a pale signature colour gets darker in the
 * light theme, a deep one lighter in the dark).
 */
internal fun readableSignature(c: Color, dark: Boolean, ink: Color): Color {
    val ground = if (dark) Color(0x12FFFFFF).compositeOver(Color(0xFF1B3644)) else Color(0x9EFFFFFF).compositeOver(Color(0xFFC9DEFF))
    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return maxOf(la, lb) / minOf(la, lb)
    }
    var t = 0f
    var out = c
    while (contrast(out, ground) < 4.5f && t < 1f) {
        t += 0.05f
        out = lerp(c, ink, t)
    }
    return out
}

@Composable
private fun CrewAvatar.readableColour(): Color = readableSignature(Color(colour), MizuColors.isDark, MizuColors.Text)

@Composable
private fun CrewTier.title(): String = when (this) {
    CrewTier.RECRUIT -> stringResource(R.string.cc_tier_recruit)
    CrewTier.WARRIOR -> stringResource(R.string.cc_tier_warrior)
    CrewTier.SOLDIER -> stringResource(R.string.cc_tier_soldier)
    CrewTier.SAMURAI -> stringResource(R.string.cc_tier_samurai)
    CrewTier.SHOGUN -> stringResource(R.string.cc_tier_shogun)
    CrewTier.LEGEND -> stringResource(R.string.cc_tier_legend)
}

/** How a locked tile says it unlocks. */
@Composable
private fun CrewUnlock.text(): String = when (this) {
    CrewUnlock.Collected -> ""
    CrewUnlock.Today -> stringResource(R.string.cc_unlock_today)
    is CrewUnlock.GoalDay -> stringResource(R.string.cc_unlock_goal_day, n)
    is CrewUnlock.Streak -> stringResource(R.string.cc_unlock_streak, days)
    is CrewUnlock.Plan -> stringResource(R.string.cc_unlock_plan, plan.label)
}

/** The collection, as rows of a LazyColumn (Crew's list). */
internal fun LazyListScope.crewCollection(
    data: AppData, filter: CrewFilter, onFilter: (CrewFilter) -> Unit, onOpen: (CrewAvatar) -> Unit
) {
    val owned = CrewAvatars.all.count { data.hasCrew(it) }
    item(key = "crew_header") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text("$owned", style = focusNumber(36), color = MizuColors.Text)
                Text(
                    " / ${CrewAvatars.all.size} " + stringResource(R.string.pro_crew_collected), color = MizuColors.Muted,
                    fontSize = 15.sp, modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            ThinProgress(owned / CrewAvatars.all.size.toFloat())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CrewFilter.entries.forEach { f ->
                    val on = f == filter
                    val label = stringResource(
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
                            .semantics { contentDescription = label + if (on) ", selected" else "" }
                            .heightIn(min = 40.dp)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) { Text(label, color = if (on) MizuColors.Text else MizuColors.Muted, fontSize = 14.sp) }
                }
            }
        }
    }
    CrewTier.entries.forEach { tier ->
        val inTier = CrewAvatars.all.filter { it.tier == tier }
        val shown = inTier.filter {
            when (filter) {
                CrewFilter.ALL -> true
                CrewFilter.COLLECTED -> data.hasCrew(it)
                CrewFilter.LOCKED -> !data.hasCrew(it)
            }
        }
        if (shown.isEmpty()) return@forEach
        item(key = "tier_${tier.name}") {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                Text(tier.title(), color = MizuColors.Text, fontSize = 18.sp, modifier = Modifier.weight(1f).semantics { heading() })
                Text(stringResource(R.string.cc_tier_count, inTier.count { data.hasCrew(it) }, inTier.size), color = MizuColors.Muted, fontSize = 14.sp)
            }
        }
        shown.chunked(3).forEachIndexed { r, row ->
            item(key = "tier_${tier.name}_$r") {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { CrewTile(it, data, Modifier.weight(1f).fillMaxHeight()) { onOpen(it) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** One tile: collected (the avatar, its name and rarity), or locked (a frosted silhouette and "???"). */
@Composable
private fun CrewTile(avatar: CrewAvatar, data: AppData, modifier: Modifier, onOpen: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val owned = data.hasCrew(avatar)
    val vessel = remember(avatar.id) { Vessels.forBuddy(avatar.buddyId) }
    val active = owned && data.shownVessel().crew.id == avatar.id
    val hasPicture = remember(avatar.id) { CrewImages.has(context, avatar) }
    val rarity = stringResource(avatar.rarity.nameRes)
    val name = if (owned) avatar.name else stringResource(R.string.cc_hidden_name)
    val unlock = data.crewUnlock(avatar).text()
    val status = when {
        owned && !hasPicture -> stringResource(R.string.cc_arriving)
        owned -> rarity
        !hasPicture -> stringResource(R.string.cc_arriving)
        else -> unlock
    }
    val spoken = listOfNotNull(
        name, if (owned) rarity else null,
        stringResource(if (owned) R.string.cc_state_collected else R.string.cc_state_locked),
        if (active) stringResource(R.string.cc_state_active) else null,
        if (!owned) unlock else null
    ).joinToString(", ")
    val accent = MizuColors.Accent
    Surface(
        onClick = onOpen,
        enabled = owned,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = spoken
            role = Role.Button
        },
        shape = MizuShapes.Card,
        color = if (active) MizuColors.CardHi else MizuColors.Card,
        border = if (active) BorderStroke(1.5.dp, accent) else null
    ) {
        Box {
            Column(
                Modifier.padding(10.dp).clearAndSetSemantics {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CrewFill(vessel, if (owned) 1f else 0f, null, Modifier.fillMaxWidth(0.92f), live = false, locked = !owned)
                Text(
                    name, color = if (owned) MizuColors.Text else MizuColors.Muted, fontSize = 13.sp,
                    textAlign = TextAlign.Center, maxLines = 2, lineHeight = 16.sp
                )
                Text(
                    status, color = if (owned && hasPicture) avatar.readableColour() else MizuColors.Muted,
                    fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp
                )
                if (active) Text(stringResource(R.string.cc_active), color = MizuColors.Link, fontSize = 12.sp)
            }
            // "New": collected and not seen yet.
            if (data.isNewCrew(avatar)) Box(
                Modifier.align(Alignment.TopEnd).padding(10.dp).size(9.dp).clip(CircleShape).background(accent)
            )
        }
    }
}

/** The phone's tilt, smoothed, from -1 to 1 on each axis, for a gentle parallax. Still with Remove animations. */
@Composable
internal fun rememberTilt(still: Boolean): State<Offset> {
    val context = LocalContext.current
    val tilt = remember { mutableStateOf(Offset.Zero) }
    if (!still) LifecycleResumeEffect(Unit) {
        val sensors = context.getSystemService(SensorManager::class.java)
        val sensor = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            private var x = 0f
            private var y = 0f
            override fun onSensorChanged(event: SensorEvent) {
                x += (event.values[0] - x) * 0.08f
                y += (event.values[1] - y) * 0.08f
                tilt.value = Offset(
                    (-x / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f),
                    ((y - 6f) / SensorManager.GRAVITY_EARTH).coerceIn(-1f, 1f)
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) sensors?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose { sensors?.unregisterListener(listener) }
    }
    return tilt
}

/**
 * The showroom: one collected avatar, big, on the atmosphere backdrop with a glow in its colour.
 * It floats gently and leans with the phone. Swipe for the rest of the collected crew.
 */
@Composable
fun CrewShowroom(
    data: AppData, start: CrewAvatar, onSetActive: (CrewAvatar) -> Unit, onSeen: (CrewAvatar) -> Unit, onClose: () -> Unit
) {
    val crew = remember(data.collected) { CrewAvatars.all.filter { data.hasCrew(it) } }
    if (crew.isEmpty()) return
    val pager = rememberPagerState(initialPage = crew.indexOf(start).coerceAtLeast(0)) { crew.size }
    LaunchedEffect(pager.currentPage) { crew.getOrNull(pager.currentPage)?.let(onSeen) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ShowroomContent(data, crew, pager.currentPage, onSetActive, onClose) { page ->
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth()) { i -> page(crew[i]) }
        }
    }
}

/** The showroom without its window, so screenshot tests can draw it. */
@Composable
fun ShowroomContent(
    data: AppData,
    crew: List<CrewAvatar>,
    current: Int,
    onSetActive: (CrewAvatar) -> Unit,
    onClose: () -> Unit,
    pages: @Composable (page: @Composable (CrewAvatar) -> Unit) -> Unit
) {
    val still = rememberReduceMotion()
    val tilt by rememberTilt(still)
    val float = if (still) null else rememberInfiniteTransition(label = "float").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse), label = "bob"
    )
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val shown = crew.getOrNull(current) ?: return
    val active = data.shownVessel().crew.id == shown.id
    val streakText = stringResource(R.string.cal_card_streak, data.streak().days)
    val tierText = shown.tier.title() + " · " + stringResource(shown.rarity.nameRes)
    Box(Modifier.fillMaxSize().mizuBackdrop()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            pages { avatar ->
                val glow = Color(avatar.colour)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .drawBehind {
                            drawCircle(
                                Brush.radialGradient(listOf(glow.copy(alpha = 0.45f), glow.copy(alpha = 0f)), center, size.minDimension * 0.55f),
                                size.minDimension * 0.55f, center
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CrewFill(
                        Vessels.forBuddy(avatar.buddyId), 1f, avatar.name,
                        Modifier
                            .size(260.dp)
                            .graphicsLayer {
                                // A slow float, and a little lean with the phone.
                                translationY = (float?.value ?: 0f) * 6.dp.toPx() + tilt.y * 8.dp.toPx()
                                translationX = tilt.x * 10.dp.toPx()
                                rotationY = tilt.x * 6f
                            },
                        live = false
                    )
                }
            }
            Text(shown.name, color = MizuColors.Text, fontSize = 28.sp, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Text(tierText, color = MizuColors.Muted, fontSize = 15.sp)
            Box(Modifier.width(56.dp).height(2.dp).clip(MizuShapes.Pill).background(Color(shown.colour)))
            if (shown.lore != 0) Text(
                stringResource(shown.lore), color = MizuColors.Text, fontSize = 17.sp, lineHeight = 24.sp,
                textAlign = TextAlign.Center
            )
            val at = data.crewCollectedAt(shown)
            Text(
                if (at != null && at > 0L) stringResource(
                    R.string.cc_collected_on,
                    Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
                        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))
                ) else stringResource(R.string.cc_collected_early),
                color = MizuColors.Muted, fontSize = 14.sp
            )
            Text(stringResource(R.string.cc_days_with, data.crewDaysOf(shown)), color = MizuColors.Muted, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            if (active) Text(stringResource(R.string.cc_active), color = MizuColors.Link, fontSize = 15.sp)
            else Button(
                onClick = { onSetActive(shown) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Pill,
                colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
            ) { Text(stringResource(R.string.cc_set_active), fontSize = 16.sp) }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val intent = runCatching {
                            withContext(Dispatchers.IO) {
                                BadgeShare.prepare(context, CrewCard.render(context, shown, tierText, streakText), shown.name, "mizu-crew")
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

/** The 1080 × 1350 card shared from the showroom: the avatar, its name, tier and the streak. */
object CrewCard {
    const val WIDTH = 1080
    const val HEIGHT = 1350

    fun render(context: Context, avatar: CrewAvatar, tierText: String, streakText: String): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val bg = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, HEIGHT.toFloat(), intArrayOf(0xFF2E5566.toInt(), 0xFF1B3644.toInt(), 0xFF0E1C25.toInt()), null,
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bg)
        val glow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                WIDTH / 2f, 560f, 460f, intArrayOf((0x73 shl 24) or (avatar.colour.toInt() and 0xFFFFFF), 0), null,
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(WIDTH / 2f, 560f, 460f, glow)
        val picture = CrewImages.loadNow(context, avatar.id, 1024) ?: CrewImages.placeholder(1024, dark = true)
        val box = android.graphics.RectF(190f, 140f, WIDTH - 190f, 140f + 700f)
        val scale = minOf(box.width() / picture.width, box.height() / picture.height)
        val w = picture.width * scale
        val h = picture.height * scale
        canvas.drawBitmap(
            picture, null,
            android.graphics.RectF(box.centerX() - w / 2, box.bottom - h, box.centerX() + w / 2, box.bottom),
            android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
        )
        val font = runCatching { androidx.core.content.res.ResourcesCompat.getFont(context, R.font.inter) }.getOrNull()
        fun text(size: Float, colour: Int, weight: Int) = android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font
            textSize = size
            color = colour
            textAlign = android.graphics.Paint.Align.CENTER
            runCatching { fontVariationSettings = "'wght' $weight" }
        }
        canvas.drawText(avatar.name, WIDTH / 2f, 960f, text(76f, 0xFFEAF3F7.toInt(), 400))
        canvas.drawText(tierText, WIDTH / 2f, 1030f, text(38f, 0xFFC8D8E0.toInt(), 400))
        val line = android.graphics.Paint().apply { color = avatar.colour.toInt() }
        canvas.drawRoundRect(android.graphics.RectF(WIDTH / 2f - 60f, 1066f, WIDTH / 2f + 60f, 1072f), 3f, 3f, line)
        canvas.drawText(streakText, WIDTH / 2f, 1150f, text(44f, 0xFF7FD3F0.toInt(), 400))
        canvas.drawText("Mizu", WIDTH / 2f, HEIGHT - 80f, text(40f, 0xFFEAF3F7.toInt(), 500))
        return bitmap
    }
}
