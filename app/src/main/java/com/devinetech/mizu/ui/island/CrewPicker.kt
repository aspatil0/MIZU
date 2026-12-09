package com.devinetech.mizu.ui.island

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.crewChoices
import com.devinetech.mizu.data.crewSlots
import com.devinetech.mizu.data.islandCrew
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/** "Choose your crew": up to 5 (6 later) unlocked buddies. Locked ones show as silhouettes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrewPickerSheet(data: AppData, onSave: (List<String>) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MizuColors.Sheet
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.screen)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) { CrewPickerContent(data, onSave) }
    }
}

/** Separate from the sheet so it can be tested on its own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrewPickerContent(data: AppData, onSave: (List<String>) -> Unit) {
    val slots = data.crewSlots()
    val unlocked = remember(data) { data.crewChoices().toSet() }
    var chosen by remember(data) { mutableStateOf(data.islandCrew()) }
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(
            stringResource(R.string.island_choose_crew), color = MizuColors.Text, fontSize = 22.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
        Text(
            stringResource(R.string.island_crew_count, chosen.size, slots),
            color = MizuColors.Muted, fontSize = 14.sp
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Buddies.all.forEach { buddy ->
                val open = buddy.id in unlocked
                val picked = buddy.id in chosen
                val full = chosen.size >= slots && !picked
                val label = when {
                    !open -> stringResource(R.string.island_crew_locked_label)
                    picked -> stringResource(R.string.island_crew_in, buddy.name)
                    else -> buddy.name
                }
                Surface(
                    selected = picked,
                    enabled = open && !full,
                    onClick = {
                        chosen = if (picked) chosen - buddy.id else chosen + buddy.id
                    },
                    modifier = Modifier.width(96.dp).semantics(mergeDescendants = true) {
                        contentDescription = label
                        role = Role.Checkbox
                    },
                    shape = MizuShapes.Control,
                    color = if (picked) MizuColors.CardHi else MizuColors.Inset,
                    border = BorderStroke(if (picked) 2.dp else 1.dp, if (picked) MizuColors.Accent else MizuColors.Line)
                ) {
                    Column(
                        Modifier.padding(Space.s).clearAndSetSemantics {},
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CharacterCanvas(buddy, if (open) 1f else 0f, Modifier.height(56.dp), mood = if (picked) Mood.HAPPY else Mood.NORMAL)
                        Text(
                            if (open) buddy.name else stringResource(R.string.island_crew_locked),
                            color = if (open) MizuColors.Text else MizuColors.Muted, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Button(
            onClick = { onSave(chosen) },
            enabled = chosen.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = MizuShapes.Control
        ) { Text(stringResource(R.string.island_crew_save), fontWeight = FontWeight.Bold) }
    }
}
