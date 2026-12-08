package com.devinetech.mizu.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.activeInterval
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.formatInterval
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.rankFor
import com.devinetech.mizu.data.streak
import com.devinetech.mizu.data.todayBuddy
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.GoldTag
import com.devinetech.mizu.ui.components.MenuRow
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.focus.Monogram
import com.devinetech.mizu.ui.focus.rankMetal
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space
import java.util.Locale

/** The Profile tab: who you are, how you're doing, and the way to everything else. */
@Composable
fun ProfileScreen(data: AppData, onPage: (Page) -> Unit) {
    val buddy = data.todayBuddy()
    val litres = data.days.values.sumOf { it.hydrationMl } / 1000f
    val accent = Color(buddy.accent)
    val focus = MizuColors.isFocus

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        ScreenHeader(stringResource(if (focus) R.string.tab_me else R.string.tab_profile))

        GlassSurface {
            Column(
                Modifier.fillMaxWidth().padding(Space.xl).semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.s)
            ) {
                // Focus shows initials on an aqua ring instead of the day's buddy.
                // Pro: initials in a ring of the rank's metal.
                if (focus) Monogram(data.profile?.name.orEmpty(), size = 96.dp, ring = rankMetal(rankFor(data.bestStreak()).name).brush)
                else Box(
                    Modifier
                        .size(124.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.15f), accent.copy(alpha = 0.45f)))
                        ),
                    contentAlignment = Alignment.Center
                ) { CharacterCanvas(buddy, 1f, Modifier.height(104.dp)) }
                Text(
                    data.profile?.name.orEmpty(), color = MizuColors.Text, fontSize = 28.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.s)
                ) {
                    Text(rankFor(data.bestStreak()).name, color = MizuColors.Muted, fontSize = 16.sp)
                    if (data.premium != Premium.NONE) GoldTag(data.premium.label)
                }
            }
        }

        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            val number = if (focus) MizuColors.Text else null
            Stat("${data.streak().days}", stringResource(R.string.profile_day_streak), number ?: MizuColors.AmberText, Modifier.weight(1f))
            if (focus) Stat("${data.bestStreak()}", stringResource(R.string.focus_best_streak), MizuColors.Text, Modifier.weight(1f))
            else Stat("${data.collected.size}", "buddies", MizuColors.Violet, Modifier.weight(1f))
            Stat(String.format(Locale.US, "%.1f L", litres), stringResource(R.string.profile_total), number ?: MizuColors.Link, Modifier.weight(1f))
        }

        GlassSurface {
            Column {
                Page.entries.filter { !(focus && it.playfulOnly) }.forEachIndexed { i, page ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                    MenuRow(page.vector, page.title, subtitle(page, data)) { onPage(page) }
                }
            }
        }
        Spacer(Modifier.height(Space.s))
    }
}

@Composable
private fun subtitle(page: Page, data: AppData): String = when (page) {
    Page.MEALS -> {
        val logged = data.todayLog()?.meals?.map { it.type }?.distinct()?.size ?: 0
        stringResource(R.string.profile_meals_today, logged, MealType.entries.size)
    }
    Page.CREW -> stringResource(R.string.profile_crew, data.collected.size, Buddies.all.size)
    Page.DOJO -> stringResource(R.string.profile_dojo)
    Page.REMINDERS ->
        if (data.reminders.enabled) stringResource(R.string.settings_reminders_on, formatInterval(data.activeInterval))
        else stringResource(R.string.settings_reminders_off)
    Page.PREMIUM ->
        if (data.premium == Premium.NONE) stringResource(R.string.profile_premium_none)
        else stringResource(R.string.settings_premium_active, data.premium.label)
    Page.APPEARANCE -> stringResource(R.string.profile_appearance)
    Page.SETTINGS -> stringResource(R.string.profile_settings)
    Page.GUIDE -> stringResource(R.string.profile_guide)
    Page.ACCOUNT -> data.account?.email ?: stringResource(R.string.profile_no_account)
    Page.ISLAND -> stringResource(R.string.settings_island_sub)
    Page.CALENDAR -> stringResource(R.string.cal_current, data.streak().days)
}

@Composable
private fun Stat(value: String, label: String, color: Color, modifier: Modifier) {
    GlassSurface(modifier.fillMaxHeight()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = Space.m, horizontal = Space.xs)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                // Two lines, so "108.6 L" isn't cut off with large text.
                value, color = color, fontSize = 22.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.SemiBold, maxLines = 2, textAlign = TextAlign.Center
            )
            Text(label, color = MizuColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}
