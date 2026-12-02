package com.devinetech.mizu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.PasswordStrength
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/**
 * A text box that shows its error underneath.
 *
 * @param autofill tells password managers what goes here.
 */
@Composable
fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    autofill: ContentType? = null,
    hidden: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.semantics { if (autofill != null) contentType = autofill },
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(translated(it), fontSize = 13.sp) } },
        trailingIcon = trailing,
        visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard, capitalization = capitalization, imeAction = imeAction
        ),
        shape = MizuShapes.Control,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MizuColors.Text,
            unfocusedTextColor = MizuColors.Text,
            errorTextColor = MizuColors.Text,
            focusedBorderColor = MizuColors.Accent,
            unfocusedBorderColor = MizuColors.Line,
            errorBorderColor = MizuColors.Red,
            focusedContainerColor = MizuColors.Card,
            unfocusedContainerColor = MizuColors.Card,
            errorContainerColor = MizuColors.Card,
            focusedLabelColor = MizuColors.Link,
            unfocusedLabelColor = MizuColors.Muted,
            errorLabelColor = MizuColors.Red,
            errorSupportingTextColor = MizuColors.Red,
            cursorColor = MizuColors.Accent,
            errorCursorColor = MizuColors.Red
        )
    )
}

/** A password box with Show and Hide. Keep its value in `remember`, so it's never saved. */
@Composable
fun PasswordField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    autofill: ContentType = ContentType.Password
) {
    var shown by remember { mutableStateOf(false) }
    FormField(
        label, value, onChange, modifier, error,
        keyboard = KeyboardType.Password, imeAction = imeAction, autofill = autofill, hidden = !shown,
        trailing = {
            val action = stringResource(if (shown) R.string.hide else R.string.show)
            val spoken = stringResource(if (shown) R.string.hide_field else R.string.show_field, label.lowercase())
            TextButton(
                onClick = { shown = !shown },
                modifier = Modifier.semantics { contentDescription = spoken }
            ) {
                Text(
                    action, modifier = Modifier.clearAndSetSemantics {},
                    color = MizuColors.Link, fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
fun StrengthMeter(strength: PasswordStrength, modifier: Modifier = Modifier) {
    val spoken = stringResource(R.string.strength_label, translated(strength.label))
    val color = when (strength) {
        PasswordStrength.WEAK -> MizuColors.Red
        PasswordStrength.GOOD -> MizuColors.Amber
        PasswordStrength.STRONG -> MizuColors.Accent
    }
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spoken },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        repeat(PasswordStrength.entries.size) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(MizuShapes.Pill)
                    .background(if (i < strength.level) color else MizuColors.Track)
            )
        }
        Text(translated(strength.label), color = MizuColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
