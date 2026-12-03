package com.devinetech.mizu.ui.island

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.IslandRules
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

class IslandSettingsActions(
    val onName: (String) -> Unit = {},
    val onGentle: (Boolean) -> Unit = {},
    val onNotify: (Boolean) -> Unit = {}
)

/** Settings > Island: the island's name, gentle mode and island notifications. A page, because it has a text box. */
@Composable
fun IslandSettingsScreen(data: AppData, actions: IslandSettingsActions, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(data.island.name) }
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
        ScreenHeader(stringResource(R.string.page_island), onBack)
        MizuCard {
            SectionLabel(stringResource(R.string.island_name_label))
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(IslandRules.NAME_MAX)
                    actions.onName(name)
                },
                placeholder = { Text(stringResource(R.string.island_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = { Text("${name.length} / ${IslandRules.NAME_MAX}") }
            )
        }
        MizuCard {
            Switched(stringResource(R.string.island_gentle), data.island.gentle, actions.onGentle)
            Text(stringResource(R.string.island_gentle_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
            Switched(stringResource(R.string.island_notify), data.island.notify, actions.onNotify)
            Text(stringResource(R.string.island_notify_note), color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun Switched(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = on, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Switch(checked = on, onCheckedChange = null)
    }
}
