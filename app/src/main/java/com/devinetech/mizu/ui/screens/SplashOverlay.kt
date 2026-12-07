package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.ui.theme.InterFont
import kotlinx.coroutines.delay

// Android's splash can't follow the theme chosen in the app, so both halves are always this navy,
// the app icon's own. Keep this the same as mizu_splash in colors.xml.
private val SplashBackground = Color(0xFF0B2342)

/**
 * The app icon's drop filling as the app opens.
 *
 * Android's own splash shows `splash_icon`: the icon's empty drop and ring (ic_focus_fg_p0) in its
 * 288 dp box. This draws the same picture at exactly the same size and place, then the full icon
 * rising from the bottom over it, so the two look like one animation. The app fades in after.
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    val fill = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120)
        fill.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
        name.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        delay(250)
        onFinished()
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(SplashBackground)
            .clearAndSetSemantics { contentDescription = "Mizu" },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(288.dp), contentAlignment = Alignment.Center) {
            Image(painterResource(R.drawable.ic_focus_fg_p0), null, Modifier.fillMaxSize())
            Image(
                painterResource(R.drawable.ic_focus_fg), null,
                Modifier.fillMaxSize().drawWithContent {
                    // The water and the ring rise from the bottom of the icon to its top.
                    val top = size.height * (0.8f - 0.62f * fill.value)
                    clipRect(top = top) { this@drawWithContent.drawContent() }
                }
            )
        }
        Text(
            "Mizu",
            modifier = Modifier.offset(y = 124.dp).graphicsLayer {
                alpha = name.value
                translationY = (1f - name.value) * 12.dp.toPx()
            },
            color = Color(0xFFE8EEF5), fontSize = 36.sp, fontFamily = InterFont, fontWeight = FontWeight.SemiBold
        )
    }
}
