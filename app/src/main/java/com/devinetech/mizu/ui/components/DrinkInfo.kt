package com.devinetech.mizu.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.SUGAR_NOTE
import com.devinetech.mizu.data.USDA_DRINKS
import com.devinetech.mizu.data.isAllWater
import com.devinetech.mizu.data.waterIn
import com.devinetech.mizu.data.waterShare
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space

/** How much of the chosen drink is water. Plain water needs no explaining, so it shows nothing. */
@Composable
fun DrinkInfo(drink: Drink, modifier: Modifier = Modifier) {
    if (drink.isAllWater) return
    var showGuide by rememberSaveable { mutableStateOf(false) }

    Surface(modifier.fillMaxWidth(), shape = MizuShapes.Control, color = MizuColors.Inset) {
        Row(
            Modifier.padding(start = Space.m, top = Space.s, bottom = Space.s),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "${drink.name} · ${drink.waterShare.text()}", color = MizuColors.Text,
                    fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold
                )
                ProgressBar(drink.waterPercent / 100f, MizuColors.Accent)
                Text(
                    stringResource(R.string.drink_info_detail, drink.detail),
                    color = MizuColors.Muted, fontSize = 12.sp, lineHeight = 16.sp
                )
                if (drink.sweet) {
                    Text(
                        SUGAR_NOTE.text(), color = MizuColors.AmberText, fontSize = 12.sp, lineHeight = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            IconButton(onClick = { showGuide = true }) {
                Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.drink_how), tint = MizuColors.Link)
            }
        }
    }

    // A dialog, so it can also open on top of the Add water sheet.
    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            containerColor = MizuColors.Sheet,
            title = { Text(stringResource(R.string.drink_how), color = MizuColors.Text) },
            text = { DrinkGuide(Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = {
                TextButton(onClick = { showGuide = false }) {
                    Text(stringResource(R.string.got_it), color = MizuColors.Link, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

private const val GUIDE_ML = 250

/** Every drink compared, then where the numbers come from. */
@Composable
internal fun DrinkGuide(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Text(
            stringResource(R.string.guide_intro, GUIDE_ML),
            color = MizuColors.Text, fontSize = 15.sp, lineHeight = 20.sp
        )
        DRINKS.forEach { drink ->
            Row(
                Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m)
            ) {
                CupIcon(Color(drink.color), Modifier.size(28.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        Text(
                            drink.title, Modifier.weight(1f), color = MizuColors.Text,
                            fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${drink.waterIn(GUIDE_ML)} ml", color = MizuColors.Link,
                            fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    ProgressBar(drink.waterPercent / 100f, MizuColors.Accent)
                    Text(
                        drink.waterShare.text().replaceFirstChar(Char::uppercase) +
                            if (drink.sweet) " · " + stringResource(R.string.sweet_tag) else "",
                        color = MizuColors.Muted, fontSize = 12.sp, lineHeight = 16.sp
                    )
                }
            }
        }
        Text(
            stringResource(R.string.guide_sources, USDA_DRINKS),
            color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp
        )
        Text(
            stringResource(R.string.guide_safety),
            color = MizuColors.Muted, fontSize = 13.sp, lineHeight = 18.sp
        )
    }
}
