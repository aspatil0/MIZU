package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.Rarity
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.canCollect
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.neededPlan
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.waterProgress
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.GoldTag
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.ProButton
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.RarityTag
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.style
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** What the user may see of one buddy. */
private class CrewEntry(
    val buddy: Buddy,
    val owned: Boolean,
    val filling: Boolean,
    val level: Float,
    /** The package needed to collect this buddy, or null if it can be collected now. */
    val needsPlan: Premium?
) {
    val known get() = owned || filling
}

/**
 * The collection. Tapping a card opens a detail sheet, and the buddy itself moves from the
 * card into the sheet (a shared element).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CrewScreen(
    data: AppData, onPro: () -> Unit, onBack: () -> Unit, initialDetailId: String? = null
) {
    val todayLog = data.todayLog()
    val entries = remember(data.collected, data.premium, todayLog) {
        Buddies.all.map { b ->
            val owned = b.id in data.collected
            val filling = !owned && todayLog?.characterId == b.id
            CrewEntry(
                buddy = b,
                owned = owned,
                filling = filling,
                level = if (owned) 1f else if (filling) todayLog?.waterProgress ?: 0f else 0f,
                needsPlan = if (owned || filling || data.canCollect(b)) null else b.neededPlan()
            )
        }
    }
    var filter by rememberSaveable { mutableStateOf<Rarity?>(null) }
    var selectedId by rememberSaveable { mutableStateOf(initialDetailId) }

    SharedTransitionLayout(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 96.dp),
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
            contentPadding = PaddingValues(Space.screen),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { ScreenHeader(stringResource(R.string.page_crew), onBack) }
            item(span = { GridItemSpan(maxLineSpan) }) { CrewHeader(entries.count { it.owned }, entries.size, data.premium >= Premium.PRO) }
            item(span = { GridItemSpan(maxLineSpan) }) { RarityFilters(entries, filter) { filter = it } }
            items(entries.filter { filter == null || it.buddy.rarity == filter }, key = { it.buddy.id }) { e ->
                BuddyCard(
                    entry = e,
                    onOpen = { selectedId = e.buddy.id },
                    artModifier = Modifier.sharedElementWithCallerManagedVisibility(
                        rememberSharedContentState(e.buddy.id),
                        visible = selectedId != e.buddy.id
                    )
                )
            }
        }

        BackHandler(enabled = selectedId != null) { selectedId = null }
        AnimatedContent(
            targetState = selectedId,
            transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(240)) },
            label = "buddyDetail"
        ) { id ->
            val entry = entries.firstOrNull { it.buddy.id == id }
            if (entry != null) {
                DetailSheet(
                    entry = entry,
                    data = data,
                    transition = this@SharedTransitionLayout,
                    visibility = this@AnimatedContent,
                    onPro = onPro,
                    onClose = { selectedId = null }
                )
            }
        }
    }
}

@Composable
private fun CrewHeader(owned: Int, total: Int, isPro: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.l),
        modifier = Modifier.padding(bottom = 4.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Text(
                stringResource(R.string.crew_reach) +
                    if (isPro) " " + stringResource(R.string.crew_streaks_legend) else "",
                color = MizuColors.Muted, fontSize = 14.sp
            )
        }
        CollectionRing(owned, total, Modifier.size(104.dp))
    }
}

@Composable
private fun CollectionRing(owned: Int, total: Int, modifier: Modifier) {
    val progress by animateFloatAsState(
        owned / total.toFloat(), tween(1100, easing = FastOutSlowInEasing), label = "crewRing"
    )
    val collectedLabel = stringResource(R.string.crew_collected, owned, total)
    Box(
        modifier.clearAndSetSemantics { contentDescription = collectedLabel },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val arc = Size(size.width - stroke, size.height - stroke)
            val at = Offset(stroke / 2, stroke / 2)
            drawArc(MizuColors.Track, 0f, 360f, false, at, arc, style = Stroke(stroke))
            if (progress > 0f) drawArc(
                Brush.linearGradient(listOf(MizuColors.Accent2, MizuColors.Accent, Color(0xFF7C8CFF))),
                -90f, 360f * progress, false, at, arc, style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Text("$owned / $total", color = MizuColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun RarityFilters(entries: List<CrewEntry>, selected: Rarity?, onSelect: (Rarity?) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(listOf<Rarity?>(null) + Rarity.entries) { r ->
            val on = r == selected
            val color = r?.style?.glow ?: MizuColors.Accent2
            val group = entries.filter { r == null || it.buddy.rarity == r }
            Surface(
                onClick = { onSelect(r) },
                modifier = Modifier.heightIn(min = 44.dp).semantics {
                    this.selected = on
                    role = Role.Tab
                },
                shape = MizuShapes.Pill,
                color = if (on) color else MizuColors.Card,
                border = BorderStroke(1.dp, if (on) color else MizuColors.Line)
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "${r?.let { stringResource(it.nameRes) } ?: stringResource(R.string.crew_all)} " +
                            "${group.count { it.owned }}/${group.size}",
                        color = if (on) MizuColors.Ink else MizuColors.Text,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BuddyCard(entry: CrewEntry, onOpen: () -> Unit, artModifier: Modifier) {
    val buddy = entry.buddy
    val style = buddy.rarity.style
    val status = when {
        entry.owned -> buddy.vibe
        entry.filling -> stringResource(R.string.crew_today, (entry.level * 100).toInt())
        buddy.streakDays != null -> stringResource(R.string.goals_streak, buddy.streakDays)
        entry.needsPlan != null -> stringResource(R.string.package_name, stringResource(R.string.premium_label))
        else -> stringResource(R.string.rank_locked)
    }
    val spoken = if (entry.needsPlan != null && buddy.streakDays != null) {
        stringResource(R.string.crew_needs, status, stringResource(R.string.premium_label))
    } else {
        status
    }
    val cardLabel = stringResource(
        R.string.crew_card_label,
        if (entry.known) buddy.name else stringResource(R.string.crew_locked_buddy), stringResource(buddy.rarity.nameRes), spoken
    )
    val details = stringResource(R.string.crew_see_details)
    Surface(
        onClick = onOpen,
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = cardLabel
            role = Role.Button
            onClick(label = details) { onOpen(); true }
        },
        shape = MizuShapes.Card,
        color = MizuColors.Card,
        border = when {
            entry.filling -> BorderStroke(2.dp, MizuColors.Accent)
            entry.owned -> BorderStroke(if (buddy.rarity == Rarity.LEGENDARY) 2.5.dp else 1.8.dp, style.frame)
            else -> BorderStroke(1.2.dp, style.frameDim)
        }
    ) {
        Column(
            Modifier
                .then(if (entry.known) Modifier.background(style.card) else Modifier)
                .padding(horizontal = 6.dp, vertical = 10.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            CharacterCanvas(buddy, entry.level, artModifier.height(92.dp))
            Text(
                if (entry.known) buddy.name else "???",
                color = if (entry.known) MizuColors.Text else MizuColors.Muted,
                fontWeight = FontWeight.Bold, fontSize = 14.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                status,
                color = when {
                    entry.filling -> MizuColors.Link
                    buddy.streakDays != null && !entry.owned -> style.text
                    else -> MizuColors.Muted
                },
                fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (entry.needsPlan != null) GoldTag(stringResource(R.string.premium_label)) else RarityTag(buddy.rarity, dim = !entry.known, fontSize = 9.sp)
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun DetailSheet(
    entry: CrewEntry,
    data: AppData,
    transition: SharedTransitionScope,
    visibility: AnimatedVisibilityScope,
    onPro: () -> Unit,
    onClose: () -> Unit
) {
    val closeLabel = stringResource(R.string.guide_close)
    val sheetTitle = if (entry.known) entry.buddy.name else stringResource(R.string.crew_locked_buddy)
    val buddy = entry.buddy
    val style = buddy.rarity.style
    Box(
        Modifier
            .fillMaxSize()
            .background(MizuColors.Scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = closeLabel,
                onClick = onClose
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = with(visibility) {
                Modifier
                    .animateEnterExit(slideInVertically { it }, slideOutVertically { it })
                    .fillMaxWidth()
                    .semantics { paneTitle = sheetTitle }
                    // Taps on the sheet shouldn't reach the background and close it.
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {})
            },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MizuColors.Card,
            border = BorderStroke(2.dp, if (entry.known) style.frame else style.frameDim)
        ) {
            Column(
                Modifier
                    .background(style.card)
                    .verticalScroll(rememberScrollState())
                    .padding(Space.xl)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                Box(Modifier.size(width = 250.dp, height = 220.dp), contentAlignment = Alignment.Center) {
                    if (entry.owned) LightRays(style.glow, Modifier.fillMaxSize())
                    with(transition) {
                        CharacterCanvas(
                            buddy, entry.level,
                            Modifier
                                .sharedElement(rememberSharedContentState(buddy.id), visibility)
                                .height(204.dp)
                        )
                    }
                }
                Text(
                    if (entry.known) buddy.name else "???",
                    color = MizuColors.Text, fontSize = 28.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RarityTag(buddy.rarity, fontSize = 12.sp)
                    if (entry.known) Text(buddy.vibe, color = style.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                if (entry.owned) {
                    Text(buddy.story, color = MizuColors.Text, fontSize = 16.sp, textAlign = TextAlign.Center)
                }
                UnlockProgress(entry, data)
                if (entry.needsPlan != null) {
                    ProButton(stringResource(R.string.see_packages), onPro)
                    TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.guide_close), color = MizuColors.Muted, fontSize = 16.sp)
                    }
                } else {
                    Button(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = MizuShapes.Control,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = style.glow, contentColor = MizuColors.Ink
                        )
                    ) { Text(stringResource(R.string.guide_close), fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                }
            }
        }
    }
}

/** When the buddy joined, or what's left to do to unlock it. */
@Composable
private fun UnlockProgress(entry: CrewEntry, data: AppData) {
    val buddy = entry.buddy
    val streak = buddy.streakDays
    val text = when {
        entry.owned -> {
            val day = data.days.values
                .filter { it.characterId == buddy.id && it.goalReachedAt != null }
                .minByOrNull { it.date }
            when {
                streak != null -> stringResource(R.string.crew_earned, streak)
                day != null -> stringResource(
                    R.string.crew_joined,
                    LocalDate.parse(day.date).format(DateTimeFormatter.ofPattern("d MMM yyyy", LocalConfiguration.current.locales[0]))
                )
                else -> stringResource(R.string.crew_part)
            }
        }
        entry.filling -> stringResource(R.string.crew_filling, buddy.name)
        streak != null -> {
            val best = data.bestStreak().coerceAtMost(streak)
            ProgressBar(best / streak.toFloat(), buddy.rarity.style.glow)
            if (entry.needsPlan != null) {
                stringResource(R.string.crew_reward_pkg, streak, stringResource(R.string.premium_label), best)
            } else {
                stringResource(R.string.crew_best_of, best, streak)
            }
        }
        entry.needsPlan != null ->
            stringResource(R.string.crew_lineup, stringResource(R.string.premium_label))
        else -> stringResource(R.string.crew_keep)
    }
    Text(text, color = MizuColors.Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
}
