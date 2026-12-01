package com.devinetech.mizu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
        SectionLabel("Your daily mission")
        Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
            Column {
                Text(
                    String.format(Locale.US, "%.1f L", Targets.waterMl(profile) / 1000f),
                    color = MizuColors.Link, fontSize = 30.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                )
                Text("water", color = MizuColors.Muted, fontSize = 13.sp)
            }
            if (!profile.isKid) {
                Column {
                    Text(
                        String.format(Locale.US, "%,d", Targets.kcal(profile)),
                        color = MizuColors.AmberText, fontSize = 30.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                    )
                    Text("kcal · ${Targets.proteinG(profile)} g protein", color = MizuColors.Muted, fontSize = 13.sp)
                }
            }
        }
        if (profile.isKid) {
            Text(
                "Kid mode: Mizu tracks water and healthy meals, without counting calories.",
                color = MizuColors.Muted, fontSize = 13.sp
            )
        } else if (profile.goal == Goal.LOSE) {
            Text(
                "About 450 kcal below your upkeep of ${String.format(Locale.US, "%,d", Targets.upkeepKcal(profile))} kcal.",
                color = MizuColors.Muted, fontSize = 13.sp
            )
        }
    }
}
