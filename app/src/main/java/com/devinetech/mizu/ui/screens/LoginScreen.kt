package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.Field
import com.devinetech.mizu.data.emailError
import com.devinetech.mizu.data.loginErrors
import com.devinetech.mizu.ui.AccountWork
import com.devinetech.mizu.ui.characters.FillingCharacter
import com.devinetech.mizu.ui.components.FormField
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.PasswordField
import com.devinetech.mizu.ui.components.RoundIconButton
import com.devinetech.mizu.ui.components.translated
import com.devinetech.mizu.ui.isBusy
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

/**
 * Log in, or get an email to reset the password.
 *
 * @param startEmail filled in when sign-up finds that the email already has an account.
 * @param hasProgress a guest is logging in, so what's on this phone is added to the account.
 */
@Composable
fun LoginScreen(
    work: AccountWork,
    startEmail: String,
    onLogin: (email: String, password: String) -> Unit,
    onForgot: (email: String) -> Unit,
    onEdit: () -> Unit,
    onSignUp: () -> Unit,
    onClose: () -> Unit,
    hasProgress: Boolean = false
) {
    var email by rememberSaveable { mutableStateOf(startEmail) }
    var password by remember { mutableStateOf("") } // never saved
    var errors by remember { mutableStateOf(emptyMap<Field, String>()) }
    val working = work.isBusy
    val goBack = { if (!working) onClose() }
    BackHandler(onBack = goBack)

    // Shown from here, so if it fails, the email they typed is still filled in.
    if (work is AccountWork.Restoring) {
        RestoringScreen(work.days)
        return
    }

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Column(Modifier.padding(horizontal = Space.screen, vertical = Space.m)) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), goBack)
        }
        Column(Modifier.weight(1f)) {
            StepPage(stringResource(R.string.welcome_back), stringResource(R.string.good_to_see)) {
                if (hasProgress) {
                    Text(
                        stringResource(R.string.login_added),
                        color = MizuColors.Text, fontSize = 15.sp, lineHeight = 21.sp
                    )
                }
                FormField(
                    stringResource(R.string.field_email), email,
                    {
                        email = it
                        errors = errors - Field.EMAIL
                        onEdit()
                    },
                    Modifier.fillMaxWidth(), errors[Field.EMAIL],
                    keyboard = KeyboardType.Email, autofill = ContentType.EmailAddress
                )
                PasswordField(
                    stringResource(R.string.field_password), password,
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
                        stringResource(R.string.forgot), fontWeight = FontWeight.Bold,
                        color = if (working) MizuColors.Muted else MizuColors.Link
                    )
                }
                AccountResult(work)
            }
        }
        Column(Modifier.padding(horizontal = Space.screen, vertical = Space.m)) {
            MainButton(
                if (working) stringResource(R.string.please_wait) else stringResource(R.string.log_in),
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
                    stringResource(R.string.new_here), fontSize = 15.sp, fontWeight = FontWeight.Bold,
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
                translated(work.message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MizuColors.Text, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold
            )
        }
        AccountWork.Idle, AccountWork.Working, is AccountWork.Restoring -> Unit
    }
}

/** Shown while everything is downloaded. The app opens only once it's all there. */
@Composable
internal fun RestoringScreen(days: Int) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(Space.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
    ) {
        FillingCharacter(
            // How many days there are in total isn't known, so this keeps rising without getting full.
            Buddies.byId("mizu"), 0.95f - 0.8f / (1f + days / 100f), bumpKey = 0,
            Modifier.size(width = 180.dp, height = 216.dp).clearAndSetSemantics {}
        )
        Text(
            stringResource(R.string.restoring),
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            color = MizuColors.Text, fontSize = 28.sp, lineHeight = 34.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
        )
        Text(
            when (days) {
                0 -> stringResource(R.string.moment)
                1 -> stringResource(R.string.days_so_far_one)
                else -> stringResource(R.string.days_so_far, days)
            },
            color = MizuColors.Muted, fontSize = 16.sp, textAlign = TextAlign.Center
        )
    }
}
