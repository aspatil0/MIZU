package com.devinetech.mizu.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.ui.components.MizuLogo
import com.devinetech.mizu.ui.theme.HeadingFont
import kotlinx.coroutines.delay

// Android's splash can't follow the theme chosen in the app, so both halves are always light.
// Keep this the same as mizu_splash in colors.xml.
private val SplashBackground = Color(0xFFE1F1FF)

/**
 * Mizu's picture filling with colour as the app opens.
 *
 * Android's own splash shows `splash_logo.webp`: a pale copy of the logo in a 192 dp circle on a
 * 288 dp square (tools/brand/make_icons.py). This draws the same picture at exactly the same size
 * and place, with full colour rising from the bottom, so the two look like one animation.
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    val fill = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120)
        fill.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        name.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 240f))
        delay(300)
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
            Image(painterResource(R.drawable.splash_logo), null, Modifier.fillMaxSize())
            MizuLogo(Modifier.size(192.dp), fill = { fill.value }, pale = false)
        }
        Text(
            "Mizu",
            modifier = Modifier.offset(y = 136.dp).graphicsLayer {
                alpha = name.value.coerceIn(0f, 1f)
                translationY = (1f - name.value) * 24.dp.toPx()
            },
            color = Color(0xFF0B2A5B), fontSize = 40.sp, fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold
        )
    }
}
