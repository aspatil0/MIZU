package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.cloud.SyncStatus
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppMode
import com.devinetech.mizu.data.Field
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.canCreateAccount
import com.devinetech.mizu.data.hasAccount
import com.devinetech.mizu.data.isGuest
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
import com.devinetech.mizu.ui.components.translated
import com.devinetech.mizu.ui.isBusy
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/** What people can do with their account. The view model provides all of these. */
class AccountActions(
    val saveProfile: (Profile) -> Unit = {},
    val changePassword: (current: String, new: String) -> Unit = { _, _ -> },
    val logOut: (force: Boolean) -> Unit = {},
    val delete: (password: String) -> Unit = {},
    val clearResult: () -> Unit = {},
    val createAccount: () -> Unit = {},
    val syncNow: () -> Unit = {},
    val reconnect: (password: String) -> Unit = {}
)

private enum class AccountPage { MAIN, EDIT, PASSWORD, DELETE, RECONNECT }

/**
 * Settings › Account, and the pages it opens. Passwords are typed on full pages: a text box
 * inside an AlertDialog never settles in tests, and pages work better with the keyboard open.
 */
@Composable
fun AccountScreen(
    data: AppData, work: AccountWork, actions: AccountActions, onBack: () -> Unit, sync: SyncStatus? = null
) {
    var page by rememberSaveable { mutableStateOf(AccountPage.MAIN) }
    var loggingOut by rememberSaveable { mutableStateOf(false) }

    fun open(next: AccountPage) {
        if (work.isBusy) return
        actions.clearResult()
        page = next
    }

    BackHandler(enabled = page != AccountPage.MAIN) { open(AccountPage.MAIN) }
    // Back to the main page, which shows the message. This doesn't clear it, unlike open().
    LaunchedEffect(work) { if (work is AccountWork.Done) page = AccountPage.MAIN }
    // An old message shouldn't still be here the next time this page opens.
    LaunchedEffect(Unit) { actions.clearResult() }

    AnimatedContent(
        targetState = page,
        transitionSpec = { slidePage(forward = targetState > initialState) },
        label = "accountPage"
    ) { shown ->
        val profile = data.profile
        when {
            shown == AccountPage.EDIT && profile != null -> OnboardingScreen(
                initial = profile,
                onSave = {
                    actions.saveProfile(it)
                    open(AccountPage.MAIN)
                },
                onCancel = { open(AccountPage.MAIN) },
                minAge = data.profileMinAge
            )
            shown == AccountPage.PASSWORD -> ChangePasswordPage(
                work, actions.changePassword, actions.clearResult, onBack = { open(AccountPage.MAIN) }
            )
            shown == AccountPage.DELETE -> DeleteAccountPage(
                work, actions.delete, actions.clearResult, onBack = { open(AccountPage.MAIN) }
            )
            shown == AccountPage.RECONNECT -> ReconnectPage(
                data.account?.email.orEmpty(), work, actions.reconnect, actions.clearResult,
                onBack = { open(AccountPage.MAIN) }
            )
            else -> AccountMain(
                data, work, sync, actions.syncNow,
                onPage = { open(it) },
                onLogOut = {
                    actions.clearResult()
                    loggingOut = true
                },
                onCreate = actions.createAccount,
                onBack = onBack
            )
        }
    }

    if (loggingOut) {
        LogOutDialog(work, actions.logOut, onClose = { if (!work.isBusy) loggingOut = false })
    }
}

@Composable
private fun AccountMain(
    data: AppData, work: AccountWork, sync: SyncStatus?, onSync: () -> Unit,
    onPage: (AccountPage) -> Unit, onLogOut: () -> Unit, onCreate: () -> Unit, onBack: () -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        ScreenHeader(stringResource(R.string.page_account), onBack) { if (data.isGuest) GuestChip() }
        MizuCard {
            Text(
                data.profile?.name.orEmpty(), color = MizuColors.Text, fontSize = 22.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
            )
            Text(
                data.account?.email ?: stringResource(R.string.acct_none),
                color = MizuColors.Muted, fontSize = 15.sp, lineHeight = 21.sp
            )
            if (sync != null) SyncRow(sync, onSync, onReconnect = { onPage(AccountPage.RECONNECT) })
        }
        if (data.deletingAccount) {
            ErrorCard(stringResource(R.string.acct_not_deleted))
        }
        AccountResult(work)
        if (!data.hasAccount) BackUpCard(data.canCreateAccount, onCreate)
        GlassSurface {
            Column {
                MenuRow(Icons.Filled.Edit, stringResource(R.string.edit_profile), stringResource(R.string.edit_profile_sub)) {
                    onPage(AccountPage.EDIT)
                }
                if (data.mode == AppMode.ACCOUNT) {
                    HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                    MenuRow(Icons.Filled.Lock, stringResource(R.string.change_password)) { onPage(AccountPage.PASSWORD) }
                    HorizontalDivider(Modifier.padding(horizontal = Space.l), color = MizuColors.Line)
                    MenuRow(Icons.AutoMirrored.Filled.ExitToApp, stringResource(R.string.log_out), onClick = onLogOut)
                }
            }
        }
        if (data.mode == AppMode.ACCOUNT) {
            SectionLabel(stringResource(R.string.delete_account))
            GlassSurface {
                MenuRow(
                    Icons.Filled.Delete, stringResource(R.string.delete_my), stringResource(R.string.delete_my_sub)
                ) { onPage(AccountPage.DELETE) }
            }
        }
    }
}

/** Whether everything is safely in the cloud. TalkBack reads it out when it changes. */
@Composable
internal fun SyncRow(status: SyncStatus, onSync: () -> Unit, onReconnect: () -> Unit) {
    Text(
        translated(status.label),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = if (status == SyncStatus.SAVED || status == SyncStatus.SAVING) MizuColors.Link else MizuColors.AmberText,
        fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold
    )
    if (status == SyncStatus.OFFLINE || status == SyncStatus.FAILED) {
        TextButton(onClick = onSync) { Text(stringResource(R.string.try_now), color = MizuColors.Link, fontWeight = FontWeight.Bold) }
    }
    if (status == SyncStatus.SIGNED_OUT) {
        TextButton(onClick = onReconnect) {
            Text(stringResource(R.string.log_in_again), color = MizuColors.Link, fontWeight = FontWeight.Bold)
        }
    }
}

/** A full page with text boxes. Its button stays above the keyboard. */
@Composable
private fun FormPage(
    title: String, onBack: () -> Unit,
    button: @Composable () -> Unit, content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(Space.screen),
            verticalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            ScreenHeader(title, onBack)
            content()
        }
        Column(Modifier.padding(horizontal = Space.screen, vertical = Space.m)) { button() }
    }
}

/** @param onEdit clears an earlier error, because what caused it may have changed. */
@Composable
internal fun ChangePasswordPage(
    work: AccountWork, onChange: (current: String, new: String) -> Unit, onEdit: () -> Unit, onBack: () -> Unit
) {
    // Passwords are never saved, so these aren't rememberSaveable.
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var errors by remember { mutableStateOf(emptyMap<Field, String>()) }
    val working = work.isBusy

    FormPage(
        stringResource(R.string.change_password), onBack,
        button = {
            MainButton(
                if (working) stringResource(R.string.please_wait) else stringResource(R.string.save_new_password),
                onClick = {
                    errors = newPasswordErrors(current, new, confirm)
                    if (errors.isEmpty()) onChange(current, new)
                },
                enabled = !working
            )
        }
    ) {
        PasswordField(
            stringResource(R.string.current_password), current,
            {
                current = it
                onEdit()
            },
            Modifier.fillMaxWidth(), errors[Field.CURRENT_PASSWORD]
        )
        PasswordField(
            stringResource(R.string.new_password), new,
            {
                new = it
                onEdit()
            },
            Modifier.fillMaxWidth(), errors[Field.PASSWORD], autofill = ContentType.NewPassword
        )
        passwordStrength(new)?.let { StrengthMeter(it) }
        PasswordField(
            stringResource(R.string.confirm_new), confirm, { confirm = it }, Modifier.fillMaxWidth(), errors[Field.CONFIRM],
            imeAction = ImeAction.Done, autofill = ContentType.NewPassword
        )
        if (work is AccountWork.Failed) ErrorCard(work.error.message)
    }
}

/** @param onEdit clears an earlier error, because what caused it may have changed. */
@Composable
internal fun DeleteAccountPage(
    work: AccountWork, onDelete: (password: String) -> Unit, onEdit: () -> Unit, onBack: () -> Unit
) {
    var password by remember { mutableStateOf("") } // never saved
    var error by remember { mutableStateOf<String?>(null) }
    val working = work.isBusy

    FormPage(
        stringResource(R.string.delete_title), onBack,
        button = {
            OutlinedButton(
                onClick = {
                    error = if (password.isEmpty()) "Please enter your password." else null
                    if (error == null) onDelete(password)
                },
                enabled = !working,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = MizuShapes.Control,
                border = BorderStroke(2.dp, if (working) MizuColors.Line else MizuColors.Red),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MizuColors.Card, contentColor = MizuColors.Red
                )
            ) {
                Text(
                    if (working) stringResource(R.string.deleting) else stringResource(R.string.delete_for_good),
                    fontWeight = FontWeight.Bold, fontSize = 17.sp
                )
            }
        }
    ) {
        Text(
            stringResource(R.string.delete_text),
            color = MizuColors.Text, fontSize = 16.sp, lineHeight = 23.sp
        )
        PasswordField(
            stringResource(R.string.field_password), password,
            {
                password = it
                error = null
                onEdit()
            },
            Modifier.fillMaxWidth(), error, imeAction = ImeAction.Done
        )
        if (work is AccountWork.Failed) ErrorCard(work.error.message)
    }
}

/** The login has stopped working. Everything on the phone stays, and only the password is needed. */
@Composable
internal fun ReconnectPage(
    email: String, work: AccountWork, onReconnect: (password: String) -> Unit, onEdit: () -> Unit, onBack: () -> Unit
) {
    var password by remember { mutableStateOf("") } // never saved
    var error by remember { mutableStateOf<String?>(null) }

    FormPage(
        stringResource(R.string.log_in_again), onBack,
        button = {
            MainButton(
                if (work.isBusy) stringResource(R.string.please_wait) else stringResource(R.string.continue_button),
                onClick = {
                    error = if (password.isEmpty()) "Please enter your password." else null
                    if (error == null) onReconnect(password)
                },
                enabled = !work.isBusy
            )
        }
    ) {
        Text(
            stringResource(R.string.reconnect_text, email),
            color = MizuColors.Text, fontSize = 16.sp, lineHeight = 23.sp
        )
        PasswordField(
            stringResource(R.string.field_password), password,
            {
                password = it
                error = null
                onEdit()
            },
            Modifier.fillMaxWidth(), error, imeAction = ImeAction.Done
        )
        if (work is AccountWork.Failed) ErrorCard(work.error.message)
    }
}

/** If something isn't in the cloud yet, logging out anyway is a separate, clearly marked choice. */
@Composable
private fun LogOutDialog(work: AccountWork, onLogOut: (force: Boolean) -> Unit, onClose: () -> Unit) {
    val failure = (work as? AccountWork.Failed)?.error
    val unsaved = failure == CloudError.UNSAVED
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = MizuColors.Sheet,
        title = { Text(if (unsaved) stringResource(R.string.not_all_saved) else stringResource(R.string.log_out_q)) },
        text = {
            Text(
                failure?.let { translated(it.message) } ?: stringResource(R.string.log_out_text)
            )
        },
        confirmButton = {
            TextButton(onClick = { onLogOut(false) }, enabled = !work.isBusy) {
                Text(
                    when {
                        work.isBusy -> stringResource(R.string.please_wait)
                        unsaved -> stringResource(R.string.guide_try_again)
                        else -> stringResource(R.string.log_out)
                    },
                    color = if (work.isBusy) MizuColors.Muted else MizuColors.Link, fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (unsaved) {
                TextButton(onClick = { onLogOut(true) }) { Text(stringResource(R.string.log_out_lose), color = MizuColors.Red) }
            }
            TextButton(onClick = onClose, enabled = !work.isBusy) { Text(stringResource(R.string.cancel), color = MizuColors.Muted) }
        }
    )
}
