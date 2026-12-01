package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Field
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.newPasswordErrors
import com.devinetech.mizu.data.passwordStrength
import com.devinetech.mizu.data.profileMinAge
import com.devinetech.mizu.ui.AccountWork
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.MenuRow
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.PasswordField
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.StrengthMeter
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

/** What people can do with their account. The view model provides all of these. */
class AccountActions(
    val saveProfile: (Profile) -> Unit = {},
    val changePassword: (current: String, new: String) -> Unit = { _, _ -> },
    val logOut: () -> Unit = {},
    val delete: (password: String) -> Unit = {},
    val clearResult: () -> Unit = {}
)

private enum class AccountDialog { PASSWORD, LOG_OUT, DELETE }

/** Settings › Account, and the profile editor it opens. */
@Composable
fun AccountScreen(data: AppData, work: AccountWork, actions: AccountActions, onBack: () -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<AccountDialog?>(null) }
    BackHandler(enabled = editing) { editing = false }
    LaunchedEffect(work) { if (work is AccountWork.Done) dialog = null }
    // An old message shouldn't still be here the next time this page opens.
    LaunchedEffect(Unit) { actions.clearResult() }

    fun open(next: AccountDialog) {
        actions.clearResult()
        dialog = next
    }

    AnimatedContent(
        targetState = editing,
        transitionSpec = { slidePage(forward = targetState) },
        label = "accountPage"
    ) { edit ->
        val profile = data.profile
        if (edit && profile != null) {
            OnboardingScreen(
                initial = profile,
                onSave = {
                    actions.saveProfile(it)
                    editing = false
                },
                onCancel = { editing = false },
                minAge = data.profileMinAge
            )
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Space.screen),
                verticalArrangement = Arrangement.spacedBy(Space.l)
            ) {
                ScreenHeader("Account", onBack)
                MizuCard {
                    Text(
                        profile?.name.orEmpty(), color = MizuColors.Text, fontSize = 22.sp,
                        fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        data.account?.email ?: "No account. Your progress is saved only on this phone.",
                        color = MizuColors.Muted, fontSize = 15.sp, lineHeight = 21.sp
                    )
                }
                if (data.deletingAccount) {
                    ErrorCard("Your account isn't fully deleted yet. Choose “Delete my account” to finish.")
                }
                if (dialog == null) AccountResult(work)
                GlassSurface {
                    Column {
                        MenuRow(Icons.Filled.Edit, "Edit profile", "Your daily targets update too") {
                            actions.clearResult()
                            editing = true
                        }
                        if (data.mode == AppMode.ACCOUNT) {
                            HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                            MenuRow(Icons.Filled.Lock, "Change password") { open(AccountDialog.PASSWORD) }
                            HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                            MenuRow(Icons.AutoMirrored.Filled.ExitToApp, "Log out") { open(AccountDialog.LOG_OUT) }
                        }
                    }
                }
                if (data.mode == AppMode.ACCOUNT) {
                    SectionLabel("Delete account")
                    GlassSurface {
                        MenuRow(
                            Icons.Filled.Delete, "Delete my account", "Deletes your account and all its data for good"
                        ) { open(AccountDialog.DELETE) }
                    }
                }
            }
        }
    }

    val close: () -> Unit = { if (work != AccountWork.Working) dialog = null }
    when (dialog) {
        AccountDialog.PASSWORD -> ChangePasswordDialog(work, actions, close)
        AccountDialog.LOG_OUT -> LogOutDialog(work, actions.logOut, close)
        AccountDialog.DELETE -> DeleteAccountDialog(work, actions, close)
        null -> Unit
    }
}

@Composable
private fun AccountAlert(
    title: String, confirm: String, work: AccountWork, danger: Boolean = false,
    onConfirm: () -> Unit, onClose: () -> Unit, content: @Composable () -> Unit
) {
    val working = work == AccountWork.Working
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = MizuColors.Card,
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                content()
                if (work is AccountWork.Failed) ErrorCard(work.error.message)
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !working) {
                Text(
                    if (working) "Please wait…" else confirm, fontWeight = FontWeight.Bold,
                    color = when {
                        working -> MizuColors.Muted
                        danger -> MizuColors.Red
                        else -> MizuColors.Link
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !working) { Text("Cancel", color = MizuColors.Muted) }
        }
    )
}

@Composable
private fun ChangePasswordDialog(work: AccountWork, actions: AccountActions, onClose: () -> Unit) {
    // Passwords are never saved, so these aren't rememberSaveable.
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf(emptyMap<Field, String>()) }
    AccountAlert(
        "Change password", "Change", work,
        onConfirm = {
            errors = newPasswordErrors(current, new, confirm)
            if (errors.isEmpty()) actions.changePassword(current, new)
        },
        onClose = onClose
    ) {
        PasswordFields(
            current, { current = it }, new, { new = it }, confirm, { confirm = it }, errors
        )
    }
}

@Composable
internal fun PasswordFields(
    current: String, onCurrent: (String) -> Unit,
    new: String, onNew: (String) -> Unit,
    confirm: String, onConfirm: (String) -> Unit,
    errors: Map<Field, String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        PasswordField(
            "Current password", current, onCurrent, Modifier.fillMaxWidth(), errors[Field.CURRENT_PASSWORD]
        )
        PasswordField(
            "New password", new, onNew, Modifier.fillMaxWidth(), errors[Field.PASSWORD],
            autofill = ContentType.NewPassword
        )
        passwordStrength(new)?.let { StrengthMeter(it) }
        PasswordField(
            "Confirm new password", confirm, onConfirm, Modifier.fillMaxWidth(), errors[Field.CONFIRM],
            imeAction = ImeAction.Done, autofill = ContentType.NewPassword
        )
    }
}

@Composable
private fun LogOutDialog(work: AccountWork, onLogOut: () -> Unit, onClose: () -> Unit) =
    AccountAlert("Log out?", "Log out", work, onConfirm = onLogOut, onClose = onClose) {
        Text(
            "This removes your progress from this phone. The copy in the cloud stays. " +
                "Log in again with the same email and password to get it back."
        )
    }

@Composable
private fun DeleteAccountDialog(work: AccountWork, actions: AccountActions, onClose: () -> Unit) {
    var password by remember { mutableStateOf("") } // never saved
    var error by remember { mutableStateOf<String?>(null) }
    AccountAlert(
        "Delete your account?", "Delete for good", work, danger = true,
        onConfirm = {
            error = if (password.isEmpty()) "Please enter your password." else null
            if (error == null) actions.delete(password)
        },
        onClose = onClose
    ) {
        Text(
            "This deletes your account, drinks, meals, streaks, badges, buddies and package, in the cloud " +
                "and on this phone. It can't be undone."
        )
        PasswordField(
            "Password", password, { password = it }, Modifier.fillMaxWidth(), error, imeAction = ImeAction.Done
        )
    }
}
