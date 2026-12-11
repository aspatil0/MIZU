package com.devinetech.mizu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.CodeButton
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.PerkList
import com.devinetech.mizu.ui.components.ProButton
import com.devinetech.mizu.ui.components.ProGradient
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

/**
 * Settings › Premium: the active package, and a way to get a bigger one (a code, or Google Play),
 * and with Google Play, "Restore purchases" with what it found ([restoreNote]).
 */
@Composable
fun PremiumScreen(
    plan: Premium, usesCodes: Boolean, onCode: () -> Unit, onPlans: () -> Unit, onBack: () -> Unit,
    onRestore: () -> Unit = {}, restoreNote: String? = null, onPromo: () -> Unit = {}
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
        ScreenHeader(stringResource(R.string.page_premium), onBack)

        GlassSurface(border = if (plan == Premium.NONE) null else BorderStroke(2.dp, ProGradient)) {
            Column(
                Modifier.fillMaxWidth().padding(Space.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                CharacterCanvas(Buddies.byId(plan.mascot), 1f, Modifier.height(150.dp))
                SectionLabel(stringResource(R.string.premium_your))
                // With Google Play: Free, or Premium (Lifetime). A package from a code keeps its own name and list.
                val play = !usesCodes && (plan == Premium.NONE || plan == Premium.LEGEND)
                Text(
                    when {
                        play && plan == Premium.NONE -> stringResource(R.string.premium_free_title)
                        play -> stringResource(R.string.premium_lifetime_title)
                        plan == Premium.NONE -> stringResource(R.string.premium_free)
                        else -> "Mizu ${plan.label}"
                    },
                    color = MizuColors.Text, fontSize = 28.sp, textAlign = TextAlign.Center,
                    fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                )
                when {
                    play && plan == Premium.NONE -> PerkList(com.devinetech.mizu.ui.components.freePerks(), Modifier.fillMaxWidth())
                    play -> PerkList(com.devinetech.mizu.ui.components.premiumPerks(), Modifier.fillMaxWidth())
                    else -> PerkList(plan, Modifier.fillMaxWidth())
                }
            }
        }
        if (!usesCodes && plan == Premium.NONE) {
            GlassSurface {
                Column(Modifier.fillMaxWidth().padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                    SectionLabel(stringResource(R.string.premium_adds))
                    PerkList(com.devinetech.mizu.ui.components.premiumPerks(), Modifier.fillMaxWidth())
                }
            }
        }

        if (plan == Premium.LEGEND) {
            Text(
                stringResource(R.string.premium_all),
                color = MizuColors.Text, fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            if (usesCodes) {
                Text(
                    stringResource(if (plan == Premium.NONE) R.string.premium_code_unlock else R.string.premium_code_upgrade),
                    color = MizuColors.Muted, fontSize = 15.sp
                )
                CodeButton(onCode)
            }
            ProButton(stringResource(R.string.see_packages), onPlans)
        }
        if (!usesCodes) {
            TextButton(onClick = onRestore, modifier = Modifier.heightIn(min = 48.dp).align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.pay_restore), color = MizuColors.Link, fontSize = 16.sp)
            }
            TextButton(onClick = onPromo, modifier = Modifier.heightIn(min = 48.dp).align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.promo_link), color = MizuColors.Link, fontSize = 16.sp)
            }
            if (restoreNote != null) {
                Text(
                    restoreNote, color = MizuColors.Text, fontSize = 15.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }
    }
}
