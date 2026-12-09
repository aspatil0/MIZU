package com.devinetech.mizu.ui.calendar

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CalendarDay
import com.devinetech.mizu.data.CalendarMode
import com.devinetech.mizu.data.DayState
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.calendarDays
import com.devinetech.mizu.data.calendarLevel
import com.devinetech.mizu.data.calendarMonth
import com.devinetech.mizu.data.calendarWeek
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isFocus
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.data.kcal
import com.devinetech.mizu.data.leadingBlanks
import com.devinetech.mizu.data.monthSummary
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.quoteIndex
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.timeLabel
import com.devinetech.mizu.data.today
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.ui.badges.BadgeShare
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.SegmentedTabs
import com.devinetech.mizu.ui.focus.ProgressRing
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.focus.CrewFill
import com.devinetech.mizu.ui.focus.heroVessel
import com.devinetech.mizu.ui.focus.rememberReduceMotion
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.ProFont
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max

/** How many months back the calendar can be swiped. */
private const val MONTHS = 24

/**
 * The calendar's colours. Pro's follow its theme; Playful's are a fixed deep purple (a kid look,
 * the same in light and dark). [chainStart] to [chainEnd] runs along each chain.
 */
private class Look(
    val bgTop: Color, val bgBottom: Color, val card: Color, val text: Color, val muted: Color,
    val chainStart: Color, val chainEnd: Color, val empty: Color, val emptyText: Color, val future: Color,
    val today: Color, val ink: Color, val sparkles: Boolean = false
)

@Composable
private fun look(pro: Boolean): Look = if (pro) {
    // Calm Pro: the app's own gradient behind, glass cards, white bubbles and water-blue chains.
    val dark = MizuColors.isDark
    if (dark) Look(
        MizuColors.BgTop, MizuColors.BgBottom, MizuColors.Card, MizuColors.Text, MizuColors.Muted,
        Color(0xFF4FB6E0), Color(0xFF7FD3F0), Color(0x1AFFFFFF), MizuColors.Muted, MizuColors.Muted,
        MizuColors.Text, Color(0xFF0D2340)
    ) else Look(
        MizuColors.BgTop, MizuColors.BgBottom, MizuColors.Card, MizuColors.Text, MizuColors.Muted,
        Color(0xFF2F7BFF), Color(0xFF5AB8FF), Color(0x8CFFFFFF), MizuColors.Muted, MizuColors.Muted,
        MizuColors.Text, Color(0xFF0D2340)
    )
} else Look(
    Color(0xFF1A1240), Color(0xFF241A5C), Color(0x33FFFFFF), Color(0xFFFFFFFF), Color(0xFFCFC6F5),
    Color(0xFF6C4BFF), Color(0xFFB9A6FF), Color(0xFF2E2470), Color(0xFFCFC6F5), Color(0xFFA99BE0),
    Color(0xFFFFFFFF), Color(0xFF1A1240), sparkles = true
)

/** Dark or white, whichever reads better on [c] (at least 4.5:1 either way at the worst point). */
private fun Look.numberOn(c: Color): Color {
    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return max(la, lb) / minOf(la, lb)
    }
    return if (contrast(Color.White, c) >= contrast(ink, c)) Color.White else ink
}

/** A day's colour along its chain: darker at the start, lighter at the latest day. */
private fun Look.chainColor(day: CalendarDay): Color =
    lerp(chainStart, chainEnd, if (day.run <= 1) 1f else day.runIndex / (day.run - 1f))

/** What the calendar can do: go back, change the quotes setting, and remember the mode. */
class CalendarActions(val onBack: () -> Unit = {}, val onShowQuotes: (Boolean) -> Unit = {})

/**
 * The Streak Calendar, in both styles. Month (a grid of day bubbles joined into chains), Week
 * (seven big bubbles and their water) and Day (a ring and the log). The record card shows the
 * best streak with the active buddy (Playful) or vessel and a discipline quote (Pro).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreakCalendarScreen(
    data: AppData, actions: CalendarActions, startView: Int = 2, startMode: CalendarMode = CalendarMode.WATER
) {
    val pro = data.isFocus
    val look = look(pro)
    val today = data.today()
    var view by rememberSaveable { mutableIntStateOf(startView) }
    var mode by rememberSaveable { mutableStateOf(startMode) }
    var openDay by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable { mutableStateOf(today.toString()) }

    // Pro sits on the app's own gradient (with its clouds or fog); Playful on its night violet.
    val backdrop = if (pro) Modifier.mizuBackdrop() else Modifier.background(Brush.verticalGradient(listOf(look.bgTop, look.bgBottom)))
    Box(Modifier.fillMaxSize().then(backdrop)) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TopBar(data, look, mode, { mode = it }, actions)
            val tabs = listOf(stringResource(R.string.cal_day), stringResource(R.string.cal_week), stringResource(R.string.cal_month))
            // Pro's tabs match the app; Playful's take the calendar's night-violet colours.
            if (pro) SegmentedTabs(tabs, view, { view = it })
            else SegmentedTabs(tabs, view, { view = it }, track = look.empty, picked = look.chainEnd, onPicked = look.ink, other = look.muted)
            when (view) {
                0 -> DayView(data, look, LocalDate.parse(selected), mode, onDay = { selected = it.toString() })
                1 -> WeekView(data, look, LocalDate.parse(selected), mode) { openDay = it.toString() }
                else -> MonthView(data, look, mode) {
                    selected = it.toString()
                    openDay = it.toString()
                }
            }
            RecordCard(data, look, mode)
            Spacer(Modifier.height(8.dp))
        }
    }
    openDay?.let { day ->
        ModalBottomSheet(onDismissRequest = { openDay = null }, containerColor = MizuColors.Sheet) {
            DaySheet(data, LocalDate.parse(day))
        }
    }
}

// ---------- The top bar ----------

@Composable
private fun TopBar(data: AppData, look: Look, mode: CalendarMode, onMode: (CalendarMode) -> Unit, actions: CalendarActions) {
    var modes by remember { mutableStateOf(false) }
    var more by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = actions.onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = look.text)
        }
        Box(Modifier.weight(1f)) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.DropdownList) { modes = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    modeTitle(mode), color = look.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
                Icon(Icons.Filled.ArrowDropDown, stringResource(R.string.cal_change_mode), tint = look.text)
            }
            DropdownMenu(expanded = modes, onDismissRequest = { modes = false }) {
                CalendarMode.entries.forEach { m ->
                    DropdownMenuItem(text = { Text(modeTitle(m)) }, onClick = {
                        onMode(m)
                        modes = false
                    })
                }
            }
        }
        Box {
            IconButton(onClick = { more = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.cal_more), tint = look.text) }
            DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                if (data.isFocus) DropdownMenuItem(
                    text = { Text(stringResource(R.string.cal_show_quotes)) },
                    trailingIcon = { Switch(checked = data.showQuotes, onCheckedChange = null) },
                    onClick = { actions.onShowQuotes(!data.showQuotes) }
                )
                DropdownMenuItem(text = { Text(stringResource(R.string.cal_counts)) }, onClick = { more = false }, enabled = false)
            }
        }
    }
}

@Composable
private fun modeTitle(mode: CalendarMode): String = stringResource(
    when (mode) {
        CalendarMode.WATER -> R.string.cal_mode_water
        CalendarMode.MEALS -> R.string.cal_mode_meals
        CalendarMode.BOTH -> R.string.cal_mode_both
    }
)

// ---------- Month ----------

@Composable
private fun MonthView(data: AppData, look: Look, mode: CalendarMode, onTap: (LocalDate) -> Unit) {
    val thisMonth = YearMonth.from(data.today())
    val pager = rememberPagerState(initialPage = MONTHS - 1) { MONTHS }
    val scope = rememberCoroutineScope()
    val locale = Locale.getDefault()
    val month = thisMonth.minusMonths((MONTHS - 1 - pager.currentPage).toLong())
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }, enabled = pager.currentPage > 0) {
                Icon(Icons.Filled.KeyboardArrowLeft, stringResource(R.string.cal_prev_month), tint = look.text)
            }
            Text(
                month.month.getDisplayName(TextStyle.FULL, locale) + " " + month.year, color = look.text,
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }, enabled = pager.currentPage < MONTHS - 1) {
                Icon(Icons.Filled.KeyboardArrowRight, stringResource(R.string.cal_next_month), tint = look.text)
            }
        }
        // Monday to Sunday.
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            (1..7).forEach { d ->
                Text(
                    java.time.DayOfWeek.of(d).getDisplayName(TextStyle.NARROW, locale), color = look.muted, fontSize = 12.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            val shown = thisMonth.minusMonths((MONTHS - 1 - page).toLong())
            MonthGrid(data, look, shown, mode, onTap)
        }
    }
}

/** The month as rows of seven day bubbles. The chain draws in from left to right as it appears. */
@Composable
private fun MonthGrid(data: AppData, look: Look, month: YearMonth, mode: CalendarMode, onTap: (LocalDate) -> Unit) {
    val days = remember(data, month, mode) { data.calendarMonth(month, mode) }
    val still = rememberReduceMotion()
    val reveal = remember(month, mode) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(month, mode) { if (!still) reveal.animateTo(1f, tween(900, easing = LinearEasing)) }
    val cells: List<CalendarDay?> = List(month.leadingBlanks()) { null } + days
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        cells.chunked(7).forEach { row ->
            val padded = row + List(7 - row.size) { null }
            BubbleRow(padded, look, total = days.size, reveal = { reveal.value }, onTap = onTap)
        }
    }
}

/**
 * Seven cells: day bubbles, with the chain's capsule bridges between neighbouring complete days.
 * [reveal] (0 to 1) brings the month's days in, in order, so the chain draws from left to right.
 */
@Composable
private fun BubbleRow(
    cells: List<CalendarDay?>, look: Look, total: Int, reveal: () -> Float, onTap: (LocalDate) -> Unit, tall: Boolean = false,
    order: (CalendarDay) -> Int = { it.date.dayOfMonth - 1 }
) {
    fun shown(day: CalendarDay) = (reveal() * total - order(day)).coerceIn(0f, 1f)
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                val cell = size.width / 7
                val bubble = minOf(cell * 0.84f, size.height * 0.84f)
                val bridge = bubble * 0.56f
                for (i in 0 until 6) {
                    val a = cells[i] ?: continue
                    val b = cells[i + 1] ?: continue
                    if (a.state != DayState.COMPLETE || b.state != DayState.COMPLETE) continue
                    val t = shown(b)
                    if (t <= 0f) continue
                    val x0 = cell * (i + 0.5f)
                    val x1 = x0 + cell * t
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(look.chainColor(a), look.chainColor(b)), startX = x0, endX = x0 + cell),
                        Offset(x0, size.height / 2 - bridge / 2), Size(x1 - x0, bridge), CornerRadius(bridge / 2)
                    )
                }
            }
    ) {
        cells.forEach { day ->
            Box(
                Modifier.weight(1f).aspectRatio(if (tall) 0.9f else 1f),
                contentAlignment = Alignment.Center
            ) { if (day != null) Bubble(day, look, { shown(day) }, onTap) }
        }
    }
}

/** One day: a filled bubble when complete, half-filled when partial, dim when missed, a number to come. */
@Composable
private fun Bubble(day: CalendarDay, look: Look, shown: () -> Float, onTap: (LocalDate) -> Unit) {
    val label = bubbleLabel(day)
    val chain = look.chainColor(day)
    val numberColor = when (day.state) {
        DayState.COMPLETE -> look.numberOn(chain)
        DayState.PARTIAL -> look.text // reads on both the water and the empty half
        DayState.FUTURE -> look.future
        DayState.MISSED -> look.emptyText
    }
    val density = LocalDensity.current
    val still = rememberReduceMotion()
    val sparkle = remember { Animatable(0f) }
    val grows = look.sparkles && day.isToday && day.state == DayState.COMPLETE
    LaunchedEffect(grows) {
        if (grows && !still) {
            kotlinx.coroutines.delay(800) // after the chain has drawn in
            sparkle.animateTo(1f, tween(900))
        }
    }
    val star = remember { Path() }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .semantics(mergeDescendants = true) {
                contentDescription = label
                role = Role.Button
            }
            .clickable(enabled = day.state != DayState.FUTURE) { onTap(day.date) }
            .drawBehind {
                val d = minOf(size.width, size.height) * 0.84f
                val r = d / 2
                val c = center
                val t = shown()
                when (day.state) {
                    DayState.FUTURE -> Unit
                    DayState.COMPLETE -> {
                        drawCircle(look.empty, r, c)
                        drawCircle(chain.copy(alpha = t), r, c)
                    }
                    DayState.MISSED -> drawCircle(look.empty, r, c)
                    DayState.PARTIAL -> {
                        drawCircle(look.empty, r, c)
                        if (day.level > 0f) {
                            // Water level: filled from the bottom.
                            val top = c.y + r - d * day.level
                            clipRect(top = top) { drawCircle(look.chainStart.copy(alpha = 0.55f), r, c) }
                        }
                    }
                }
                if (day.isToday) drawCircle(look.today, r + 3.dp.toPx(), c, style = Stroke(2.dp.toPx()))
                val s = sparkle.value
                if (s > 0f && s < 1f) for (k in 0 until 6) {
                    val a = Math.toRadians(k * 60.0 - 90.0)
                    val dist = r + 4.dp.toPx() + s * 10.dp.toPx()
                    val p = Offset(c.x + kotlin.math.cos(a).toFloat() * dist, c.y + kotlin.math.sin(a).toFloat() * dist)
                    val k2 = 4.dp.toPx() * (1f - s * 0.5f)
                    star.rewind()
                    star.moveTo(p.x, p.y - k2); star.lineTo(p.x + k2 * 0.3f, p.y - k2 * 0.3f); star.lineTo(p.x + k2, p.y)
                    star.lineTo(p.x + k2 * 0.3f, p.y + k2 * 0.3f); star.lineTo(p.x, p.y + k2); star.lineTo(p.x - k2 * 0.3f, p.y + k2 * 0.3f)
                    star.lineTo(p.x - k2, p.y); star.lineTo(p.x - k2 * 0.3f, p.y - k2 * 0.3f); star.close()
                    drawPath(star, Color(0xFFFFE28A).copy(alpha = 1f - s))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // The number never outgrows its bubble, even with very large text: the grid keeps 7 columns.
        val size = with(density) { minOf(14.sp.toPx(), maxWidth.toPx() * 0.36f).toSp() }
        Text(
            day.date.dayOfMonth.toString(), color = numberColor, fontSize = size,
            fontWeight = if (day.isToday || day.state == DayState.COMPLETE) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1, modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

/** "December 14, goal complete, part of a 12-day streak". */
@Composable
private fun bubbleLabel(day: CalendarDay): String {
    val date = day.date.format(DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()))
    val state = stringResource(
        when (day.state) {
            DayState.COMPLETE -> R.string.cal_state_complete
            DayState.PARTIAL -> R.string.cal_state_partial
            DayState.MISSED -> R.string.cal_state_missed
            DayState.FUTURE -> R.string.cal_state_future
        }
    )
    val parts = mutableListOf(date, state)
    if (day.state == DayState.COMPLETE && day.run > 1) parts += stringResource(R.string.cal_state_chain, day.run)
    if (day.isToday) parts += stringResource(R.string.cal_state_today)
    return parts.joinToString(", ")
}

// ---------- Week ----------

@Composable
private fun WeekView(data: AppData, look: Look, anchor: LocalDate, mode: CalendarMode, onTap: (LocalDate) -> Unit) {
    val week = remember(data, anchor, mode) { data.calendarWeek(anchor, mode) }
    val locale = Locale.getDefault()
    val still = rememberReduceMotion()
    val reveal = remember(anchor, mode) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(anchor, mode) { if (!still) reveal.animateTo(1f, tween(600, easing = LinearEasing)) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            week.forEach {
                Text(
                    it.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale), color = look.muted, fontSize = 12.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                )
            }
        }
        BubbleRow(week, look, total = 7, reveal = { reveal.value }, onTap = onTap, tall = true, order = { d -> week.indexOf(d) })
        // A mini bar of the day's water under each bubble.
        Row(Modifier.fillMaxWidth().height(64.dp).clearAndSetSemantics {}, verticalAlignment = Alignment.Bottom) {
            week.forEach { day ->
                val level = if (day.state == DayState.FUTURE) 0f else data.calendarLevel(day.date, CalendarMode.WATER)
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.width(10.dp).fillMaxHeight(level.coerceAtLeast(0.04f))
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (day.state == DayState.COMPLETE) look.chainColor(day) else look.empty)
                    )
                }
            }
        }
    }
}

// ---------- Day ----------

@Composable
private fun DayView(data: AppData, look: Look, date: LocalDate, mode: CalendarMode, onDay: (LocalDate) -> Unit) {
    val today = data.today()
    val log = data.days[date.toString()]
    val level = data.calendarLevel(date, mode)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onDay(date.minusDays(1)) }) {
                Icon(Icons.Filled.KeyboardArrowLeft, stringResource(R.string.cal_prev_day), tint = look.text)
            }
            Text(
                date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())), color = look.text,
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onDay(date.plusDays(1)) }, enabled = date < today) {
                Icon(Icons.Filled.KeyboardArrowRight, stringResource(R.string.cal_next_day), tint = look.text)
            }
        }
        Box(contentAlignment = Alignment.Center) {
            ProgressRing(level, Modifier.size(200.dp), stroke = 14.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Text("${(level * 100).toInt()} %", style = focusNumber(36), color = look.text)
                Text(formatMl(log?.hydrationMl ?: 0) + " ml", color = look.muted, fontSize = 14.sp)
            }
        }
        DayLogList(data, date, look)
    }
}

/** The day's drinks and meals, by time. */
@Composable
private fun DayLogList(data: AppData, date: LocalDate, look: Look) {
    val log = data.days[date.toString()]
    val zone = ZoneId.systemDefault()
    val kid = data.profile?.isKid == true
    if (log == null || (log.water.isEmpty() && log.meals.isEmpty())) {
        Text(stringResource(R.string.cal_nothing), color = look.muted, fontSize = 14.sp)
        return
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        log.water.forEach { w ->
            val time = timeLabel(Instant.ofEpochMilli(w.time).atZone(zone).toLocalTime())
            LogLine(time, formatMl(w.ml) + " ml", look)
        }
        log.meals.forEach { m ->
            val time = timeLabel(Instant.ofEpochMilli(m.time).atZone(zone).toLocalTime())
            // Kid mode never shows calories.
            LogLine(time, stringResource(m.type.nameRes) + " · " + m.name + if (kid) "" else " · ${m.kcal} kcal", look)
        }
    }
}

@Composable
private fun LogLine(time: String, text: String, look: Look) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(look.card).padding(12.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(time, color = look.muted, fontSize = 13.sp, modifier = Modifier.width(72.dp))
        Text(text, color = look.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}

/** The bottom sheet for a tapped day: its totals and its log. Uses the app's own colours. */
@Composable
internal fun DaySheet(data: AppData, date: LocalDate) {
    val log = data.days[date.toString()]
    val kid = data.profile?.isKid == true
    val mealsLogged = MealType.entries.count { t -> log?.meals?.any { it.type == t } == true }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())), color = MizuColors.Text,
            fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() }
        )
        Text(
            stringResource(R.string.cal_sheet_water, formatMl(log?.hydrationMl ?: 0), formatMl(log?.waterGoalMl ?: 0)),
            color = MizuColors.Text, fontSize = 16.sp
        )
        Text(
            if (kid) stringResource(R.string.focus_meals_kid, mealsLogged)
            else stringResource(R.string.focus_meals_summary, mealsLogged, formatMl(log?.kcal ?: 0)),
            color = MizuColors.Muted, fontSize = 15.sp
        )
        DayLogList(data, date, sheetLook(look(data.isFocus)))
    }
}

/** [base] with the app's card colours, for the bottom sheet (which isn't on the calendar's background). */
@Composable
private fun sheetLook(base: Look) = Look(
    MizuColors.Card, MizuColors.Card, MizuColors.Inset, MizuColors.Text, MizuColors.Muted,
    base.chainStart, base.chainEnd, base.empty, base.emptyText, base.future, base.today, base.ink
)

// ---------- The record card ----------

@Composable
private fun RecordCard(data: AppData, look: Look, mode: CalendarMode) {
    val best = data.bestStreak()
    val streak = data.streak()
    val month = YearMonth.from(data.today())
    val summary = remember(data, mode) { data.monthSummary(month, mode) }
    val percent = summary.percent ?: 0
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(look.card)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (data.isFocus) {
                CrewFill(data.heroVessel(), percent / 100f, description = null, modifier = Modifier.width(76.dp), live = false)
            } else {
                PlayfulBuddy(data, streak.doneToday)
            }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.cal_record), color = look.muted, fontSize = 13.sp)
                Text(pluralStringResource(R.plurals.cal_days, best, best), color = look.text, style = focusNumber(34).copy(fontFamily = HeadingFont))
                Text(
                    stringResource(R.string.cal_current, streak.days) + "  ·  " +
                        (summary.percent?.let { stringResource(R.string.cal_month_percent, it) } ?: stringResource(R.string.insights_none)),
                    color = look.muted, fontSize = 13.sp
                )
            }
        }
        if (data.isFocus) {
            if (data.showQuotes) Quote(data, look, streak.days)
        } else {
            Text(playfulLine(data, streak.days), color = look.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp)
        }
    }
}

/** The active buddy, celebrating, on a small painted scene; waiting if today isn't done after 6 pm. */
@Composable
private fun PlayfulBuddy(data: AppData, doneToday: Boolean) {
    val buddy = data.todayBuddy()
    val waiting = !doneToday && LocalTime.now().hour >= 18
    Box(
        Modifier
            .size(width = 92.dp, height = 100.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF8EC9FF), Color(0xFFC9E8FF), Color(0xFF7FD3B5))))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.BottomCenter
    ) {
        CharacterCanvas(buddy, 1f, Modifier.padding(6.dp).fillMaxSize(), mood = if (waiting) Mood.NORMAL else Mood.HAPPY)
    }
}

@Composable
private fun playfulLine(data: AppData, days: Int): String {
    val name = data.todayBuddy().name
    return when {
        days > 1 -> stringResource(R.string.cal_playful_line, days, name)
        days == 1 -> stringResource(R.string.cal_playful_one, name)
        else -> stringResource(R.string.cal_playful_start, name)
    }
}

/** Today's discipline quote, with an accent line. Hold it to copy; the share icon makes a card. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Quote(data: AppData, look: Look, streak: Int) {
    val quotes = stringArrayResource(R.array.discipline_quotes)
    val quote = quotes[quoteIndex(data.today(), quotes.size)]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val copied = stringResource(R.string.cal_copied)
    val copyLabel = stringResource(R.string.cal_copy_quote)
    val streakText = stringResource(R.string.cal_card_streak, streak)
    val share = stringResource(R.string.cal_share_quote)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier
                .weight(1f)
                .height(IntrinsicSize.Min)
                .combinedClickable(
                    onClick = {}, onLongClick = { copy(context, quote, copied) }, onLongClickLabel = copyLabel
                )
        ) {
            Box(Modifier.width(3.dp).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(look.today))
            Spacer(Modifier.width(12.dp))
            Text(quote, color = look.text, fontSize = 17.sp, fontFamily = ProFont, fontWeight = FontWeight.Medium, lineHeight = 24.sp)
        }
        IconButton(onClick = {
            scope.launch {
                val intent = runCatching {
                    withContext(Dispatchers.IO) { BadgeShare.prepare(context, QuoteCard.render(context, quote, streakText), quote, "mizu-quote") }
                }.getOrNull()
                if (intent != null) runCatching { context.startActivity(intent) }
            }
        }) { Icon(Icons.Filled.Share, share, tint = look.muted) }
    }
}

private fun copy(context: Context, text: String, done: String) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Mizu", text))
    Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
}
