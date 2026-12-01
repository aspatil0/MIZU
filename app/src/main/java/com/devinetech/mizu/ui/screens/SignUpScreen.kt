package com.devinetech.mizu.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.cloud.CloudError
import com.devinetech.mizu.data.Activity
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.CLOUD_NOTICE
import com.devinetech.mizu.data.Climate
import com.devinetech.mizu.data.Field
import com.devinetech.mizu.data.Goal
import com.devinetech.mizu.data.MIN_ACCOUNT_AGE
import com.devinetech.mizu.data.PRIVACY_URL
import com.devinetech.mizu.data.Profile
import com.devinetech.mizu.data.ProfileDraft
import com.devinetech.mizu.data.Sex
import com.devinetech.mizu.data.accountErrors
import com.devinetech.mizu.data.nameError
import com.devinetech.mizu.data.passwordStrength
import com.devinetech.mizu.ui.AccountWork
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.FillingCharacter
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.ChoiceRow
import com.devinetech.mizu.ui.components.FormField
import com.devinetech.mizu.ui.components.MissionCard
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.PasswordField
import com.devinetech.mizu.ui.components.ProgressBar
import com.devinetech.mizu.ui.components.RoundIconButton
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.components.StrengthMeter
import com.devinetech.mizu.ui.components.rememberHaptics
import com.devinetech.mizu.ui.components.slidePage
import com.devinetech.mizu.ui.isBusy
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

private val DraftSaver = Saver<ProfileDraft, String>(
    save = { Json.encodeToString(ProfileDraft.serializer(), it) },
    restore = { runCatching { Json.decodeFromString(ProfileDraft.serializer(), it) }.getOrNull() }
)

private const val ACCOUNT = 0
private const val BODY = 1
private const val GOAL = 2
private const val STEPS = 3

private val TITLES = listOf("Create your account", "About you", "Your goal")
private val CHEERS = listOf("Let's keep your progress safe!", "You're doing great!", "Last step. Almost there!")

/** Errors that are fixed on the first step. */
private val ACCOUNT_STEP_ERRORS =
    setOf(CloudError.EMAIL_IN_USE, CloudError.INVALID_EMAIL, CloudError.WEAK_PASSWORD)

/**
 * The three sign-up steps. The account is created only after the last one, so nothing is sent
 * to the cloud for anyone under 18.
 *
 * @param onEdit clears an error from the cloud, because what caused it may have changed.
 * @param startStep the last three are only for tests.
 */
@Composable
fun SignUpFlow(
    work: AccountWork,
    onSubmit: (email: String, password: String, profile: Profile) -> Unit,
    onEdit: () -> Unit,
    onLogin: (email: String) -> Unit,
    onGuest: () -> Unit,
    onClose: () -> Unit,
    startStep: Int = ACCOUNT,
    startDraft: ProfileDraft = ProfileDraft(),
    showErrors: Boolean = false
) {
    var step by rememberSaveable { mutableIntStateOf(startStep) }
    // Errors appear once someone tries to leave a step, not while they're still typing.
    var triedStep by rememberSaveable { mutableIntStateOf(if (showErrors) startStep else -1) }
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(startDraft) }
    var email by rememberSaveable { mutableStateOf("") }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var tooYoung by rememberSaveable { mutableStateOf(false) }
    // Never saved, not even by Android. If it closes the app, they have to be typed again.
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    val working = work.isBusy
    val failure = (work as? AccountWork.Failed)?.error
    val accountProblems = accountErrors(draft.name, email, password, confirm, agreed)

    LaunchedEffect(failure) { if (failure in ACCOUNT_STEP_ERRORS) step = ACCOUNT }

    fun next() {
        triedStep = step
        val profile = draft.toProfile()
        when {
            step == ACCOUNT -> if (accountProblems.isEmpty()) step = BODY
            // Checked before the other details, so a minor isn't asked for any more of them.
            draft.isTooYoungForAccount -> tooYoung = true
            step == BODY -> if (draft.bodyErrors().isEmpty()) step = GOAL
            accountProblems.isNotEmpty() -> {
                triedStep = ACCOUNT
                step = ACCOUNT
            }
            profile == null -> {
                triedStep = BODY
                step = BODY
            }
            else -> onSubmit(email, password, profile)
        }
    }

    StepsFrame(
        step = step, steps = STEPS, working = working,
        button = when {
            working -> "Creating your account…"
            step == GOAL -> "Create account"
            else -> "Next"
        },
        onBack = { if (step > ACCOUNT) step-- else onClose() },
        onNext = ::next
    ) { shown ->
        val tried = triedStep == shown
        StepPage(TITLES[shown], CHEERS[shown]) {
            when (shown) {
                ACCOUNT -> AccountFields(
                    name = draft.name, onName = { draft = draft.copy(name = it.take(20)) },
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
                    errors = if (tried) accountProblems else emptyMap()
                )
                BODY -> BodyFields(draft, { draft = it }, if (tried) draft.bodyErrors() else emptyMap())
                else -> GoalFields(draft, { draft = it })
            }
            if (failure != null) {
                ErrorCard(failure.message) {
                    if (failure == CloudError.EMAIL_IN_USE) {
                        TextButton(onClick = { onLogin(email) }) {
                            Text("Log in", color = MizuColors.Link, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (tooYoung) TooYoungPrompts(onGuest = onGuest, onDismiss = { tooYoung = false })
}

/**
 * The back button and progress bar, the current step, and the main button. Nothing can be
 * changed while [working].
 */
@Composable
internal fun StepsFrame(
    step: Int, steps: Int, working: Boolean, button: String,
    onBack: () -> Unit, onNext: () -> Unit, content: @Composable (shown: Int) -> Unit
) {
    val goBack = { if (!working) onBack() }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", goBack)
            Row(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "Step ${step + 1} of $steps" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                ProgressBar((step + 1f) / steps, MizuColors.Accent, Modifier.weight(1f), height = 10)
                Text("${step + 1} of $steps", color = MizuColors.Muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = { slidePage(forward = targetState > initialState) },
            modifier = Modifier.weight(1f),
            label = "steps"
        ) { shown -> content(shown) }
        MainButton(
            button, onNext, Modifier.padding(horizontal = Space.screen, vertical = Space.m), enabled = !working
        )
    }
}

/**
 * Just the profile, in two steps: for a guest, or an account that doesn't have one yet.
 *
 * @param forAccount accounts are 18+, and guests can be any age.
 * @param onTooYoung what "Continue as guest" does for someone under 18. Only used for accounts.
 */
@Composable
fun ProfileFlow(
    work: AccountWork, forAccount: Boolean,
    onSubmit: (Profile) -> Unit, onTooYoung: () -> Unit, onClose: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var triedStep by rememberSaveable { mutableIntStateOf(-1) }
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(ProfileDraft()) }
    var tooYoung by rememberSaveable { mutableStateOf(false) }
    val working = work.isBusy
    val errors = draft.bodyErrors()
    val nameProblem = nameError(draft.name)

    fun next() {
        triedStep = step
        val profile = draft.toProfile()
        when {
            forAccount && draft.isTooYoungForAccount -> tooYoung = true
            profile == null -> {
                triedStep = 0
                step = 0
            }
            step == 0 -> step = 1
            else -> onSubmit(profile)
        }
    }

    StepsFrame(
        step = step, steps = 2, working = working,
        button = when {
            working -> "Please wait…"
            step == 0 -> "Next"
            forAccount -> "Save my profile"
            else -> "Start my journey"
        },
        onBack = { if (step > 0) step-- else onClose() },
        onNext = ::next
    ) { shown ->
        if (shown == 0) {
            StepPage(TITLES[BODY], if (forAccount) "Let's finish your profile!" else "Nice to meet you!") {
                val tried = triedStep == 0
                FormField(
                    "Your name", draft.name, { draft = draft.copy(name = it.take(20)) }, Modifier.fillMaxWidth(),
                    if (tried) nameProblem else null, capitalization = KeyboardCapitalization.Words
                )
                BodyFields(draft, { draft = it }, if (tried) errors else emptyMap())
                AccountResult(work)
            }
        } else {
            StepPage(TITLES[GOAL], CHEERS[GOAL]) {
                GoalFields(draft, { draft = it })
                AccountResult(work)
            }
        }
    }

    if (tooYoung) {
        TooYoungPrompts(
            onGuest = {
                tooYoung = false
                onTooYoung()
            },
            onDismiss = { tooYoung = false }
        )
    }
}

@Composable
internal fun TooYoungDialog(onGuest: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MizuColors.Card,
    title = { Text("You can still use Mizu! 💙") },
    text = {
        Text(
            "Accounts are only for people aged $MIN_ACCOUNT_AGE or over, so we can't make one for you yet. " +
                "As a guest, you can still track water and meals, build a streak and collect buddies. " +
                "Everything stays on this phone."
        )
    },
    confirmButton = {
        TextButton(onClick = onGuest) { Text("Continue as guest", fontWeight = FontWeight.Bold) }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Go back") } }
)

// ---------------------------------------------------------------------------
// The steps. Guests use the last two as well.
// ---------------------------------------------------------------------------

/** One step: Mizu cheering, a title and the step's fields. */
@Composable
internal fun StepPage(title: String, cheer: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.screen)
            .padding(bottom = Space.l),
        verticalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s, Alignment.End)
        ) {
            SpeechBubble(cheer, Modifier.weight(1f, fill = false))
            CharacterCanvas(
                Buddies.byId("mizu"), 1f, Modifier.size(width = 70.dp, height = 84.dp), mood = Mood.HAPPY
            )
        }
        Text(
            title, modifier = Modifier.semantics { heading() },
            color = MizuColors.Text, fontSize = 28.sp, lineHeight = 34.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
        content()
    }
}

@Composable
internal fun ColumnScope.AccountFields(
    name: String, onName: (String) -> Unit,
    email: String, onEmail: (String) -> Unit,
    password: String, onPassword: (String) -> Unit,
    confirm: String, onConfirm: (String) -> Unit,
    agreed: Boolean, onAgreed: (Boolean) -> Unit,
    errors: Map<Field, String>
) {
    val links = LocalUriHandler.current
    FormField(
        "Your name", name, onName, Modifier.fillMaxWidth(), errors[Field.NAME],
        capitalization = KeyboardCapitalization.Words, autofill = ContentType.PersonFullName
    )
    FormField(
        "Email", email, onEmail, Modifier.fillMaxWidth(), errors[Field.EMAIL],
        keyboard = KeyboardType.Email, autofill = ContentType.EmailAddress
    )
    PasswordField(
        "Password", password, onPassword, Modifier.fillMaxWidth(), errors[Field.PASSWORD],
        autofill = ContentType.NewPassword
    )
    passwordStrength(password)?.let { StrengthMeter(it) }
    Text("At least 8 characters, with a letter and a number.", color = MizuColors.Muted, fontSize = 13.sp)
    PasswordField(
        "Confirm password", confirm, onConfirm, Modifier.fillMaxWidth(), errors[Field.CONFIRM],
        imeAction = ImeAction.Done, autofill = ContentType.NewPassword
    )
    Text(CLOUD_NOTICE, color = MizuColors.Text, fontSize = 14.sp, lineHeight = 20.sp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(agreed, role = Role.Checkbox, onValueChange = onAgreed),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        Checkbox(
            agreed, onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = MizuColors.Button, checkmarkColor = MizuColors.OnButton,
                uncheckedColor = MizuColors.Muted
            )
        )
        Text("I agree to the Privacy Policy", color = MizuColors.Text, fontSize = 15.sp)
    }
    errors[Field.POLICY]?.let { Text(it, color = MizuColors.Red, fontSize = 13.sp) }
    TextButton(
        onClick = { runCatching { links.openUri(PRIVACY_URL) } }, // does nothing if there's no browser
        modifier = Modifier.align(Alignment.Start)
    ) { Text("Read the Privacy Policy", color = MizuColors.Link, fontWeight = FontWeight.Bold) }
}

/** Age, sex, height and weight. Kid mode hides the target weight. */
@Composable
internal fun BodyFields(draft: ProfileDraft, onChange: (ProfileDraft) -> Unit, errors: Map<Field, String>) {
    FormField(
        "Age", draft.age, { onChange(draft.copy(age = it.filter(Char::isDigit).take(3))) },
        Modifier.fillMaxWidth(), errors[Field.AGE], KeyboardType.Number
    )
    SectionLabel("Sex")
    ChoiceRow(Sex.entries, draft.sex, { it.label }) { onChange(draft.copy(sex = it)) }
    FormField(
        "Height (cm)", draft.height, { onChange(draft.copy(height = it.filter(Char::isDigit).take(3))) },
        Modifier.fillMaxWidth(), errors[Field.HEIGHT], KeyboardType.Number
    )
    FormField(
        "Weight (kg)", draft.weight, { onChange(draft.copy(weight = it.take(5))) },
        Modifier.fillMaxWidth(), errors[Field.WEIGHT], KeyboardType.Decimal,
        imeAction = if (draft.isKid) ImeAction.Done else ImeAction.Next
    )
    if (!draft.isKid) {
        FormField(
            "Target weight (kg, optional)", draft.target, { onChange(draft.copy(target = it.take(5))) },
            Modifier.fillMaxWidth(), errors[Field.TARGET], KeyboardType.Decimal, imeAction = ImeAction.Done
        )
    }
}

/** Goal, activity and climate, with the daily targets they give. Kid mode has no weight goal. */
@Composable
internal fun GoalFields(draft: ProfileDraft, onChange: (ProfileDraft) -> Unit) {
    if (!draft.isKid) {
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Goal.entries.forEach { goal ->
                val (emoji, sub) = when (goal) {
                    Goal.LOSE -> "🏃" to "A steady plan, at your own pace"
                    Goal.MAINTAIN -> "🌿" to "Keep your routine going"
                    Goal.BUILD -> "💪" to "A little more food and protein"
                }
                OptionCard(goal.label, sub, goal == draft.goal, emoji) { onChange(draft.copy(goal = goal)) }
            }
        }
    }
    SectionLabel("How active are you?")
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Activity.entries.forEach { activity ->
            OptionCard(activity.label, activity.sub, activity == draft.activity) {
                onChange(draft.copy(activity = activity))
            }
        }
    }
    SectionLabel("Climate")
    ChoiceRow(Climate.entries, draft.climate, { it.label }) { onChange(draft.copy(climate = it)) }
    // A name isn't needed to work out the targets.
    draft.copy(name = "You").toProfile()?.let { MissionCard(it) }
}

@Composable
private fun OptionCard(
    title: String, sub: String, selected: Boolean, emoji: String? = null, onClick: () -> Unit
) {
    val haptics = rememberHaptics()
    Surface(
        selected = selected,
        onClick = {
            if (!selected) haptics.tick()
            onClick()
        },
        modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
        shape = if (emoji != null) MizuShapes.Card else MizuShapes.Control,
        color = if (selected) MizuColors.CardHi else MizuColors.Card,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MizuColors.Accent else MizuColors.Line)
    ) {
        Row(
            Modifier
                .heightIn(min = if (emoji != null) 76.dp else 56.dp)
                .padding(horizontal = Space.l, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.l)
        ) {
            if (emoji != null) Text(emoji, fontSize = 32.sp, modifier = Modifier.clearAndSetSemantics {})
            Column(Modifier.weight(1f)) {
                Text(
                    title, color = MizuColors.Text, fontWeight = FontWeight.ExtraBold,
                    fontSize = if (emoji != null) 18.sp else 16.sp
                )
                Text(sub, color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp)
            }
        }
    }
}

/** An error from the cloud. The page scrolls to it, and TalkBack reads it out. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ErrorCard(message: String, action: @Composable ColumnScope.() -> Unit = {}) {
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(message) {
        withFrameNanos {} // it has no size or position until it's been laid out
        place.bringIntoView()
    }
    MizuCard(Modifier.bringIntoViewRequester(place), border = MizuColors.Red) {
        Text(
            message, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MizuColors.Text, fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold
        )
        action()
    }
}

// ---------------------------------------------------------------------------
// Saving the profile
// ---------------------------------------------------------------------------

/**
 * Shown from when the account exists until its profile, and any progress a guest had, is safely in the cloud. The app can't be
 * used until then, so no account is left without a profile.
 */
@Composable
fun FinishSignUpScreen(
    work: AccountWork, onRetry: () -> Unit, onCancel: () -> Unit, hasProgress: Boolean = false
) {
    val failure = (work as? AccountWork.Failed)?.error
    var progress by remember { mutableFloatStateOf(0.1f) }
    LaunchedEffect(failure) {
        progress = 0.25f
        if (failure == null) {
            delay(400)
            progress = 0.85f
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
    ) {
        FillingCharacter(
            Buddies.byId("mizu"), progress, bumpKey = 0,
            Modifier.size(width = 180.dp, height = 216.dp).clearAndSetSemantics {}
        )
        Text(
            when {
                failure != null -> "Almost there!"
                hasProgress -> "Saving your progress…"
                else -> "Saving your profile…"
            },
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            color = MizuColors.Text, fontSize = 28.sp, lineHeight = 34.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
        )
        if (failure == null) {
            Text(
                "This only takes a moment.", color = MizuColors.Muted, fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
        } else {
            Text(
                if (hasProgress) "Your progress isn't all in the cloud yet, but it's still safe on this phone."
                else "Your account is ready, but your profile isn't saved yet.",
                color = MizuColors.Muted, fontSize = 16.sp, lineHeight = 22.sp, textAlign = TextAlign.Center
            )
            ErrorCard(failure.message)
            MainButton("Try again", onRetry)
            TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(
                    if (hasProgress) "Cancel and stay a guest" else "Cancel sign-up",
                    color = MizuColors.Muted, fontSize = 15.sp
                )
            }
        }
    }
}
