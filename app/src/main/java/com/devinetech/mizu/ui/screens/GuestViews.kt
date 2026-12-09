package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.MIN_ACCOUNT_AGE
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.accountErrors
import com.devinetech.mizu.data.guestWarningTxt
import com.devinetech.mizu.ui.AccountWork
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.RoundIconButton
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.isBusy
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space


/** A small reminder that nothing is backed up. */
@Composable
fun GuestChip(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.guest_chip),
        modifier = modifier
            .clip(MizuShapes.Pill)
            .background(MizuColors.CardHi)
            .padding(horizontal = Space.m, vertical = 6.dp),
        color = MizuColors.Link, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
    )
}

// ---------------------------------------------------------------------------
// Pop-ups. Never put a text box in one.
// ---------------------------------------------------------------------------

/** Shown before guest mode starts. Without [canCreate], there's no button to create an account instead. */
@Composable
fun GuestWarningDialog(
    canCreate: Boolean, onCreate: () -> Unit, onGuest: () -> Unit, onDismiss: () -> Unit
) = AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MizuColors.Sheet,
    icon = { Icon(Icons.Filled.Warning, contentDescription = stringResource(R.string.settings_warning), tint = MizuColors.AmberText) },
    title = { Text(stringResource(R.string.guest_before)) },
    text = { Text(guestWarningTxt(canCreate).text(), Modifier.verticalScroll(rememberScrollState())) },
    confirmButton = {
        if (canCreate) PrimaryButton(stringResource(R.string.create_instead), onCreate)
        else PrimaryButton(stringResource(R.string.continue_as_guest), onGuest)
    },
    dismissButton = {
        if (canCreate) {
            TextButton(onClick = onGuest) { Text(stringResource(R.string.continue_as_guest), color = MizuColors.Link) }
        } else {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.go_back), color = MizuColors.Muted) }
        }
    }
)

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) = Button(
    onClick = onClick,
    shape = MizuShapes.Control,
    colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
) { Text(text, fontWeight = FontWeight.Bold) }

/** Someone under 18 tried to make an account: explains why they can't, then warns about guest mode. */
@Composable
internal fun TooYoungPrompts(onGuest: () -> Unit, onDismiss: () -> Unit) {
    var explained by rememberSaveable { mutableStateOf(false) }
    if (!explained) TooYoungDialog(onGuest = { explained = true }, onDismiss = onDismiss)
    else GuestWarningDialog(canCreate = false, onCreate = {}, onGuest = onGuest, onDismiss = onDismiss)
}

/** A gentle reminder to create an account. */
@Composable
fun NudgeDialog(text: String, onCreate: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MizuColors.Sheet,
    title = { Text(stringResource(R.string.keep_safe)) },
    text = { Text(text) },
    confirmButton = { PrimaryButton(stringResource(R.string.create_account), onCreate) },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.not_now), color = MizuColors.Muted) } }
)

/** A guest tried to buy a package or enter a code. */
@Composable
fun PremiumNeedsAccountDialog(canCreate: Boolean, onCreate: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MizuColors.Sheet,
    title = { Text(stringResource(R.string.premium_needs)) },
    text = {
        Text(
            if (canCreate) stringResource(R.string.premium_needs_text)
            else stringResource(R.string.adults_only, MIN_ACCOUNT_AGE) + " " + stringResource(R.string.keep_free)
        )
    },
    confirmButton = {
        if (canCreate) PrimaryButton(stringResource(R.string.create_account), onCreate)
        else TextButton(onClick = onDismiss) { Text(stringResource(R.string.got_it), color = MizuColors.Link, fontWeight = FontWeight.Bold) }
    },
    dismissButton = {
        if (canCreate) TextButton(onClick = onDismiss) { Text(stringResource(R.string.not_now), color = MizuColors.Muted) }
    }
)

// ---------------------------------------------------------------------------
// Cards and pages
// ---------------------------------------------------------------------------

/** Always in Settings for anyone without an account. */
@Composable
fun BackUpCard(canCreate: Boolean, onCreate: () -> Unit) {
    MizuCard(border = MizuColors.AmberLine) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MizuColors.AmberText)
            Text(
                stringResource(if (canCreate) R.string.backup_title else R.string.settings_saved_on_phone),
                modifier = Modifier.semantics { heading() }, color = MizuColors.Text,
                fontSize = 19.sp, fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
            )
        }
        Text(guestWarningTxt(canCreate).text(), color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 20.sp)
        if (canCreate) MainButton(stringResource(R.string.create_free), onCreate)
    }
}

/** The Dojo for anyone without an account. */
@Composable
fun LockedDojo(canCreate: Boolean, onCreate: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        ScreenHeader(stringResource(R.string.page_dojo), onBack)
        MizuCard {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                CharacterCanvas(Buddies.byId("mizu"), 1f, Modifier.size(width = 120.dp, height = 144.dp))
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MizuColors.Accent)
                Text(
                    stringResource(if (canCreate) R.string.dojo_locked_create else R.string.dojo_locked_needs),
                    color = MizuColors.Text, fontSize = 20.sp, lineHeight = 26.sp, fontFamily = HeadingFont,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                )
                if (canCreate) {
                    MainButton(stringResource(R.string.create_account), onCreate)
                } else {
                    Text(
                        stringResource(R.string.adults_only, MIN_ACCOUNT_AGE) + " " + stringResource(R.string.dojo_locked_young),
                        color = MizuColors.Muted, fontSize = 15.sp, lineHeight = 21.sp, textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Turns a guest into an account user. The rest of their profile is already on the phone, so
 * this only asks for an email and a password, with their name filled in.
 */
@Composable
fun UpgradeFlow(
    profile: Profile, work: AccountWork,
    onSubmit: (email: String, password: String, profile: Profile) -> Unit,
    onEdit: () -> Unit, onLogin: (email: String) -> Unit, onClose: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var email by rememberSaveable { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    // Never saved.
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    val working = work.isBusy
    val errors = accountErrors(name, email, password, confirm, agreed)
    val goBack: () -> Unit = { if (!working) onClose() }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Box(Modifier.padding(horizontal = Space.screen, vertical = Space.m)) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), goBack)
        }
        Box(Modifier.weight(1f)) {
            StepPage(stringResource(R.string.backup_title), stringResource(R.string.everything_comes)) {
                AccountFields(
                    name = name, onName = { name = it.take(20) },
                    email = email,
                    onEmail = {
                        email = it
                        onEdit()
                    },
                    password = password,
                    onPassword = {
                        password = it
                        onEdit()
                    },
                    confirm = confirm, onConfirm = { confirm = it },
                    agreed = agreed, onAgreed = { agreed = it },
                    errors = if (tried) errors else emptyMap()
                )
                val failure = (work as? AccountWork.Failed)?.error
                if (failure != null) {
                    ErrorCard(failure.message) {
                        if (failure == CloudError.EMAIL_IN_USE) {
                            TextButton(onClick = { onLogin(email) }) {
                                Text(stringResource(R.string.log_in), color = MizuColors.Link, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        MainButton(
            stringResource(if (working) R.string.creating_account else R.string.create_account),
            onClick = {
                tried = true
                if (errors.isEmpty()) onSubmit(email, password, profile.copy(name = name.trim()))
            },
            modifier = Modifier.padding(horizontal = Space.screen).padding(top = Space.m),
            enabled = !working
        )
        TextButton(
            onClick = { onLogin(email) }, enabled = !working,
            modifier = Modifier.fillMaxWidth().padding(bottom = Space.s).heightIn(min = 48.dp)
        ) {
            Text(
                stringResource(R.string.have_account_log_in), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = if (working) MizuColors.Muted else MizuColors.Link
            )
        }
    }
}

/**
 * For anyone who used Mizu before accounts existed. Their progress stays whatever they choose,
 * and nobody under 18 is offered an account.
 */
@Composable
fun BackUpPromptScreen(canCreate: Boolean, onCreate: () -> Unit, onLogin: () -> Unit, onGuest: () -> Unit) {
    var warning by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Space.screen),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
        ) {
            CharacterCanvas(
                Buddies.byId("mizu"), 1f, Modifier.size(width = 150.dp, height = 180.dp), mood = Mood.HAPPY
            )
            Text(
                stringResource(if (canCreate) R.string.create_to_backup else R.string.progress_here),
                modifier = Modifier.semantics { heading() },
                color = MizuColors.Text, fontSize = 28.sp, lineHeight = 35.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            )
            Text(
                if (canCreate) stringResource(R.string.safe_on_phone)
                else guestWarningTxt(canCreateAccount = false).text(),
                color = MizuColors.Muted, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            if (canCreate) {
                MainButton(stringResource(R.string.create_account), onCreate)
                TextButton(onClick = onLogin, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(
                        stringResource(R.string.have_account), color = MizuColors.Link, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = { warning = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(
                        stringResource(R.string.continue_as_guest), color = MizuColors.Muted, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                MainButton(stringResource(R.string.continue_as_guest), onGuest) // the warning is already on this page
            }
        }
    }

    if (warning) {
        GuestWarningDialog(
            canCreate = true,
            onCreate = {
                warning = false
                onCreate()
            },
            onGuest = {
                warning = false
                onGuest()
            },
            onDismiss = { warning = false }
        )
    }
}

/** Shown once a guest's progress is all in the cloud. */
@Composable
fun BackedUpScreen(onContinue: () -> Unit) {
    val mizu = remember { Buddies.byId("mizu") }
    BackHandler(onBack = onContinue)
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(Space.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(width = 270.dp, height = 250.dp), contentAlignment = Alignment.Center) {
            LightRays(Color(mizu.accent), Modifier.fillMaxSize())
            CharacterCanvas(mizu, 1f, Modifier.size(width = 170.dp, height = 204.dp), mood = Mood.HAPPY)
        }
        Text(
            stringResource(R.string.safe_in_cloud),
            modifier = Modifier.semantics { heading() },
            color = MizuColors.Text, fontSize = 28.sp, lineHeight = 35.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
        )
        MainButton(stringResource(R.string.continue_button), onContinue)
    }
}
