package com.devinetech.mizu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes

/**
 * Home's small note suggesting the other style, in light or dark ("Try our Playful style, in light
 * or dark mode"). [onTry] switches to it; [onClose] turns it down. Either way it doesn't come back
 * (AppData.styleToTry).
 */
@Composable
fun StyleNote(style: AppStyle, onTry: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val text = stringResource(if (style == AppStyle.FOCUS) R.string.style_note_pro else R.string.style_note_playful)
    Surface(
        modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MizuShapes.Control,
        color = MizuColors.Card,
        contentColor = MizuColors.Text,
        border = BorderStroke(1.dp, MizuColors.Line)
    ) {
        Row(
            Modifier.padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(painterResource(R.drawable.sym_palette), null, tint = MizuColors.Link, modifier = Modifier.size(20.dp))
            Text(text, Modifier.weight(1f), color = MizuColors.Text, fontSize = 14.sp, lineHeight = 19.sp)
            TextButton(onClick = onTry, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.style_note_try), color = MizuColors.Link, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, stringResource(R.string.style_note_close), tint = MizuColors.Muted)
            }
        }
    }
}
