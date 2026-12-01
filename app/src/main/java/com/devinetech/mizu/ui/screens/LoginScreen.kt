package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Field
import com.devinetech.mizu.data.emailError
import com.devinetech.mizu.data.loginErrors
import com.devinetech.mizu.ui.AccountWork
import com.devinetech.mizu.ui.components.FormField
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.PasswordField
import com.devinetech.mizu.ui.components.RoundIconButton
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

/**
 * Log in, or get an email to reset the password.
 *
 * @param startEmail filled in when sign-up finds that the email already has an account.
 */
@Composable
fun LoginScreen(
    work: AccountWork,
    startEmail: String,
    onLogin: (email: String, password: String) -> Unit,
    onForgot: (email: String) -> Unit,
    onEdit: () -> Unit,
    onSignUp: () -> Unit,
    onClose: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf(startEmail) }
    var password by remember { mutableStateOf("") } // never saved
    var errors by remember { mutableStateOf(emptyMap<Field, String>()) }
    val working = work == AccountWork.Working
    val goBack = { if (!working) onClose() }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Column(Modifier.padding(horizontal = Space.screen, vertical = Space.m)) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", goBack)
        }
        Column(Modifier.weight(1f)) {
            StepPage("Welcome back!", "Good to see you again!") {
                FormField(
                    "Email", email,
                    {
                        email = it
                        errors = errors - Field.EMAIL
                        onEdit()
                    },
                    Modifier.fillMaxWidth(), errors[Field.EMAIL],
                    keyboard = KeyboardType.Email, autofill = ContentType.EmailAddress
                )
                PasswordField(
                    "Password", password,
                    {
                        password = it
                        errors = errors - Field.PASSWORD
                        onEdit()
                    },
                    Modifier.fillMaxWidth(), errors[Field.PASSWORD], imeAction = ImeAction.Done
                )
                TextButton(
                    onClick = {
                        val problem = emailError(email)
                        errors = if (problem == null) emptyMap() else mapOf(Field.EMAIL to problem)
                        if (problem == null) onForgot(email)
                    },
                    enabled = !working,
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp)
                ) {
                    Text(
                        "Forgot password?", fontWeight = FontWeight.Bold,
                        color = if (working) MizuColors.Muted else MizuColors.Link
                    )
                }
                AccountResult(work)
            }
        }
        Column(Modifier.padding(horizontal = Space.screen, vertical = Space.m)) {
            MainButton(
                if (working) "Please wait…" else "Log in",
                onClick = {
                    errors = loginErrors(email, password)
                    if (errors.isEmpty()) onLogin(email, password)
                },
                enabled = !working
            )
            TextButton(
                onClick = onSignUp, enabled = !working,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(
                    "New here? Create an account", fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = if (working) MizuColors.Muted else MizuColors.Link
                )
            }
        }
    }
}

/** What happened: an error, or a message that it worked. TalkBack reads it out. */
@Composable
internal fun AccountResult(work: AccountWork) {
    when (work) {
        is AccountWork.Failed -> ErrorCard(work.error.message)
        is AccountWork.Done -> MizuCard(border = MizuColors.Accent) {
            Text(
                work.message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MizuColors.Text, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold
            )
        }
        AccountWork.Idle, AccountWork.Working -> Unit
    }
}
