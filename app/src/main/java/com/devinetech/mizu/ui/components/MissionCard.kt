package com.devinetech.mizu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space
import java.util.Locale

/** The daily targets this profile gives. Kid mode never shows calories. */
@Composable
fun MissionCard(profile: Profile) {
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
