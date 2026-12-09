package com.devinetech.mizu.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.formatMl
import com.devinetech.mizu.ui.theme.MizuColors

/** Something to tell or ask the user after they tried to add a drink. */
sealed interface WaterPrompt {
    /** Not saved yet: it's logged only if the user says Yes. */
    data class ConfirmBurst(val drink: Drink, val ml: Int) : WaterPrompt
    data object TooMuch : WaterPrompt
    data object DailyCap : WaterPrompt
}

@Composable
fun WaterPromptDialog(prompt: WaterPrompt, onYes: (WaterPrompt.ConfirmBurst) -> Unit, onDismiss: () -> Unit) {
    when (prompt) {
        is WaterPrompt.ConfirmBurst -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MizuColors.Sheet,
            title = { Text(stringResource(R.string.burst_q_title)) },
            text = { Text(stringResource(R.string.burst_q_text, formatMl(prompt.ml), prompt.drink.noun)) },
            confirmButton = {
                TextButton(onClick = { onYes(prompt) }) { Text(stringResource(R.string.yes), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.undo)) } }
        )
        WaterPrompt.TooMuch -> Message(
            stringResource(R.string.plenty_title),
            stringResource(R.string.plenty_text, WaterLimits.WARN_PERCENT / 100),
            onDismiss
        )
        WaterPrompt.DailyCap -> Message(
            stringResource(R.string.cap_app_title),
            stringResource(R.string.cap_app_text, WaterLimits.DAILY_CAP_ML / 1000),
            onDismiss
        )
    }
}

@Composable
private fun Message(title: String, text: String, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MizuColors.Sheet,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.got_it), fontWeight = FontWeight.Bold) } }
)
