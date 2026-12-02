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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MIN_ACCOUNT_AGE
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.ProfileDraft
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.nameRes
import com.devinetech.mizu.data.subRes
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.components.ChoiceRow
import com.devinetech.mizu.ui.components.MissionCard
import com.devinetech.mizu.ui.components.MizuField
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

@Composable
fun OnboardingScreen(
    initial: Profile?,
    onSave: (Profile) -> Unit,
    onCancel: (() -> Unit)? = null,
    minAge: Int = ProfileDraft.AGES.first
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
    val valid = name.isNotBlank() && ageI in minAge..100 && heightI in 90..230 && weightF in 15f..250f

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
                    stringResource(if (initial == null) R.string.onb_welcome else R.string.onb_edit),
                    fontSize = 26.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold, color = MizuColors.Text
                )
                Text(
                    stringResource(R.string.onb_intro),
                    color = MizuColors.Muted, fontSize = 14.sp
                )
            }
        }

        MizuField(stringResource(R.string.field_name), name, { name = it.take(20) }, Modifier.fillMaxWidth(), KeyboardType.Text)
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            MizuField(stringResource(R.string.field_age), age, { age = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
            MizuField(stringResource(R.string.field_height), height, { height = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            MizuField(stringResource(R.string.field_weight), weight, { weight = it.take(5) }, Modifier.weight(1f), KeyboardType.Decimal)
            if (!kid) {
                MizuField(stringResource(R.string.field_target), target, { target = it.take(5) }, Modifier.weight(1f), KeyboardType.Decimal)
            }
        }

        if (minAge >= MIN_ACCOUNT_AGE && ageI in ProfileDraft.AGES && ageI < minAge) {
            Text(
                stringResource(R.string.adults_only, MIN_ACCOUNT_AGE),
                color = MizuColors.Red, fontSize = 14.sp
            )
        }

        SectionLabel(stringResource(R.string.onb_sex))
        val sexNames = Sex.entries.associateWith { stringResource(it.nameRes) }
        ChoiceRow(Sex.entries, sex, { sexNames.getValue(it) }) { sex = it }

        AnimatedVisibility(visible = !kid) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                SectionLabel(stringResource(R.string.onb_goal))
                val goalNames = Goal.entries.associateWith { stringResource(it.nameRes) }
                ChoiceRow(Goal.entries, goal, { goalNames.getValue(it) }) { goal = it }
            }
        }

        SectionLabel(stringResource(R.string.onb_active))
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
                        Text(stringResource(a.nameRes), fontWeight = FontWeight.ExtraBold, color = MizuColors.Text)
                        Text(stringResource(a.subRes), fontSize = 13.sp, color = MizuColors.Muted)
                    }
                }
            }
        }

        SectionLabel(stringResource(R.string.onb_climate))
        val climateNames = Climate.entries.associateWith { stringResource(it.nameRes) }
        ChoiceRow(Climate.entries, climate, { climateNames.getValue(it) }) { climate = it }

        if (preview != null) MissionCard(preview)

        Button(
            onClick = { preview?.let(onSave) },
            enabled = preview != null,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = MizuShapes.Control,
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
        ) {
            Text(
                stringResource(if (initial == null) R.string.onb_start else R.string.onb_save),
                fontWeight = FontWeight.Bold, fontSize = 17.sp
            )
        }
        if (onCancel != null) {
            TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (initial == null) R.string.back else R.string.cancel), color = MizuColors.Muted)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun fmt(f: Float): String = if (f % 1f == 0f) f.toInt().toString() else f.toString()
