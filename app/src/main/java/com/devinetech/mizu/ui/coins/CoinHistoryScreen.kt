package com.devinetech.mizu.ui.coins

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.CoinEntry
import com.devinetech.mizu.data.CoinReason
import com.devinetech.mizu.data.GOAL_COINS
import com.devinetech.mizu.data.MoriLand
import com.devinetech.mizu.data.MoriSpecies
import com.devinetech.mizu.data.TREE_COINS
import com.devinetech.mizu.data.coinState
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.mori.Coin
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.focusNumber
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * The coin history: the balance, then every coin earned or spent, newest first, with the date, the
 * reason, the amount and the balance after it. Everything comes from coinState (Coins.kt).
 */

@Composable
fun CoinHistoryScreen(data: AppData, onBack: () -> Unit) {
    val state = remember(data) { data.coinState() }
    val rows = remember(state) { state.history.asReversed() }
    val format = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader(stringResource(R.string.coins_title), onBack) }
        item {
            val label = androidx.compose.ui.res.pluralStringResource(R.plurals.mori_coins, state.balance, state.balance)
            Row(
                Modifier.padding(vertical = 4.dp).clearAndSetSemantics { contentDescription = label },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Coin(Modifier.size(30.dp))
                Spacer(Modifier.width(12.dp))
                Text(state.balance.toString(), style = focusNumber(44), color = MizuColors.Text)
            }
        }
        item {
            Text(stringResource(R.string.coins_note, GOAL_COINS, TREE_COINS), color = MizuColors.Muted, fontSize = 14.sp)
        }
        if (rows.isEmpty()) item {
            Text(stringResource(R.string.coins_empty), color = MizuColors.Text, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp))
        }
        // No keys: several trees can grow full in the same moment, with the same details.
        items(rows) { row -> CoinRow(row, format) }
    }
}

@Composable
private fun reasonText(e: CoinEntry): String = when (e.reason) {
    CoinReason.GOAL -> stringResource(R.string.coins_reason_goal)
    CoinReason.TREE -> stringResource(R.string.coins_reason_tree, stringResource(MoriSpecies.byId(e.item)?.nameRes ?: R.string.mori_tree_neem))
    CoinReason.LAND -> stringResource(R.string.coins_reason_land, stringResource(MoriLand.byId(e.item)?.nameRes ?: R.string.mori_land_home))
    CoinReason.SPECIES -> stringResource(R.string.coins_reason_species, stringResource(MoriSpecies.byId(e.item)?.nameRes ?: R.string.mori_tree_neem))
}

@Composable
private fun CoinRow(e: CoinEntry, format: DateTimeFormatter) {
    val date = e.date.format(format)
    val reason = reasonText(e)
    val label = if (e.amount >= 0) stringResource(R.string.coins_row_plus, date, reason, e.amount, e.balance)
    else stringResource(R.string.coins_row_minus, date, reason, -e.amount, e.balance)
    GlassSurface(Modifier.clearAndSetSemantics { contentDescription = label }) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(reason, color = MizuColors.Text, fontSize = 15.sp)
                Text(date, color = MizuColors.Muted, fontSize = 13.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    if (e.amount >= 0) "+${e.amount}" else "−${-e.amount}",
                    color = if (e.amount >= 0) MizuColors.Success else MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium
                )
                Text(stringResource(R.string.coins_balance_after, e.balance), color = MizuColors.Muted, fontSize = 12.sp)
            }
        }
    }
}
