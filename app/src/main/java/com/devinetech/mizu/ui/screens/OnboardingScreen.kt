package com.devinetech.mizu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.Targets
import com.devinetech.mizu.data.isKid
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.ChoiceRow
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.MizuField
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.util.Locale

@Composable
fun OnboardingScreen(
    initial: Profile?,
    onSave: (Profile) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var age by rememberSaveable { mutableStateOf(initial?.age?.toString() ?: "") }
    var sex by rememberSaveable { mutableStateOf(initial?.sex ?: Sex.MALE) }
    var height by rememberSaveable { mutableStateOf(initial?.heightCm?.toString() ?: "") }
    var weight by rememberSaveable { mutableStateOf(initial?.weightKg?.let { fmt(it) } ?: "") }
    var target by rememberSaveable { mutableStateOf(initial?.targetWeightKg?.let { fmt(it) } ?: "") }
    var goal by rememberSaveable { mutableStateOf(initial?.goal ?: Goal.MAINTAIN) }
    var activity by rememberSaveable { mutableStateOf(initial?.activity ?: Activity.MODERATE) }
    var climate by rememberSaveable { mutableStateOf(initial?.climate ?: Climate.HOT) }

    val ageI = age.toIntOrNull() ?: 0
    val heightI = height.toIntOrNull() ?: 0
    val weightF = weight.replace(',', '.').toFloatOrNull() ?: 0f
    val targetF = target.replace(',', '.').toFloatOrNull() ?: weightF
    val valid = name.isNotBlank() && ageI in 5..100 && heightI in 90..230 && weightF in 15f..250f

    val preview = if (valid) Profile(
        name = name.trim(), age = ageI, sex = sex, heightCm = heightI,
        weightKg = weightF, targetWeightKg = targetF,
        goal = goal, activity = activity, climate = climate
    ) else null
    val kid = ageI in 5..13

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            CharacterCanvas(Buddies.byId("mizu"), 0.6f, Modifier.size(width = 64.dp, height = 77.dp))
            Column {
                Text(
                    if (initial == null) "Welcome to Mizu" else "Edit your goals",
                    fontSize = 26.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold, color = MizuColors.Text
                )
                Text(
                    "Tell Mizu about yourself to get your daily water and food goals.",
                    color = MizuColors.Muted, fontSize = 14.sp
                )
            }
        }

        MizuField("Your name", name, { name = it.take(20) }, Modifier.fillMaxWidth(), KeyboardType.Text)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            MizuField("Age", age, { age = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
            MizuField("Height (cm)", height, { height = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            MizuField("Weight (kg)", weight, { weight = it.take(5) }, Modifier.weight(1f), KeyboardType.Decimal)
            if (!kid) {
                MizuField("Target (kg)", target, { target = it.take(5) }, Modifier.weight(1f), KeyboardType.Decimal)
            }
        }

        SectionLabel("Sex")
        ChoiceRow(Sex.entries, sex, { it.label }) { sex = it }

        AnimatedVisibility(visible = !kid) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                SectionLabel("Your goal")
                ChoiceRow(Goal.entries, goal, { it.label }) { goal = it }
            }
        }

        SectionLabel("How active are you?")
        Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Activity.entries.forEach { a ->
                val on = a == activity
                Surface(
                    onClick = { activity = a },
                    shape = MizuShapes.Control,
                    color = if (on) MizuColors.CardHi else MizuColors.Card,
                    border = BorderStroke(if (on) 2.dp else 1.dp, if (on) MizuColors.Accent else MizuColors.Line),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(a.label, fontWeight = FontWeight.ExtraBold, color = MizuColors.Text)
                        Text(a.sub, fontSize = 13.sp, color = MizuColors.Muted)
                    }
                }
            }
        }

        SectionLabel("Climate")
        ChoiceRow(Climate.entries, climate, { it.label }) { climate = it }

        if (preview != null) {
            MizuCard(border = MizuColors.Accent) {
                SectionLabel("Your daily mission")
                Row(horizontalArrangement = Arrangement.spacedBy(Space.xl)) {
                    Column {
                        Text(
                            String.format(Locale.US, "%.1f L", Targets.waterMl(preview) / 1000f),
                            color = MizuColors.Link, fontSize = 30.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                        )
                        Text("water", color = MizuColors.Muted, fontSize = 13.sp)
                    }
                    if (!preview.isKid) {
                        Column {
                            Text(
                                String.format(Locale.US, "%,d", Targets.kcal(preview)),
                                color = MizuColors.AmberText, fontSize = 30.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold
                            )
                            Text("kcal · ${Targets.proteinG(preview)} g protein", color = MizuColors.Muted, fontSize = 13.sp)
                        }
                    }
                }
                if (preview.isKid) {
                    Text(
                        "Kid mode: Mizu tracks water and healthy meals, without counting calories.",
                        color = MizuColors.Muted, fontSize = 13.sp
                    )
                } else if (goal == Goal.LOSE) {
                    Text(
                        "About 450 kcal below your upkeep of ${String.format(Locale.US, "%,d", Targets.upkeepKcal(preview))} kcal.",
                        color = MizuColors.Muted, fontSize = 13.sp
                    )
                }
            }
        }

        Button(
            onClick = { preview?.let(onSave) },
            enabled = preview != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = MizuShapes.Control,
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
        ) {
            Text(if (initial == null) "Start my journey" else "Save goals", fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        if (onCancel != null) {
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text(if (initial == null) "Back" else "Cancel", color = MizuColors.Muted)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun fmt(f: Float): String = if (f % 1f == 0f) f.toInt().toString() else f.toString()
