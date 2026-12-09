package com.devinetech.mizu.ui.badges

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.BADGES
import com.devinetech.mizu.data.BadgeCategory
import com.devinetech.mizu.data.BadgeDef
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.data.badges
import com.devinetech.mizu.ui.components.BadgeMedallion
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

@Composable
fun categoryName(c: BadgeCategory): String = stringResource(
    when (c) {
        BadgeCategory.FIRST_STEPS -> R.string.badge_cat_first_steps
        BadgeCategory.STREAKS -> R.string.badge_cat_streaks
        BadgeCategory.COMEBACKS -> R.string.badge_cat_comebacks
        BadgeCategory.WATER -> R.string.badge_cat_water
        BadgeCategory.GOAL_DAYS -> R.string.badge_cat_goal_days
        BadgeCategory.TIMING -> R.string.badge_cat_timing
        BadgeCategory.MEALS -> R.string.badge_cat_meals
        BadgeCategory.DRINKS -> R.string.badge_cat_drinks
        BadgeCategory.BUDDIES -> R.string.badge_cat_buddies
        BadgeCategory.ISLAND -> R.string.badge_cat_island
        BadgeCategory.DOJO -> R.string.badge_cat_dojo
        BadgeCategory.SECRET -> R.string.badge_cat_secret
        BadgeCategory.MORI -> R.string.badge_cat_mori
    }
)

/**
 * The badge gallery for the Goals tab: "23 / 55", tier filters, then each category's badges.
 * Earned ones open their card again; locked ones are grey with how to earn them, and secret ones
 * stay "???" until found.
 */
fun LazyListScope.badgeGallery(data: AppData, tier: BadgeTier?, onTier: (BadgeTier?) -> Unit, onOpen: (BadgeDef) -> Unit) {
    val earned = data.badges().filter { it.earned }.map { it.id }.toSet()
    item {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.goals_badges), color = MizuColors.Text, fontSize = 18.sp, fontFamily = HeadingFont,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).semantics { heading() }
            )
            val label = stringResource(R.string.badge_count_label, earned.size, BADGES.size)
            Text(
                stringResource(R.string.badge_count, earned.size, BADGES.size), color = MizuColors.AmberText, fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.clearAndSetSemantics { contentDescription = label }
            )
        }
    }
    item {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            (listOf<BadgeTier?>(null) + BadgeTier.entries).forEach { t ->
                FilterChip(
                    selected = tier == t, onClick = { onTier(t) },
                    label = { Text(if (t == null) stringResource(R.string.badge_filter_all) else tierLabel(t)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MizuColors.CardHi, selectedLabelColor = MizuColors.Text, labelColor = MizuColors.Muted
                    )
                )
            }
        }
    }
    BadgeCategory.entries.forEach { category ->
        // Mori is Pro's: Playful lists its badges only once one is earned (from time in Pro).
        if (category == BadgeCategory.MORI && !MizuColors.isFocus && BADGES.none { it.category == category && it.id in earned }) return@forEach
        val shown = BADGES.filter { it.category == category && (tier == null || it.tier == tier) }
        if (shown.isEmpty()) return@forEach
        item(key = "cat_${category.name}") {
            Text(
                if (MizuColors.isFocus) categoryName(category) else "${category.icon}  ${categoryName(category)}",
                color = MizuColors.Muted, fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = Space.s).semantics { heading() }
            )
        }
        items(shown.chunked(3), key = { row -> "row_" + row.first().id }) { row ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                row.forEach { def -> BadgeTile(def, def.id in earned, Modifier.weight(1f)) { onOpen(def) } }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BadgeTile(def: BadgeDef, earned: Boolean, modifier: Modifier, onOpen: () -> Unit) {
    val secret = def.hidden && !earned
    val name = if (secret) stringResource(R.string.badge_hidden_name) else def.name
    val how = if (secret) stringResource(R.string.badge_hidden_how) else def.howTo
    val label = if (earned) stringResource(R.string.badge_earned_label, def.name, tierLabel(def.tier), def.tag)
    else stringResource(R.string.badge_locked_label, name, how)
    GlassSurface(
        modifier = modifier
            .fillMaxHeight()
            .then(if (earned) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
            .clearAndSetSemantics {
                contentDescription = label
                if (earned) role = Role.Button
            },
        shape = MizuShapes.Card,
        color = if (earned) MizuColors.CardHi else MizuColors.Card,
        border = BorderStroke(1.dp, if (earned && !MizuColors.isFocus) MizuColors.Amber else MizuColors.Line)
    ) {
        Column(
            Modifier.padding(8.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.xs)
        ) {
            BadgeMedallion(def, earned = earned, diameter = 64.dp, animate = false)
            Text(
                name, color = if (earned) MizuColors.Text else MizuColors.Muted,
                fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 16.sp
            )
            Text(
                if (earned) tierLabel(def.tier) else how, color = MizuColors.Muted, fontSize = 11.sp,
                textAlign = TextAlign.Center, lineHeight = 14.sp
            )
        }
    }
}
