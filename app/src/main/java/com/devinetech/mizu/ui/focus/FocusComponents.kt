package com.devinetech.mizu.ui.focus

import androidx.compose.ui.text.style.TextAlign
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.BadgeCategory
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.ui.fill.FillArt
import com.devinetech.mizu.ui.fill.LiquidFill
import com.devinetech.mizu.ui.fill.LiquidPalette
import com.devinetech.mizu.ui.theme.FocusAccents
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.sin

/*
 * The pieces Focus's screens are made of. They use the shared MizuColors, which MizuTheme has
 * switched to Focus's palette. Motion is short (300 ms) and calm: only the water moves freely.
 */

/** How long Focus's small animations take. */
const val FOCUS_MOTION_MS = 300

/** A thin line icon (Material Symbols Rounded, weight 300). Decorative unless it has a [label]. */
@Composable
fun LineIcon(@DrawableRes icon: Int, modifier: Modifier = Modifier, tint: Color = MizuColors.Text, label: String? = null) =
    Icon(painterResource(icon), contentDescription = label, modifier = modifier.size(22.dp), tint = tint)

/** A section title, with an optional action on the right. */
@Composable
fun FocusSectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable RowScope.() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().heightIn(min = 32.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text, modifier = Modifier.weight(1f).semantics { heading() },
            color = MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Normal,
            maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        action?.invoke(this)
    }
}

/** The aqua-into-blue progress ring around today's water. */
@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, stroke: Dp = 12.dp) {
    val shown by animateFloatAsState(
        progress.coerceIn(0f, 1f), tween(FOCUS_MOTION_MS * 2, easing = FastOutSlowInEasing), label = "ring"
    )
    val track = MizuColors.Track
    val start = MizuColors.Accent
    val end = FocusAccents.Blue
    Spacer(
        modifier
            .aspectRatio(1f)
            .drawWithCache {
                val width = stroke.toPx()
                val radius = (size.minDimension - width) / 2
                val topLeft = Offset((size.width - radius * 2) / 2, (size.height - radius * 2) / 2)
                val arcSize = Size(radius * 2, radius * 2)
                val line = Stroke(width, cap = StrokeCap.Butt)
                val ring = Stroke(width)
                // Starts at the top, where the arc does, by drawing it rotated a quarter turn back.
                val brush = Brush.sweepGradient(listOf(start, end), Offset(size.width / 2, size.height / 2))
                onDrawBehind {
                    drawCircle(track, radius, center, style = ring)
                    if (shown <= 0f) return@onDrawBehind
                    rotate(-90f) { drawArc(brush, 0f, 360f * shown, false, topLeft, arcSize, style = line) }
                    // Round ends, drawn as dots so each has its own colour.
                    drawCircle(start, width / 2, Offset(center.x, center.y - radius))
                    val angle = Math.toRadians(360.0 * shown - 90.0)
                    drawCircle(
                        lerp(start, end, shown), width / 2,
                        Offset(center.x + radius * cos(angle).toFloat(), center.y + radius * sin(angle).toFloat())
                    )
                }
            }
    )
}

private val FocusLiquid = LiquidPalette(
    bright = Color(0xFFA6F1FF), mid = FocusAccents.Aqua, deep = Color(0xFF1F5FD6)
)

/** An abstract water drop filling up with the shared liquid engine: waves, slosh and bubbles. */
@Composable
fun FillingDrop(progress: Float, bumpKey: Int, description: String, modifier: Modifier = Modifier, splashStrength: Float = 1f) {
    val painter = painterResource(R.drawable.focus_drop)
    val art = remember(painter) { FillArt("focus_drop", painter) }
    LiquidFill(
        art, progress, bumpKey, description, modifier, splashStrength,
        palette = LiquidPalette(FocusLiquid.bright, FocusLiquid.mid, FocusLiquid.deep, MizuColors.Silhouette),
        celebrate = false
    )
}

/** A number with a label: "Average · 2,310 ml". */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, unit: String? = null, sub: String? = null) {
    Surface(
        modifier, shape = MizuShapes.Card, color = MizuColors.Card, contentColor = MizuColors.Text,
        border = BorderStroke(1.dp, MizuColors.Line)
    ) {
        Column(
            Modifier.padding(16.dp).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, color = MizuColors.Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = focusNumber(24), color = MizuColors.Text, maxLines = 1)
                if (unit != null) Text(
                    " $unit", color = MizuColors.Muted, fontSize = 13.sp, maxLines = 1,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            if (sub != null) Text(sub, color = MizuColors.Muted, fontSize = 12.sp, maxLines = 2)
        }
    }
}

/**
 * Bars for a series of numbers, such as water by hour or by day. [highlight] is drawn in the
 * accent (usually now or today), and [goal] as a dashed line. [labels] go under some of the bars.
 */
@Composable
fun BarChart(
    values: List<Int>,
    description: String,
    modifier: Modifier = Modifier,
    highlight: Int? = null,
    goal: Int? = null,
    labels: Map<Int, String> = emptyMap(),
    height: Dp = 120.dp
) {
    val accent = MizuColors.Accent
    val dim = MizuColors.Accent.copy(alpha = 0.38f)
    val track = MizuColors.Track
    val goalColor = MizuColors.Muted
    val top = maxOf(values.maxOrNull() ?: 0, goal ?: 0, 1)
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(height)
                .drawWithCache {
                    val n = values.size.coerceAtLeast(1)
                    val slot = size.width / n
                    val bar = (slot * 0.62f).coerceAtMost(28.dp.toPx())
                    val corner = CornerRadius(bar / 2) // pill-shaped bars
                    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
                    val goalY = goal?.let { size.height * (1f - it / top.toFloat()) }
                    onDrawBehind {
                        values.forEachIndexed { i, v ->
                            val x = slot * i + (slot - bar) / 2
                            // A faint stub, so an empty slot still reads as part of the axis.
                            val h = maxOf(size.height * v / top.toFloat(), 2.dp.toPx())
                            drawRoundRect(
                                if (v <= 0) track else if (i == highlight) accent else dim,
                                Offset(x, size.height - h), Size(bar, h), corner
                            )
                        }
                        if (goalY != null) drawLine(
                            goalColor, Offset(0f, goalY), Offset(size.width, goalY), 1.dp.toPx(), pathEffect = dash
                        )
                    }
                }
        )
        if (labels.isNotEmpty()) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                val slot = maxWidth / values.size.coerceAtLeast(1)
                labels.forEach { (i, text) ->
                    Text(
                        text, color = MizuColors.Muted, fontSize = 11.sp, maxLines = 1,
                        modifier = Modifier.padding(start = (slot * i).coerceAtMost(maxWidth - 28.dp).coerceAtLeast(0.dp))
                    )
                }
            }
        }
    }
}

/** The colour of a heatmap square, from 0 (nothing) to 4 (goal reached). */
@Composable
private fun heatColor(level: Int?): Color = when (level) {
    null -> Color.Transparent
    0 -> MizuColors.Track
    1 -> MizuColors.Accent.copy(alpha = 0.3f)
    2 -> MizuColors.Accent.copy(alpha = 0.55f)
    3 -> MizuColors.Accent.copy(alpha = 0.8f)
    else -> MizuColors.Accent
}

/** The consistency heatmap: one column per week, Monday at the top, like a contribution graph. */
@Composable
fun Heatmap(weeks: List<List<Pair<LocalDate, Int?>>>, description: String, modifier: Modifier = Modifier) {
    val colors = (0..4).map { heatColor(it) }
    val empty = MizuColors.Line
    Spacer(
        modifier
            .fillMaxWidth()
            .aspectRatio(weeks.size.coerceAtLeast(1) / 7f)
            .clearAndSetSemantics { contentDescription = description }
            .drawWithCache {
                val gap = 3.dp.toPx()
                val cell = (size.height - gap * 6) / 7
                val step = (size.width + gap) / weeks.size.coerceAtLeast(1)
                val corner = CornerRadius(2.dp.toPx())
                val outline = Stroke(1.dp.toPx())
                onDrawBehind {
                    weeks.forEachIndexed { w, week ->
                        week.forEachIndexed { d, (_, level) ->
                            val at = Offset(w * step, d * (cell + gap))
                            val s = Size(step - gap, cell)
                            if (level == null) drawRoundRect(empty.copy(alpha = 0.4f), at, s, corner, style = outline)
                            else drawRoundRect(colors[level], at, s, corner)
                        }
                    }
                }
            }
    )
}

/** "Less ▢▢▢▢▢ More", under the heatmap. */
@Composable
fun HeatLegend(less: String, more: String) {
    Row(
        Modifier.clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(less, color = MizuColors.Muted, fontSize = 11.sp)
        (0..4).forEach { Box(Modifier.size(10.dp).clip(MizuShapes.Small).background(heatColor(it))) }
        Text(more, color = MizuColors.Muted, fontSize = 11.sp)
    }
}

/** A thin bar showing a share, such as the way to the next rank. */
@Composable
fun ThinProgress(progress: Float, modifier: Modifier = Modifier, color: Color = MizuColors.Accent) {
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), tween(FOCUS_MOTION_MS * 2), label = "bar")
    val track = MizuColors.Track
    Spacer(
        modifier
            .fillMaxWidth()
            .height(6.dp)
            .drawBehind {
                val corner = CornerRadius(size.height / 2)
                drawRoundRect(track, cornerRadius = corner)
                if (shown > 0f) drawRoundRect(
                    color, size = Size(maxOf(size.width * shown, size.height), size.height), cornerRadius = corner
                )
            }
    )
}

/** Initials in a glass circle. Calm Pro has no ring around it ([ring] is kept for older callers). */
@Composable
fun Monogram(name: String, modifier: Modifier = Modifier, size: Dp = 72.dp, @Suppress("UNUSED_PARAMETER") ring: Brush? = null) {
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "M" }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(MizuColors.CardHi)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = MizuColors.Text, fontSize = (size.value * 0.34f).sp, fontWeight = FontWeight.Light)
    }
}

// ---------- Medals and insignia ----------

/** Each tier's metal: the ring, and a darker line inside it. Flat colours, no cartoon shine. */
internal fun metal(tier: BadgeTier): Pair<Color, Color> = when (tier) {
    BadgeTier.BRONZE -> Color(0xFFC8895B) to Color(0xFF8C5A33)
    BadgeTier.SILVER -> Color(0xFFC9D3DE) to Color(0xFF8593A3)
    BadgeTier.GOLD -> Color(0xFFE6C15C) to Color(0xFFA8842A)
    BadgeTier.LEGENDARY -> Color(0xFFD5EEF6) to Color(0xFF79AFC2) // platinum
}

/** The line icon in the middle of each category's medals. */
@DrawableRes
fun BadgeCategory.symbol(): Int = when (this) {
    BadgeCategory.FIRST_STEPS -> R.drawable.sym_badge_first_steps
    BadgeCategory.STREAKS -> R.drawable.sym_badge_streaks
    BadgeCategory.COMEBACKS -> R.drawable.sym_badge_comebacks
    BadgeCategory.WATER -> R.drawable.sym_badge_water
    BadgeCategory.GOAL_DAYS -> R.drawable.sym_badge_goal_days
    BadgeCategory.TIMING -> R.drawable.sym_badge_timing
    BadgeCategory.MEALS -> R.drawable.sym_badge_meals
    BadgeCategory.DRINKS -> R.drawable.sym_badge_drinks
    BadgeCategory.BUDDIES -> R.drawable.sym_badge_buddies
    BadgeCategory.ISLAND -> R.drawable.sym_badge_island
    BadgeCategory.DOJO -> R.drawable.sym_badge_dojo
    BadgeCategory.SECRET -> R.drawable.sym_badge_secret
    BadgeCategory.MORI -> R.drawable.sym_badge_mori
}

/**
 * A minimal metal medal: a flat ring in the tier's metal with a line icon. One not earned yet is
 * an outline. Decorative: the badge's name is always shown next to it.
 */
@Composable
fun Medal(tier: BadgeTier, category: BadgeCategory, earned: Boolean, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    // Calm Pro: a thin line icon in a thin ring. The tier shows as the ring's metal once earned.
    val ring = metal(tier).first
    val off = MizuColors.Muted.copy(alpha = 0.45f)
    val ink = MizuColors.Text
    Box(
        modifier
            .size(size)
            .clearAndSetSemantics {}
            .drawBehind {
                val outer = this.size.minDimension / 2
                drawCircle(if (earned) ring else off, outer - 1.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(category.symbol()), contentDescription = null,
            tint = if (earned) ink else off, modifier = Modifier.size(size * 0.44f)
        )
    }
}

/** The insignia for each rank, Recruit to Legend. */
@DrawableRes
fun rankSymbol(rank: String): Int = when (rank) {
    "Warrior" -> R.drawable.sym_rank_warrior
    "Soldier" -> R.drawable.sym_rank_soldier
    "Samurai" -> R.drawable.sym_rank_samurai
    "Shogun" -> R.drawable.sym_rank_shogun
    "Legend" -> R.drawable.sym_rank_legend
    else -> R.drawable.sym_rank_recruit
}

/** A rank's insignia in a ring: aqua once reached, an outline before. */
@Composable
fun Insignia(rank: String, reached: Boolean, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    // Calm Pro: a thin line icon in a thin ring, no metal fill.
    val tint = if (reached) MizuColors.Text else MizuColors.Muted.copy(alpha = 0.55f)
    Box(
        modifier
            .size(size)
            .border(1.dp, if (reached) MizuColors.Text.copy(alpha = 0.35f) else MizuColors.Line, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(rankSymbol(rank)), contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.55f))
    }
}

/** A rank's metal: its fill, its edge, and the colour for the icon on it. */
class RankMetal(val brush: Brush, val edge: Color, val ink: Color)

/** Recruit bronze, Warrior silver, Soldier gold, Samurai platinum, Shogun obsidian, Legend aurora. */
fun rankMetal(rank: String): RankMetal {
    fun metal(light: Long, dark: Long, ink: Long) =
        RankMetal(Brush.linearGradient(listOf(Color(light), Color(dark))), Color(dark), Color(ink))
    return when (rank) {
        "Warrior" -> metal(0xFFEEF2F6, 0xFF8593A3, 0xFF1C2530)
        "Soldier" -> metal(0xFFF6DD8A, 0xFFA8842A, 0xFF2A1E05)
        "Samurai" -> metal(0xFFEAF7FC, 0xFF79AFC2, 0xFF0E2A35)
        "Shogun" -> RankMetal(
            Brush.linearGradient(listOf(Color(0xFF4A4E58), Color(0xFF0B0C0F), Color(0xFF2B2140))), Color(0xFF6B5FA0), Color(0xFFEDE8FF)
        )
        "Legend" -> RankMetal(
            Brush.linearGradient(listOf(Color(0xFF7DF0E0), Color(0xFF8C7BFF), Color(0xFFFF8AD8), Color(0xFFFFC46B))),
            Color(0xFFB9A8FF), Color(0xFF14102A)
        )
        else -> metal(0xFFE8B38A, 0xFF8C5A33, 0xFF2A1708)
    }
}

/** A small rounded label with a line icon, such as the streak. */
@Composable
fun FocusChip(@DrawableRes icon: Int, text: String, label: String, modifier: Modifier = Modifier, tint: Color = MizuColors.Text) {
    Row(
        modifier
            .clip(MizuShapes.Pill)
            .background(MizuColors.Card)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clearAndSetSemantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text, color = MizuColors.Text, fontSize = 15.sp, maxLines = 1)
    }
}

/**
 * Calm Pro's consistency grid: one row per week (Monday on the left), one bubble per day. Filled:
 * goal met. Outlined: part of it. Faint: missed. Nothing before the first log or in the future.
 */
@Composable
fun BubbleGrid(weeks: List<List<Pair<LocalDate, Int?>>>, description: String, modifier: Modifier = Modifier) {
    val accent = MizuColors.Accent
    val faint = MizuColors.Track
    val locale = java.util.Locale.getDefault()
    val letters = (1..7).map { java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.NARROW, locale) }
    Column(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        Row(Modifier.fillMaxWidth()) {
            letters.forEach {
                Text(it, color = MizuColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(6.dp))
        Spacer(
            Modifier
                .fillMaxWidth()
                .aspectRatio(7f / weeks.size.coerceAtLeast(1))
                .drawWithCache {
                    val cell = size.width / 7f
                    val r = cell * 0.32f
                    val ring = Stroke(1.5.dp.toPx())
                    onDrawBehind {
                        weeks.forEachIndexed { w, week ->
                            week.forEachIndexed { d, (_, level) ->
                                val c = Offset(cell * (d + 0.5f), cell * (w + 0.5f))
                                when {
                                    level == null -> Unit
                                    level >= 4 -> drawCircle(accent, r, c)
                                    level >= 1 -> drawCircle(accent, r - 0.75.dp.toPx(), c, style = ring)
                                    else -> drawCircle(faint, r * 0.55f, c)
                                }
                            }
                        }
                    }
                }
        )
    }
}

/** The bubble grid's key: goal met, partial, missed. */
@Composable
fun BubbleLegend(met: String, partial: String, missed: String) {
    val accent = MizuColors.Accent
    Row(
        Modifier.clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        listOf(met, partial, missed).forEachIndexed { i, label ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    Modifier.size(10.dp).clip(CircleShape).then(
                        when (i) {
                            0 -> Modifier.background(accent)
                            1 -> Modifier.border(1.5.dp, accent, CircleShape)
                            else -> Modifier.padding(2.dp).clip(CircleShape).background(MizuColors.Track)
                        }
                    )
                )
                Text(label, color = MizuColors.Muted, fontSize = 12.sp)
            }
        }
    }
}
