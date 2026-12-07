package com.devinetech.mizu.ui.badges

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.BadgeDef
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.ui.components.BadgeMedallion
import com.devinetech.mizu.ui.components.Confetti
import com.devinetech.mizu.ui.components.LightRays
import com.devinetech.mizu.ui.components.tierColours
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import java.time.ZoneId
import java.time.Instant
import com.devinetech.mizu.data.showNameByDefault
import com.devinetech.mizu.data.shareName
import com.devinetech.mizu.data.badgesShareText
import com.devinetech.mizu.data.badgeShareText
import com.devinetech.mizu.data.badgeDef
import com.devinetech.mizu.data.AppData
import androidx.core.content.ContextCompat
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue

@Composable
internal fun tierLabel(tier: BadgeTier): String = stringResource(
    when (tier) {
        BadgeTier.BRONZE -> R.string.badge_tier_bronze
        BadgeTier.SILVER -> R.string.badge_tier_silver
        BadgeTier.GOLD -> R.string.badge_tier_gold
        BadgeTier.LEGENDARY -> R.string.badge_tier_legendary
    }
)

/** "3 March 2026", in the app's language. */
@Composable
internal fun earnedOn(date: LocalDate?): String? =
    date?.format(DateTimeFormatter.ofPattern("d MMMM yyyy", LocalConfiguration.current.locales[0]))

/**
 * "You earned a badge!": the medallion flies in and turns to face you, with confetti, a glow in
 * the tier's colour and, for Legendary, light rays. [celebrate] off (opening a badge from the
 * gallery) keeps only a gentle shine. [showName] puts the first name on the share card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BadgeUnlockContent(
    def: BadgeDef,
    earned: LocalDate?,
    celebrate: Boolean,
    showName: Boolean,
    onShowName: (Boolean) -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit,
    onClose: () -> Unit,
    more: Boolean = false,
    message: String? = null,
    nameAvailable: Boolean = true,
    animate: Boolean = true
) {
    if (MizuColors.isFocus) {
        FocusBadgeUnlock(def, earned, celebrate, showName, onShowName, onShare, onDownload, onClose, more, message, nameAvailable, animate)
        return
    }
    val metal = tierColours(def.tier)
    val legendary = def.tier == BadgeTier.LEGENDARY
    val fly = remember { Animatable(if (celebrate && animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (celebrate && animate) fly.animateTo(1f, if (legendary) tween(1600, easing = FastOutSlowInEasing) else spring(dampingRatio = 0.6f, stiffness = 120f))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xF0081428), Color(0xF0122A55))))
    ) {
        if (celebrate) {
            LightRays(metal[2].copy(alpha = if (legendary) 0.9f else 0.45f), Modifier.fillMaxSize(), rays = if (legendary) 18 else 12)
            Confetti(Modifier.fillMaxSize())
        }
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Text(
                stringResource(R.string.badge_you_earned), color = metal[2], fontSize = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            Box(contentAlignment = Alignment.Center) {
                // A glow in the tier's colour behind the medallion.
                Box(
                    Modifier
                        .size(250.dp)
                        .background(Brush.radialGradient(listOf(metal[1].copy(alpha = 0.55f), Color.Transparent)))
                )
                BadgeMedallion(
                    def, earned = true, diameter = 210.dp, animate = animate,
                    modifier = Modifier.graphicsLayer {
                        val p = fly.value
                        scaleX = 0.3f + 0.7f * p
                        scaleY = 0.3f + 0.7f * p
                        rotationY = (1f - p) * 540f // spins to face you
                        translationY = (1f - p) * 600f
                        alpha = (p * 2f).coerceAtMost(1f)
                        cameraDistance = 14f * density
                    }
                )
            }
            Text(
                def.name, color = Color.White, fontSize = 32.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() }
            )
            Text(def.tag, color = Color(0xFFDCE6F5), fontSize = 17.sp, textAlign = TextAlign.Center, lineHeight = 23.sp)
            Text(
                listOfNotNull(tierLabel(def.tier), earnedOn(earned)).joinToString(" · "),
                color = metal[2], fontSize = 14.sp, fontWeight = FontWeight.Bold
            )
            if (nameAvailable) Row(
                Modifier
                    .heightIn(min = 48.dp)
                    .toggleable(value = showName, role = Role.Switch, onValueChange = onShowName)
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.badge_show_name), color = Color(0xFFDCE6F5), fontSize = 15.sp)
                Switch(checked = showName, onCheckedChange = null)
            }
            message?.let {
                Text(it, color = Color(0xFF9BE7A8), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onShare, modifier = Modifier.heightIn(min = 52.dp).width(150.dp), shape = MizuShapes.Control,
                    colors = ButtonDefaults.buttonColors(containerColor = metal[2], contentColor = Color(0xFF1B1405))
                ) { Text(stringResource(R.string.badge_share), fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = onDownload, modifier = Modifier.heightIn(min = 52.dp).width(150.dp), shape = MizuShapes.Control) {
                    Text(stringResource(R.string.badge_download), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(if (more) R.string.badge_next else R.string.badge_skip), color = Color(0xFFDCE6F5), fontSize = 16.sp)
            }
        }
    }
}

/** "You already earned 12 badges! 🏅": all of them at once, for updating users or a big batch. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BadgeSummaryContent(
    badges: List<BadgeDef>,
    already: Boolean,
    onShare: () -> Unit,
    onClose: () -> Unit,
    message: String? = null,
    animate: Boolean = true
) {
    if (MizuColors.isFocus) {
        FocusBadgeSummary(badges, already, onShare, onClose, message)
        return
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xF0081428), Color(0xF0122A55))))) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                pluralStringResource(if (already) R.plurals.badge_summary_title else R.plurals.badge_summary_more, badges.size, badges.size), color = Color.White, fontSize = 28.sp,
                fontFamily = HeadingFont, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 36.sp,
                modifier = Modifier.semantics { heading() }
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                badges.forEach { b ->
                    Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        BadgeMedallion(b, earned = true, diameter = 84.dp, animate = animate)
                        Text(b.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp)
                    }
                }
            }
            message?.let {
                Text(it, color = Color(0xFF9BE7A8), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Button(onClick = onShare, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = MizuShapes.Control) {
                Text(stringResource(R.string.badge_share), fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.badge_skip), color = Color(0xFFDCE6F5), fontSize = 16.sp)
            }
        }
    }
}

/** The real date [id] was earned on, or null if it isn't known (earned before dates were kept). */
fun AppData.badgeEarnedOn(id: String): LocalDate? =
    badgeDates[id]?.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }

/**
 * Share and Download for a card made by [render]. Rendering and writing happen off the main
 * thread; Android 9 and older ask for the storage permission before the first download.
 */
@Composable
private fun rememberCardActions(fileName: String, text: String, render: (Context) -> Bitmap, onMessage: (String) -> Unit): Pair<() -> Unit, () -> Unit> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.badge_saved)
    val failed = stringResource(R.string.badge_save_failed)
    val save: () -> Unit = {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { BadgeShare.save(context, render(context), fileName) }
            onMessage(if (ok) saved else failed)
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save() else onMessage(failed)
    }
    val share: () -> Unit = {
        scope.launch {
            val intent = runCatching { withContext(Dispatchers.IO) { BadgeShare.prepare(context, render(context), text, fileName) } }.getOrNull()
            if (intent == null || runCatching { context.startActivity(intent) }.isFailure) onMessage(failed)
        }
    }
    val download: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        if (BadgeShare.needsPermission && !granted) permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save()
    }
    return share to download
}

private val fullScreen = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false, decorFitsSystemWindows = false)

/**
 * The unlock screen as a full-screen window. [celebrate] is on for a new badge, and off when it's
 * opened again from the gallery. [more] says another badge is waiting ("Next" instead of "Skip").
 */
@Composable
fun BadgeUnlockDialog(def: BadgeDef, data: AppData, celebrate: Boolean, onClose: () -> Unit, more: Boolean = false) {
    val focus = MizuColors.isFocus
    var showName by rememberSaveable(def.id) { mutableStateOf(showNameByDefault(data.profile)) }
    var message by remember(def.id) { mutableStateOf<String?>(null) }
    val earned = data.badgeEarnedOn(def.id)
    val name = shareName(data.profile)
    val (share, download) = rememberCardActions(
        fileName = "mizu-badge-${def.id}",
        text = badgeShareText(def),
        render = { BadgeCard.render(it, def, earned, name?.takeIf { showName }, focus) },
        onMessage = { message = it }
    )
    Dialog(onDismissRequest = onClose, properties = fullScreen) {
        BadgeUnlockContent(
            def, earned, celebrate, showName = showName && name != null, onShowName = { showName = it },
            onShare = share, onDownload = download, onClose = onClose, more = more, message = message,
            nameAvailable = name != null
        )
    }
}

/** "You already earned 12 badges!" (or "… 5 more badges!") as a full-screen window. */
@Composable
fun BadgeSummaryDialog(ids: List<String>, data: AppData, onClose: () -> Unit) {
    val defs = ids.mapNotNull { badgeDef(it) }
    if (defs.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    var message by remember { mutableStateOf<String?>(null) }
    val focus = MizuColors.isFocus
    val name = shareName(data.profile)?.takeIf { showNameByDefault(data.profile) }
    val already = ids.all { (data.badgeDates[it] ?: 0L) == 0L }
    val (share, _) = rememberCardActions(
        fileName = "mizu-badges",
        text = badgesShareText(defs.size),
        render = { BadgeCard.renderMany(it, defs, name, focus) },
        onMessage = { message = it }
    )
    Dialog(onDismissRequest = onClose, properties = fullScreen) {
        BadgeSummaryContent(defs, already, onShare = share, onClose = onClose, message = message)
    }
}
