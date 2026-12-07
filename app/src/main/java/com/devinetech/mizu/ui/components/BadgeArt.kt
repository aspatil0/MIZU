package com.devinetech.mizu.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import com.devinetech.mizu.data.BadgeDef
import com.devinetech.mizu.data.BadgeTier
import com.devinetech.mizu.ui.focus.Medal
import com.devinetech.mizu.ui.theme.MizuColors

/** Each tier's metal, from dark to light, and the colour for text about it. */
internal fun tierColours(tier: BadgeTier): List<Color> = when (tier) {
    BadgeTier.BRONZE -> listOf(Color(0xFF8A4B22), Color(0xFFC77D46), Color(0xFFF0B07A))
    BadgeTier.SILVER -> listOf(Color(0xFF6E7884), Color(0xFFB4BDC8), Color(0xFFEEF2F6))
    BadgeTier.GOLD -> listOf(Color(0xFF9A6A12), Color(0xFFE0A93A), Color(0xFFFFE592))
    BadgeTier.LEGENDARY -> listOf(Color(0xFF3B47C9), Color(0xFF8E5CF0), Color(0xFFFFD36B))
}

/** Custom art for a badge, `res/drawable-nodpi/badge_<id>.webp`, or 0 if there isn't any. */
@SuppressLint("DiscouragedApi")
fun badgeArt(context: Context, id: String): Int =
    context.resources.getIdentifier("badge_$id", "drawable", context.packageName)

/**
 * A badge as a medallion: ribbon tails, a tier-coloured rim, a lighter face with the badge's icon,
 * a highlight, and on Gold and Legendary a slow shine across it. Locked badges are soft grey
 * silhouettes. Decorative: the screen around it names the badge.
 */
@Composable
fun BadgeMedallion(def: BadgeDef, earned: Boolean, diameter: Dp, modifier: Modifier = Modifier, animate: Boolean = true) {
    // Focus draws the same badge as a flat metal medal.
    if (MizuColors.isFocus) {
        Medal(def.tier, def.category, earned, modifier, diameter)
        return
    }
    val context = LocalContext.current
    val art = remember(def.id) { badgeArt(context, def.id) }
    val shines = earned && animate && (def.tier == BadgeTier.GOLD || def.tier == BadgeTier.LEGENDARY)
    val sweep: () -> Float = if (shines) {
        val clock = rememberInfiniteTransition(label = "shine")
        val v = clock.animateFloat(-1f, 2f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "sweep")
        ({ v.value })
    } else ({ -2f })
    val metal = if (earned) tierColours(def.tier) else listOf(Color(0xFFB9C3CF), Color(0xFFCDD5DE), Color(0xFFE3E8EE))
    val face = remember { Path() }
    if (art != 0) {
        Image(
            painterResource(art), null, modifier.size(diameter).clearAndSetSemantics {}, contentScale = ContentScale.Fit,
            colorFilter = if (earned) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        )
        return
    }
    Box(modifier.size(diameter).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val w = size.width
                val c = Offset(w / 2, w * 0.44f)
                val r = w * 0.36f
                val rim = Brush.linearGradient(metal, Offset(0f, 0f), Offset(w, w))
                val inner = Brush.radialGradient(listOf(metal[2], metal[1]), c.copy(y = c.y - r * 0.3f), r * 1.2f)
                val ribbonLeft = Path().apply {
                    moveTo(c.x - r * 0.55f, c.y + r * 0.6f); lineTo(c.x - r * 0.85f, c.y + r * 1.55f)
                    lineTo(c.x - r * 0.5f, c.y + r * 1.35f); lineTo(c.x - r * 0.2f, c.y + r * 1.62f); lineTo(c.x - r * 0.05f, c.y + r * 0.7f); close()
                }
                val ribbonRight = Path().apply {
                    moveTo(c.x + r * 0.55f, c.y + r * 0.6f); lineTo(c.x + r * 0.85f, c.y + r * 1.55f)
                    lineTo(c.x + r * 0.5f, c.y + r * 1.35f); lineTo(c.x + r * 0.2f, c.y + r * 1.62f); lineTo(c.x + r * 0.05f, c.y + r * 0.7f); close()
                }
                val ribbon = if (earned) ribbonColour(def.tier) else Color(0xFFC4CCD6)
                face.rewind()
                face.addOval(androidx.compose.ui.geometry.Rect(c, r * 0.8f))
                onDrawBehind {
                    drawPath(ribbonLeft, ribbon)
                    drawPath(ribbonRight, ribbon.copy(alpha = 0.85f))
                    drawCircle(Color(0x33000000), r * 1.04f, c.copy(y = c.y + w * 0.02f)) // soft depth
                    drawCircle(rim, r, c)
                    drawCircle(inner, r * 0.8f, c)
                    drawCircle(Color.White.copy(alpha = 0.35f), r * 0.8f, c, style = Stroke(w * 0.012f))
                    // A highlight on the upper left.
                    drawArc(Color.White.copy(alpha = 0.45f), 200f, 70f, false, Offset(c.x - r * 0.88f, c.y - r * 0.88f),
                        Size(r * 1.76f, r * 1.76f), style = Stroke(w * 0.03f))
                    val s = sweep()
                    if (s > -1f) clipPath(face) {
                        val x = s * w
                        drawRect(Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                            Offset(x - w * 0.25f, 0f), Offset(x + w * 0.05f, w)
                        ))
                    }
                }
            }
        )
        Text(
            if (def.hidden && !earned) "?" else def.icon, fontSize = with(LocalDensity.current) { (diameter * 0.3f).toSp() },
            modifier = Modifier.graphicsLayer {
                translationY = -diameter.toPx() * 0.06f
                alpha = if (earned) 1f else 0.35f
            }
        )
    }
}

/**
 * The same medallion drawn on an Android [Canvas], in the square at ([left], [top]) of side [w]:
 * for notifications and the share card, which are bitmaps rather than Compose.
 */
fun drawMedallion(context: Context, canvas: Canvas, def: BadgeDef, left: Float, top: Float, w: Float) {
    val art = badgeArt(context, def.id)
    if (art != 0) {
        BitmapFactory.decodeResource(context.resources, art)?.let { b ->
            canvas.drawBitmap(b, null, RectF(left, top, left + w, top + w), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
            return
        }
    }
    val metal = tierColours(def.tier).map { it.toArgb() }
    val cx = left + w / 2
    val cy = top + w * 0.44f
    val r = w * 0.36f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Ribbon tails.
    paint.color = ribbonColour(def.tier).toArgb()
    for (side in listOf(-1f, 1f)) {
        val p = android.graphics.Path().apply {
            moveTo(cx + side * r * 0.55f, cy + r * 0.6f); lineTo(cx + side * r * 0.85f, cy + r * 1.55f)
            lineTo(cx + side * r * 0.5f, cy + r * 1.35f); lineTo(cx + side * r * 0.2f, cy + r * 1.62f)
            lineTo(cx + side * r * 0.05f, cy + r * 0.7f); close()
        }
        canvas.drawPath(p, paint)
    }
    paint.color = 0x33000000
    canvas.drawCircle(cx, cy + w * 0.02f, r * 1.04f, paint)
    // A shader keeps the paint's alpha, so make it opaque again after the shadow.
    paint.color = android.graphics.Color.BLACK
    paint.shader = LinearGradient(left, top, left + w, top + w, metal.toIntArray(), null, Shader.TileMode.CLAMP)
    canvas.drawCircle(cx, cy, r, paint)
    paint.shader = RadialGradient(cx, cy - r * 0.3f, r * 1.2f, metal[2], metal[1], Shader.TileMode.CLAMP)
    canvas.drawCircle(cx, cy, r * 0.8f, paint)
    paint.shader = null
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = w * 0.012f
    paint.color = 0x59FFFFFF
    canvas.drawCircle(cx, cy, r * 0.8f, paint)
    paint.strokeWidth = w * 0.03f
    paint.color = 0x73FFFFFF
    canvas.drawArc(RectF(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f), 200f, 70f, false, paint)
    paint.style = Paint.Style.FILL
    paint.color = android.graphics.Color.BLACK
    paint.textSize = w * 0.3f
    paint.textAlign = Paint.Align.CENTER
    canvas.drawText(def.icon, cx, cy - (paint.descent() + paint.ascent()) / 2, paint)
}

/** The ribbon's colour for each tier. */
internal fun ribbonColour(tier: BadgeTier): Color = when (tier) {
    BadgeTier.BRONZE -> Color(0xFFD9534F)
    BadgeTier.SILVER -> Color(0xFF3D7BFF)
    BadgeTier.GOLD -> Color(0xFFE0533D)
    BadgeTier.LEGENDARY -> Color(0xFF7B3FE4)
}

/** The medallion as a bitmap, for a notification's large icon. */
fun badgeBitmap(context: Context, def: BadgeDef, size: Int = 256): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    drawMedallion(context, Canvas(bitmap), def, 0f, 0f, size.toFloat())
    return bitmap
}
