package com.devinetech.mizu.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Container
import com.devinetech.mizu.data.Drink
import com.devinetech.mizu.data.Serving
import com.devinetech.mizu.data.isAllWater
import com.devinetech.mizu.ui.characters.withFills

// The colours of the drink in every icon: WATER and WATER_LIGHT in tools/art/scenes.py.
private val Liquid = Color(0xFF3FA9FF)
private val LiquidLight = Color(0xFF8AD4FF)

@get:DrawableRes
internal val Container.icon: Int
    get() = when (this) {
        Container.SMALL_GLASS, Container.GLASS -> R.drawable.icon_glass
        Container.LARGE_GLASS -> R.drawable.icon_glass_large
        Container.BOTTLE -> R.drawable.icon_bottle
        Container.LARGE_BOTTLE -> R.drawable.icon_bottle_large
        Container.TEA_GLASS -> R.drawable.icon_tea_glass
        Container.SMALL_CUP, Container.CUP -> R.drawable.icon_cup
        Container.LARGE_CUP -> R.drawable.icon_cup_large
        Container.MUG -> R.drawable.icon_mug
        Container.COCONUT -> R.drawable.icon_coconut
        Container.CARTON -> R.drawable.icon_carton
        Container.SMALL_TEA_GLASS -> R.drawable.icon_tea_glass
        Container.SMALL_KULHAD, Container.KULHAD -> R.drawable.icon_kulhad
        Container.LARGE_KULHAD -> R.drawable.icon_kulhad_large
        Container.SMALL_TUMBLER, Container.TUMBLER -> R.drawable.icon_tumbler
        Container.KATORI -> R.drawable.icon_katori
    }

/** Small sizes use the same picture as the normal ones, drawn smaller. */
private val Container.scale: Float
    get() = when (this) {
        Container.SMALL_GLASS, Container.SMALL_CUP, Container.SMALL_TEA_GLASS,
        Container.SMALL_KULHAD, Container.SMALL_TUMBLER -> 0.78f
        else -> 1f
    }

/** A serving's picture, with the drink in its own colour. It's decorative: label its button. */
@Composable
fun ServingIcon(serving: Serving, drink: Drink, modifier: Modifier = Modifier) {
    val source = ImageVector.vectorResource(serving.container.icon)
    val vector = remember(source, drink) {
        if (drink.isAllWater) source else source.withLiquid(Color(drink.color))
    }
    Image(
        rememberVectorPainter(vector), contentDescription = null,
        modifier = modifier.scale(serving.container.scale)
    )
}

internal fun ImageVector.withLiquid(color: Color): ImageVector {
    val fills = mapOf(Liquid to color, LiquidLight to lerp(color, Color.White, 0.4f))
    return withFills { (it as? SolidColor)?.let { fill -> fills[fill.value] }?.let { new -> SolidColor(new) } ?: it }
}
