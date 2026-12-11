package com.devinetech.mizu.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import com.devinetech.mizu.ui.focus.CrewFill
import com.devinetech.mizu.ui.focus.heroVessel
import com.devinetech.mizu.ui.theme.focusNumber
import com.devinetech.mizu.ui.focus.calmEnter
import com.devinetech.mizu.ui.focus.calmNumberSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.devinetech.mizu.data.legendPerks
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
    if (focus) {
        ProYou(data, litres, onPage)
        return
    }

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
                // The Legend frame: Premium's gold ring instead of the rank's metal.
                val legend = data.premium.legendPerks
                if (focus) Monogram(
                    data.profile?.name.orEmpty(),
                    modifier = if (legend) Modifier.border(3.dp, com.devinetech.mizu.ui.components.ProGradient, CircleShape).padding(5.dp) else Modifier,
                    size = 96.dp, ring = rankMetal(rankFor(data.bestStreak()).name).brush
                )
                else Box(
                    Modifier
                        .size(124.dp)
                        .then(if (legend) Modifier.border(4.dp, com.devinetech.mizu.ui.components.ProGradient, CircleShape) else Modifier)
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
                Page.entries.filter { it.inMenus && !(focus && it.playfulOnly) }.forEachIndexed { i, page ->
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
    Page.MORI_SHOP, Page.MORI_NAME, Page.COINS, Page.PROMO -> "" // never in a menu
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

/**
 * Pro's "You" (Calm Pro): a small round picture of the active avatar, the name in regular weight,
 * the rank and package as plain text, three thin stats with no boxes, then the settings as rows
 * with a line icon, a title, a value and a chevron, between thin dividers.
 */
@Composable
private fun ProYou(data: AppData, litres: Float, onPage: (Page) -> Unit) {
    val rank = rankFor(data.bestStreak()).name
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = Space.m).semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.size(88.dp).clip(CircleShape).background(MizuColors.Card), contentAlignment = Alignment.Center) {
                CrewFill(data.heroVessel(), 1f, null, Modifier.size(74.dp), live = false)
            }
            Text(
                data.profile?.name.orEmpty(), color = MizuColors.Text, fontSize = 24.sp,
                fontWeight = FontWeight.Normal, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }
            )
            Text(
                if (data.premium == Premium.NONE) rank else stringResource(R.string.calm_rank_member, rank, data.premium.label),
                color = MizuColors.Muted, fontSize = 15.sp, textAlign = TextAlign.Center
            )
        }
        Row(Modifier.fillMaxWidth()) {
            ThinStat("${data.streak().days}", stringResource(R.string.profile_day_streak), Modifier.weight(1f))
            ThinStat("${data.bestStreak()}", stringResource(R.string.focus_best_streak), Modifier.weight(1f))
            ThinStat(String.format(Locale.US, "%.1f L", litres), stringResource(R.string.profile_total), Modifier.weight(1f))
        }
        GlassSurface(Modifier.calmEnter(0)) {
            Column(Modifier.padding(vertical = 6.dp)) {
                Page.entries.filter { it.inMenus && !it.playfulOnly }.forEachIndexed { i, page ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 56.dp, end = Space.l), color = MizuColors.Line)
                    ProRow(page.lineIcon(), page.title, subtitle(page, data)) { onPage(page) }
                }
            }
        }
        Spacer(Modifier.height(Space.xl))
    }
}

/** A thin number over a quiet label, with no box around it. */
@Composable
private fun ThinStat(value: String, label: String, modifier: Modifier) {
    Column(
        modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(value, style = focusNumber(28).copy(fontSize = calmNumberSize(28)), color = MizuColors.Text, maxLines = 1)
        Text(label, color = MizuColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** A settings row: a line icon (no circle), the title, its value on the right, and a chevron. */
@Composable
private fun ProRow(@DrawableRes icon: Int, title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.l, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MizuColors.Text, modifier = Modifier.size(22.dp))
        Text(title, color = MizuColors.Text, fontSize = 16.sp, modifier = Modifier.weight(0.55f))
        Text(
            value, color = MizuColors.Muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End, modifier = Modifier.weight(0.45f)
        )
        Icon(painterResource(R.drawable.sym_chevron), contentDescription = null, tint = MizuColors.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Each page's line icon, for Pro's rows. */
@DrawableRes
private fun Page.lineIcon(): Int = when (this) {
    Page.MEALS -> R.drawable.sym_meals
    Page.CALENDAR -> R.drawable.sym_calendar
    Page.CREW -> R.drawable.sym_badge_buddies
    Page.DOJO -> R.drawable.sym_badge_dojo
    Page.REMINDERS -> R.drawable.sym_bell
    Page.PREMIUM -> R.drawable.sym_bolt
    Page.APPEARANCE -> R.drawable.sym_palette
    Page.SETTINGS -> R.drawable.sym_settings
    Page.GUIDE -> R.drawable.sym_history
    Page.ACCOUNT -> R.drawable.sym_profile
    Page.ISLAND -> R.drawable.sym_badge_island
    Page.MORI_SHOP -> R.drawable.sym_shop
    Page.MORI_NAME -> R.drawable.sym_edit
    Page.COINS -> R.drawable.sym_shop
    Page.PROMO -> R.drawable.sym_bolt
}
