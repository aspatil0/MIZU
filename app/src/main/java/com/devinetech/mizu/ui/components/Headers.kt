package com.devinetech.mizu.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.Space

/** The title at the top of every screen except Home. */
@Composable
fun ScreenHeader(
    title: String, onBack: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        if (onBack != null) RoundIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), onBack)
        Text(
            title, modifier = Modifier.weight(1f).semantics { heading() },
            color = MizuColors.Text, fontSize = 28.sp, lineHeight = 34.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
        trailing()
    }
}

/** A floating white icon button. [dot] adds a red dot: say what it means in [label]. */
@Composable
fun RoundIconButton(icon: ImageVector, label: String, onClick: () -> Unit, dot: Boolean = false) {
    Box {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .softShadow(CircleShape)
                .semantics { contentDescription = label },
            shape = CircleShape,
            color = MizuColors.Card
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = MizuColors.Text, modifier = Modifier.size(24.dp))
            }
        }
        if (dot) {
            Surface(
                modifier = Modifier.align(Alignment.TopEnd).offset(x = (-9).dp, y = 9.dp).size(12.dp),
                shape = CircleShape,
                color = Color(0xFFFF3B4E),
                border = BorderStroke(2.dp, MizuColors.Card)
            ) {}
        }
    }
}

/** One row of a menu. The whole row is tappable. */
@Composable
fun MenuRow(icon: ImageVector, title: String, sub: String? = null, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
        Row(
            Modifier.heightIn(min = 60.dp).padding(horizontal = Space.l, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Surface(shape = CircleShape, color = MizuColors.CardHi, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MizuColors.Accent, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = MizuColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (sub != null) Text(sub, color = MizuColors.Muted, fontSize = 13.sp)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null, tint = MizuColors.Muted
            )
        }
    }
}
