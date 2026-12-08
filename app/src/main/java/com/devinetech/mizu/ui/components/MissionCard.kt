package com.devinetech.mizu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.Vessels
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.ui.focus.VesselFill
import com.devinetech.mizu.ui.theme.focusNumber
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space
import java.util.Locale

/**
 * Pro's version: a vessel that fills up again each time the target changes, next to the target
 * itself in big numbers. Kid mode never shows calories.
 */
@Composable
private fun ProMissionCard(profile: Profile) {
    val target = Targets.waterMl(profile)
    val fill = remember { Animatable(0f) }
    LaunchedEffect(target) {
        fill.snapTo(0.15f)
        fill.animateTo(1f, tween(1200, easing = FastOutSlowInEasing))
    }
    MizuCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            VesselFill(Vessels.all.first(), fill.value, description = null, modifier = Modifier.width(84.dp), live = false)
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(stringResource(R.string.pro_target), color = MizuColors.Muted, fontSize = 13.sp)
                Text(formatMl(target) + " ml", style = focusNumber(34), color = MizuColors.Text)
                if (!profile.isKid) Text(
                    stringResource(R.string.pro_target_meals, formatMl(Targets.kcal(profile)), Targets.proteinG(profile)),
                    color = MizuColors.Muted, fontSize = 13.sp
                )
            }
        }
    }
}

/** The daily targets this profile gives. Kid mode never shows calories. */
@Composable
fun MissionCard(profile: Profile) {
    if (MizuColors.isFocus) {
        ProMissionCard(profile)
        return
    }
    MizuCard(border = MizuColors.Accent) {
        SectionLabel(stringResource(R.string.mission_title))
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            Column {
                Text(
                    String.format(Locale.US, "%.1f L", Targets.waterMl(profile) / 1000f),
                    color = MizuColors.Link, fontSize = 30.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                )
                Text(stringResource(R.string.mission_water), color = MizuColors.Muted, fontSize = 13.sp)
            }
            if (!profile.isKid) {
                Column {
                    Text(
                        String.format(Locale.US, "%,d", Targets.kcal(profile)),
                        color = MizuColors.AmberText, fontSize = 30.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                    )
                    Text(stringResource(R.string.mission_protein, Targets.proteinG(profile)), color = MizuColors.Muted, fontSize = 13.sp)
                }
            }
        }
        if (profile.isKid) {
            Text(
                stringResource(R.string.mission_kid),
                color = MizuColors.Muted, fontSize = 13.sp
            )
        } else if (profile.goal == Goal.LOSE) {
            Text(
                stringResource(R.string.mission_below, String.format(Locale.US, "%,d", Targets.upkeepKcal(profile))),
                color = MizuColors.Muted, fontSize = 13.sp
            )
        }
    }
}
