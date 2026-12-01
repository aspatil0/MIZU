package com.devinetech.mizu.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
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
            containerColor = MizuColors.Card,
            title = { Text("That's a lot at once") },
            text = {
                Text(
                    "Did you really drink this? If it was an extra tap, choose Undo and this " +
                        "${formatMl(prompt.ml)} ml of ${prompt.drink.noun} won't be added."
                )
            },
            confirmButton = {
                TextButton(onClick = { onYes(prompt) }) { Text("Yes", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Undo") } }
        )
        WaterPrompt.TooMuch -> Message(
            "You've had plenty today 💙",
            "That's ${WaterLimits.WARN_PERCENT / 100} times your goal. Drinking too much water quickly " +
                "can be harmful, so take a break and sip slowly if you're thirsty.",
            onDismiss
        )
        WaterPrompt.DailyCap -> Message(
            "That's it for today 💙",
            "Mizu logs up to ${WaterLimits.DAILY_CAP_ML / 1000} litres a day, and this drink would go over. " +
                "Time to rest. See you tomorrow!",
            onDismiss
        )
    }
}

@Composable
private fun Message(title: String, text: String, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MizuColors.Card,
    title = { Text(title) },
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onDismiss) { Text("Got it", fontWeight = FontWeight.Bold) } }
)
