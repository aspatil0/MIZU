package com.devinetech.mizu.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import com.devinetech.mizu.data.ReminderVoice
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.notifications.Notifier
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.mizuBackdrop
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/**
 * @property granted whether Mizu can show notifications right now.
 * @property request asks for permission if Android allows it, then reports the result.
 */
class NotificationAccess(val granted: Boolean, val request: (onResult: (Boolean) -> Unit) -> Unit)

@Composable
fun rememberNotificationAccess(): NotificationAccess {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(Notifier.canNotify(context)) }
    var onResult by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = Notifier.canNotify(context)
        onResult?.invoke(granted)
        onResult = null
    }
    // It may have changed in system settings while Mizu was in the background.
    LifecycleResumeEffect(context) {
        granted = Notifier.canNotify(context)
        onPauseOrDispose { }
    }
    return NotificationAccess(granted) { callback ->
        if (!granted && context.lacksNotificationPermission()) {
            onResult = callback
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            callback(granted)
        }
    }
}

private fun Context.lacksNotificationPermission(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

/** Mizu's page in Android's notification settings. */
fun Context.openNotificationSettings() {
    startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    )
}

/** Explains reminders in a friendly way before Android's own permission prompt appears. */
@Composable
fun ReminderIntro(buddy: Buddy, onAccept: () -> Unit, onDecline: () -> Unit) {
    Dialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        ReminderIntroContent(buddy, onAccept, onDecline)
    }
}

@Composable
internal fun ReminderIntroContent(buddy: Buddy, onAccept: () -> Unit, onDecline: () -> Unit) {
    if (MizuColors.isFocus) {
        FocusReminderIntro(onAccept, onDecline)
        return
    }
    val accent = Color(buddy.accent)
    Column(
        Modifier
            .fillMaxSize()
            .mizuBackdrop()
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
    ) {
        Box(Modifier.size(width = 260.dp, height = 230.dp), contentAlignment = Alignment.Center) {
            LightRays(accent, Modifier.fillMaxSize())
            CharacterCanvas(buddy, 1f, Modifier.size(width = 170.dp, height = 204.dp), mood = Mood.HAPPY)
        }
        Text(
            stringResource(R.string.ri_title, buddy.name),
            color = MizuColors.Text, fontSize = 26.sp, fontFamily = HeadingFont, lineHeight = 32.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )

        ReminderSample(buddy)

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            Point("💧", stringResource(R.string.ri_log))
            Point("🌙", stringResource(R.string.ri_hours))
            Point("🤫", stringResource(R.string.ri_never))
        }

        Button(
            onClick = onAccept,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = MizuShapes.Control,
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
        ) { Text(stringResource(R.string.ri_yes), fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        TextButton(onClick = onDecline, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.not_now), color = MizuColors.Muted, fontSize = 15.sp)
        }
    }
}

/** Focus's version: a bell, a Coach reminder as the example, and line icons. No buddy. */
@Composable
private fun FocusReminderIntro(onAccept: () -> Unit, onDecline: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MizuColors.Bg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.l, Alignment.CenterVertically)
    ) {
        Box(
            Modifier.size(96.dp).border(2.dp, MizuColors.Accent, CircleShape).padding(6.dp)
                .background(MizuColors.CardHi, CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(painterResource(R.drawable.sym_bell), null, tint = MizuColors.Accent, modifier = Modifier.size(40.dp)) }
        Text(
            stringResource(R.string.focus_ri_title), color = MizuColors.Text, fontSize = 26.sp, lineHeight = 32.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
        )
        Surface(shape = MizuShapes.Card, color = MizuColors.Card, border = BorderStroke(1.dp, MizuColors.Line)) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(painterResource(R.drawable.sym_drop), null, tint = MizuColors.Accent, modifier = Modifier.size(24.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.focus_ri_sample_title), color = MizuColors.Text, fontWeight = FontWeight.SemiBold)
                    Text(ReminderVoice.COACH.sample, color = MizuColors.Muted, fontSize = 14.sp)
                }
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Space.m)) {
            LinePoint(R.drawable.sym_drop, stringResource(R.string.ri_log))
            LinePoint(R.drawable.sym_clock, stringResource(R.string.ri_hours))
            LinePoint(R.drawable.sym_check, stringResource(R.string.ri_never))
        }
        Button(
            onClick = onAccept,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            shape = MizuShapes.Control,
            colors = ButtonDefaults.buttonColors(containerColor = MizuColors.Button, contentColor = MizuColors.OnButton)
        ) { Text(stringResource(R.string.ri_yes), fontWeight = FontWeight.SemiBold, fontSize = 17.sp) }
        TextButton(onClick = onDecline, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.not_now), color = MizuColors.Muted, fontSize = 15.sp)
        }
    }
}

@Composable
private fun LinePoint(@DrawableRes icon: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, tint = MizuColors.Accent, modifier = Modifier.size(22.dp))
        Text(text, color = MizuColors.Text, fontSize = 15.sp)
    }
}

@Composable
private fun Point(emoji: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m), verticalAlignment = Alignment.CenterVertically) {
        Text(emoji, fontSize = 20.sp)
        Text(text, color = MizuColors.Text, fontSize = 15.sp)
    }
}

/** What a reminder looks like. */
@Composable
internal fun ReminderSample(buddy: Buddy) {
    val accent = Color(buddy.accent)
    Surface(
        shape = MizuShapes.Card,
        color = MizuColors.Card,
        border = BorderStroke(1.dp, MizuColors.Line)
    ) {
        Row(
            Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.m),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) { CharacterCanvas(buddy, 1f, Modifier.size(width = 34.dp, height = 41.dp)) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.ri_sample_title, buddy.name), color = MizuColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(stringResource(R.string.ri_sample_text), color = MizuColors.Muted, fontSize = 14.sp)
                Text("+250 ml", color = MizuColors.Link, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}
