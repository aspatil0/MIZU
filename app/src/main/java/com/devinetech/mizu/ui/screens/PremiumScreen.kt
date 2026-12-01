package com.devinetech.mizu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.CodeButton
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.PerkList
import com.devinetech.mizu.ui.components.ProButton
import com.devinetech.mizu.ui.components.ProGradient
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

/** Settings › Premium: the active package, and a way to enter a code for a bigger one. */
@Composable
fun PremiumScreen(
    plan: Premium, usesCodes: Boolean, onCode: () -> Unit, onPlans: () -> Unit, onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MizuColors.Text)
            }
            Text(
                "Premium", color = MizuColors.Text, fontSize = 24.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
            )
        }

        GlassSurface(border = if (plan == Premium.NONE) null else BorderStroke(2.dp, ProGradient)) {
            Column(
                Modifier.fillMaxWidth().padding(Space.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                CharacterCanvas(Buddies.byId(plan.mascot), 1f, Modifier.height(150.dp))
                SectionLabel("Your package")
                Text(
                    if (plan == Premium.NONE) "Free" else "Mizu ${plan.label}",
                    color = MizuColors.Text, fontSize = 28.sp,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                PerkList(plan, Modifier.fillMaxWidth())
            }
        }

        if (plan == Premium.LEGEND) {
            Text(
                "You have everything. Thank you for supporting Mizu! 💙",
                color = MizuColors.Text, fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            if (usesCodes) {
                Text(
                    if (plan == Premium.NONE) "Got a code? Enter it to unlock your package."
                    else "Got a code for a bigger package? Enter it to upgrade.",
                    color = MizuColors.Muted, fontSize = 15.sp
                )
                CodeButton(onCode)
            }
            ProButton("See packages", onPlans)
        }
    }
}
