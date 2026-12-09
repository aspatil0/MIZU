package com.devinetech.mizu.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddy
import com.devinetech.mizu.data.MAX_REMINDER_INTERVAL
import com.devinetech.mizu.data.MIN_REMINDER_INTERVAL
import com.devinetech.mizu.data.Premium
import com.devinetech.mizu.data.REMINDER_INTERVALS
import com.devinetech.mizu.data.ReminderSettings
import com.devinetech.mizu.data.ReminderVoice
import com.devinetech.mizu.data.STREAK_SAVER_MINUTE
import com.devinetech.mizu.data.customReminders
import com.devinetech.mizu.data.formatInterval
import com.devinetech.mizu.data.intervalFor
import com.devinetech.mizu.data.isActiveMinute
import com.devinetech.mizu.ui.components.ChoiceRow
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.MizuField
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.SectionLabel
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun RemindersScreen(
    settings: ReminderSettings,
    buddy: Buddy,
    plan: Premium,
    onPro: () -> Unit,
    onChange: (ReminderSettings) -> Unit,
    onTest: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val access = rememberNotificationAccess()
    var explaining by rememberSaveable { mutableStateOf(false) }

    fun turnOn() = access.request { granted -> if (granted) onChange(settings.copy(enabled = true)) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        ScreenHeader(stringResource(R.string.page_reminders), onBack)

        MizuCard {
            SwitchRow(
                stringResource(R.string.rem_remind_me), stringResource(R.string.rem_nudges, buddy.name), settings.enabled
            ) { on ->
                when {
                    !on -> onChange(settings.copy(enabled = false))
                    access.granted -> turnOn()
                    else -> explaining = true // explain first, then ask
                }
            }
            if (!access.granted) {
                Text(
                    stringResource(R.string.rem_notifs_off),
                    color = MizuColors.AmberText, fontSize = 14.sp
                )
                TextButton(onClick = { context.openNotificationSettings() }) {
                    Text(stringResource(R.string.rem_open_settings), color = MizuColors.Link, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(visible = settings.enabled) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
                IntervalCard(settings, plan, onPro, onChange)
                HoursCard(settings, onChange)
                MealsCard(settings, onChange)
                VoiceCard(settings, buddy, onChange)
                MizuCard {
                    SwitchRow(
                        stringResource(R.string.rem_streak_saver),
                        stringResource(R.string.rem_streak_saver_sub, timeLabel(STREAK_SAVER_MINUTE)),
                        settings.streakSaver
                    ) { onChange(settings.copy(streakSaver = it)) }
                    OutsideHoursNote(settings, STREAK_SAVER_MINUTE.takeIf { settings.streakSaver })
                }
                TextButton(
                    onClick = onTest,
                    enabled = access.granted,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.rem_test), color = MizuColors.Link, fontWeight = FontWeight.Bold)
                }
                Text(
                    stringResource(R.string.rem_late),
                    color = MizuColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (explaining) {
        ReminderIntro(
            buddy = buddy,
            onAccept = { explaining = false; turnOn() },
            onDecline = { explaining = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntervalCard(
    settings: ReminderSettings,
    plan: Premium,
    onPro: () -> Unit,
    onChange: (ReminderSettings) -> Unit
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val interval = settings.intervalFor(plan)
    val custom = interval !in REMINDER_INTERVALS
    MizuCard {
        SectionLabel(stringResource(R.string.rem_every))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.s)
        ) {
            REMINDER_INTERVALS.forEach { minutes ->
                Chip(formatInterval(minutes), interval == minutes) {
                    onChange(settings.copy(intervalMin = minutes))
                }
            }
            Chip(
                when {
                    !plan.customReminders -> stringResource(R.string.rem_custom_pro, Premium.PRO.label)
                    custom -> stringResource(R.string.rem_custom_set, formatInterval(interval))
                    else -> stringResource(R.string.rem_custom)
                },
                custom
            ) { if (plan.customReminders) editing = true else onPro() }
        }
        // Part of the page, not a pop-up: a text box inside an AlertDialog never settles in tests.
        if (editing) {
            var text by rememberSaveable { mutableStateOf(settings.intervalMin.toString()) }
            val minutes = text.toIntOrNull()?.takeIf { it in MIN_REMINDER_INTERVAL..MAX_REMINDER_INTERVAL }
            MizuField(stringResource(R.string.rem_minutes), text, { text = it.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.rem_range, MIN_REMINDER_INTERVAL, MAX_REMINDER_INTERVAL),
                color = MizuColors.Muted, fontSize = 14.sp
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { editing = false }) { Text(stringResource(R.string.cancel), color = MizuColors.Muted) }
                TextButton(
                    enabled = minutes != null,
                    onClick = {
                        minutes?.let { onChange(settings.copy(intervalMin = it)) }
                        editing = false
                    }
                ) { Text(stringResource(R.string.save)) }
            }
        }
        Text(stringResource(R.string.rem_timer), color = MizuColors.Muted, fontSize = 14.sp)
    }
}

/** The language of the reminder lines, with an example of each. */
@Composable
private fun VoiceCard(settings: ReminderSettings, buddy: Buddy, onChange: (ReminderSettings) -> Unit) {
    MizuCard {
        SectionLabel(stringResource(R.string.rem_language))
        // Two rows, so five tones fit with large text: Focus's Coach first, then the playful ones.
        val pick: (ReminderVoice) -> Unit = { onChange(settings.copy(voice = it)) }
        ChoiceRow(listOf(ReminderVoice.COACH, ReminderVoice.ENGLISH), settings.voice, { it.label }, pick)
        ChoiceRow(listOf(ReminderVoice.HINGLISH, ReminderVoice.HINDI, ReminderVoice.MARATHI), settings.voice, { it.label }, pick)
        Text(
            "“${settings.voice.sample.replace("{buddy}", buddy.name)}”",
            color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 20.sp
        )
    }
}

@Composable
private fun HoursCard(settings: ReminderSettings, onChange: (ReminderSettings) -> Unit) {
    MizuCard {
        SectionLabel(stringResource(R.string.rem_hours))
        TimeRow(stringResource(R.string.rem_from), settings.startMin) { onChange(settings.copy(startMin = it)) }
        TimeRow(stringResource(R.string.rem_until), settings.endMin) { onChange(settings.copy(endMin = it)) }
        if (settings.startMin == settings.endMin) {
            Text(
                stringResource(R.string.rem_same),
                color = MizuColors.Muted, fontSize = 14.sp
            )
        }
        SectionLabel(stringResource(R.string.rem_quiet), Modifier.padding(top = 6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DayOfWeek.entries.forEach { day ->
                val quiet = day.value in settings.quietDays
                val name = day.getDisplayName(TextStyle.FULL, Locale.getDefault())
                val quietLabel = stringResource(R.string.rem_quiet_label, name)
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .toggleable(value = quiet, role = Role.Checkbox) { on ->
                            val days = if (on) settings.quietDays + day.value else settings.quietDays - day.value
                            onChange(settings.copy(quietDays = days.sorted()))
                        }
                        .semantics(mergeDescendants = true) { contentDescription = quietLabel },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp).clearAndSetSemantics {},
                        shape = CircleShape,
                        color = if (quiet) MizuColors.Amber else MizuColors.Inset,
                        border = BorderStroke(1.dp, if (quiet) MizuColors.Amber else MizuColors.Line)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                color = if (quiet) MizuColors.AmberInk else MizuColors.Text,
                                fontWeight = FontWeight.Bold, fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
        Text(
            stringResource(if (settings.quietDays.size == 7) R.string.rem_all_quiet else R.string.rem_quiet_note),
            color = MizuColors.Muted, fontSize = 14.sp
        )
    }
}

@Composable
private fun MealsCard(settings: ReminderSettings, onChange: (ReminderSettings) -> Unit) {
    MizuCard {
        SwitchRow(stringResource(R.string.rem_meals), stringResource(R.string.rem_meals_sub), settings.mealsEnabled) {
            onChange(settings.copy(mealsEnabled = it))
        }
        AnimatedVisibility(visible = settings.mealsEnabled) {
            Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                TimeRow(stringResource(R.string.meal_breakfast), settings.breakfastMin) { onChange(settings.copy(breakfastMin = it)) }
                OutsideHoursNote(settings, settings.breakfastMin)
                TimeRow(stringResource(R.string.meal_lunch), settings.lunchMin) { onChange(settings.copy(lunchMin = it)) }
                OutsideHoursNote(settings, settings.lunchMin)
                TimeRow(stringResource(R.string.meal_dinner), settings.dinnerMin) { onChange(settings.copy(dinnerMin = it)) }
                OutsideHoursNote(settings, settings.dinnerMin)
            }
        }
    }
}

/** Explains why a reminder at [minute] would never arrive. */
@Composable
private fun OutsideHoursNote(settings: ReminderSettings, minute: Int?) {
    if (minute != null && !settings.isActiveMinute(minute)) {
        Text(
            stringResource(R.string.rem_outside, timeLabel(minute)),
            color = MizuColors.AmberText, fontSize = 13.sp
        )
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 44.dp).semantics { role = Role.RadioButton },
        shape = MizuShapes.Pill,
        color = if (selected) MizuColors.Button else MizuColors.Inset,
        border = BorderStroke(1.dp, if (selected) MizuColors.Button else MizuColors.Line)
    ) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text, color = if (selected) MizuColors.OnButton else MizuColors.Text,
                fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
        }
    }
}

/** The whole row is the switch, so it's easy to tap and TalkBack reads it as one item. */
@Composable
fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(sub, color = MizuColors.Muted, fontSize = 14.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MizuColors.OnButton,
                checkedTrackColor = MizuColors.Button,
                uncheckedTrackColor = MizuColors.Inset,
                uncheckedBorderColor = MizuColors.Line,
                uncheckedThumbColor = MizuColors.Muted
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeRow(label: String, minute: Int, onPick: (Int) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Surface(
        onClick = { picking = true },
        modifier = Modifier.fillMaxWidth(),
        shape = MizuShapes.Control,
        color = MizuColors.Inset
    ) {
        Row(
            Modifier.heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = MizuColors.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(timeLabel(minute), color = MizuColors.Link, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (picking) {
        val state = rememberTimePickerState(
            initialHour = minute / 60,
            initialMinute = minute % 60,
            is24Hour = DateFormat.is24HourFormat(LocalContext.current)
        )
        AlertDialog(
            onDismissRequest = { picking = false },
            containerColor = MizuColors.Sheet,
            title = { Text(label) },
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPick(state.hour * 60 + state.minute)
                        picking = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MizuColors.Button, contentColor = MizuColors.OnButton
                    )
                ) { Text(stringResource(R.string.rem_set_time), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}

/** A time of day in the phone's own 12 or 24-hour style. */
@Composable
private fun timeLabel(minute: Int): String {
    val is24 = DateFormat.is24HourFormat(LocalContext.current)
    val format = remember(is24) {
        DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a", Locale.getDefault())
    }
    return LocalTime.of(minute / 60 % 24, minute % 60).format(format)
}
