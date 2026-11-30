package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.ui.characters.rememberFillArt
import com.devinetech.mizu.ui.fill.LiquidFill
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors
import kotlinx.coroutines.delay

/**
 * Mizu filling up as the app opens.
 *
 * Android's own splash screen can't animate like this on every version, so it only shows
 * Mizu's silhouette (`splash_mizu.xml`). This picks up from there at exactly the same size
 * and position, so the two look like one animation. Keep both at 120 × 144 dp.
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val name = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120)
        progress = 1f
        delay(550)
        name.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 240f))
        delay(350)
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MizuColors.Bg)
            .clearAndSetSemantics { contentDescription = "Mizu" },
        contentAlignment = Alignment.Center
    ) {
        LiquidFill(
            art = rememberFillArt(Buddies.byId("mizu")),
            progress = progress,
            bumpKey = 0,
            description = "",
            modifier = Modifier.size(width = 120.dp, height = 144.dp)
        )
        Text(
            "Mizu",
            modifier = Modifier.offset(y = 116.dp).graphicsLayer {
                alpha = name.value.coerceIn(0f, 1f)
                translationY = (1f - name.value) * 24.dp.toPx()
            },
            color = MizuColors.Text, fontSize = 40.sp, fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
    }
}
