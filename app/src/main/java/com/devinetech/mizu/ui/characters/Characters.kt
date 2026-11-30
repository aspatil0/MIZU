package com.devinetech.mizu.ui.characters

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Every buddy is drawn in a 100 × 120 unit box with plain shapes, so there are
 * no image files to ship. The same drawing runs twice: once with every colour
 * mapped to a grey silhouette, once in full colour clipped to the water level.
 *
 * All designs are original. To use professional art later, replace [draw]
 * with an image or a Rive animation and keep the same fill logic.
 */
typealias Pal = (Color) -> Color

val NormalPal: Pal = { it }

/** Same colours as [NormalPal], but [eye] draws closed, smiling eyes. */
val HappyPal: Pal = { c -> c }

class MizuCharacter(
    val id: String,
    val name: String,
    val vibe: String,
    val bio: String,
    val accent: Color,
    val draw: DrawScope.(Pal) -> Unit
)

object Characters {
    val all: List<MizuCharacter> = listOf(
        MizuCharacter("mizu", "Mizu", "Water spirit",
            "The little droplet samurai who started it all.", Color(0xFF5ED3E8)) { drawMizu(it) },
        MizuCharacter("botto", "Botto", "Gadget robot",
            "A pocket full of gadgets and a head full of snacks.", Color(0xFF7FD8C3)) { drawBotto(it) },
        MizuCharacter("pipko", "Pipko", "Pocket creature",
            "Sparks fly when Pipko gets excited — and hydrated.", Color(0xFFFFD54A)) { drawPipko(it) },
        MizuCharacter("rexi", "Rexi", "Toy-box hero",
            "A wind-up dino who never runs out of steps.", Color(0xFF7CCB5B)) { drawRexi(it) },
        MizuCharacter("hootini", "Hootini", "Wizard school",
            "Top of the class in potions — especially water.", Color(0xFF9C7BE0)) { drawHootini(it) },
        MizuCharacter("mochi", "Mochi", "Squishy friend",
            "Soft, bouncy and always up for a snack.", Color(0xFFFF9EC4)) { drawMochi(it) },
        MizuCharacter("kenji", "Kenji", "Samurai panda",
            "Master of the bamboo sword and the 8-glass discipline.", Color(0xFFF4F6F8)) { drawKenji(it) }
    )

    fun byId(id: String): MizuCharacter = all.firstOrNull { it.id == id } ?: all.first()
}

// ---------------------------------------------------------------------------
// Shared colours & helpers
// ---------------------------------------------------------------------------

private val Ink = Color(0xFF13263B)
private val White = Color(0xFFFFFFFF)
private val Red = Color(0xFFE5484D)
private val Blush = Color(0xFFFF8FA3)
private val Gold = Color(0xFFF2B84B)
private val Amber = Color(0xFFFFA94D)

private fun DrawScope.circle(c: Color, x: Float, y: Float, r: Float) =
    drawCircle(c, r, Offset(x, y))

private fun DrawScope.oval(c: Color, cx: Float, cy: Float, w: Float, h: Float) =
    drawOval(c, Offset(cx - w / 2f, cy - h / 2f), Size(w, h))

private fun DrawScope.rrect(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float) =
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r, r))

private fun DrawScope.line(c: Color, x1: Float, y1: Float, x2: Float, y2: Float, w: Float) =
    drawLine(c, Offset(x1, y1), Offset(x2, y2), strokeWidth = w, cap = StrokeCap.Round)

private fun DrawScope.arc(c: Color, cx: Float, cy: Float, r: Float, start: Float, sweep: Float, w: Float) =
    drawArc(
        color = c, startAngle = start, sweepAngle = sweep, useCenter = false,
        topLeft = Offset(cx - r, cy - r), size = Size(2 * r, 2 * r),
        style = Stroke(width = w, cap = StrokeCap.Round)
    )

private fun DrawScope.shape(c: Color, block: Path.() -> Unit) = drawPath(Path().apply(block), c)

private fun DrawScope.tri(c: Color, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) =
    shape(c) { moveTo(x1, y1); lineTo(x2, y2); lineTo(x3, y3); close() }

private fun DrawScope.star(c: Color, cx: Float, cy: Float, r: Float) = shape(c) {
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) r else r * 0.45f
        val a = (-PI / 2 + i * PI / 5).toFloat()
        val x = cx + cos(a) * radius
        val y = cy + sin(a) * radius
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** Shiny cartoon eye. */
private fun DrawScope.eye(p: Pal, x: Float, y: Float, r: Float) {
    if (p === HappyPal) return happyEye(p, x, y + r * 0.4f, r)
    circle(p(Ink), x, y, r)
    circle(p(White), x - r * 0.35f, y - r * 0.35f, r * 0.4f)
}

private fun DrawScope.smile(p: Pal, cx: Float, cy: Float, r: Float, w: Float = 2.4f) =
    arc(p(Ink), cx, cy, r, 20f, 140f, w)

/** Closed happy eye (upside-down U). */
private fun DrawScope.happyEye(p: Pal, cx: Float, cy: Float, r: Float) =
    arc(p(Ink), cx, cy, r, 200f, 140f, 2.6f)

// ---------------------------------------------------------------------------
// 1. Mizu — droplet samurai
// ---------------------------------------------------------------------------

private fun DrawScope.drawMizu(p: Pal) {
    val body = Color(0xFF5ED3E8)
    val hair = Color(0xFF2B3E5C)
    // topknot
    line(p(hair), 50f, 10f, 50f, 20f, 5f)
    oval(p(hair), 50f, 8f, 16f, 11f)
    // drop
    shape(p(body)) {
        moveTo(50f, 14f)
        cubicTo(36f, 38f, 14f, 56f, 14f, 80f)
        cubicTo(14f, 101f, 30f, 116f, 50f, 116f)
        cubicTo(70f, 116f, 86f, 101f, 86f, 80f)
        cubicTo(86f, 56f, 64f, 38f, 50f, 14f)
        close()
    }
    oval(p(Color(0xFFB9F1FA)), 29f, 74f, 8f, 18f)
    // headband + flowing tails
    rrect(p(Red), 22f, 52f, 56f, 9f, 3f)
    tri(p(Red), 74f, 54f, 95f, 46f, 90f, 60f)
    tri(p(Red), 74f, 57f, 93f, 64f, 84f, 72f)
    // face
    eye(p, 40f, 82f, 5.5f)
    eye(p, 60f, 82f, 5.5f)
    oval(p(Blush), 30f, 92f, 9f, 5f)
    oval(p(Blush), 70f, 92f, 9f, 5f)
    smile(p, 50f, 89f, 6f)
}

// ---------------------------------------------------------------------------
// 2. Botto — round gadget robot bear
// ---------------------------------------------------------------------------

private fun DrawScope.drawBotto(p: Pal) {
    val mint = Color(0xFF7FD8C3)
    val mintD = Color(0xFF4FB59E)
    // antenna
    line(p(Color(0xFFB8C7D6)), 50f, 18f, 50f, 7f, 2.6f)
    circle(p(Red), 50f, 6f, 4.5f)
    // ears
    circle(p(mintD), 25f, 24f, 9f)
    circle(p(mintD), 75f, 24f, 9f)
    circle(p(White), 25f, 24f, 4f)
    circle(p(White), 75f, 24f, 4f)
    // arms + body
    oval(p(mintD), 25f, 86f, 12f, 24f)
    oval(p(mintD), 75f, 86f, 12f, 24f)
    rrect(p(mint), 28f, 68f, 44f, 42f, 14f)
    // gadget pocket
    drawArc(p(White), 0f, 180f, true, Offset(38f, 78f), Size(24f, 22f))
    line(p(Color(0xFFB8C7D6)), 39f, 89f, 61f, 89f, 1.6f)
    // feet
    oval(p(White), 39f, 111f, 18f, 9f)
    oval(p(White), 61f, 111f, 18f, 9f)
    // head
    circle(p(mint), 50f, 44f, 28f)
    oval(p(White), 50f, 50f, 42f, 30f)
    eye(p, 41f, 46f, 4.8f)
    eye(p, 59f, 46f, 4.8f)
    circle(p(Red), 50f, 53f, 3.2f)
    smile(p, 50f, 55f, 6.5f)
    // bell collar
    rrect(p(Gold), 33f, 68f, 34f, 5f, 2.5f)
    circle(p(Gold), 50f, 75f, 3.8f)
}

// ---------------------------------------------------------------------------
// 3. Pipko — spark hamster
// ---------------------------------------------------------------------------

private fun DrawScope.drawPipko(p: Pal) {
    val yel = Color(0xFFFFD54A)
    val yelD = Color(0xFFF2B53A)
    val tip = Color(0xFF6B4A2B)
    // star tail
    star(p(Amber), 88f, 92f, 12f)
    // ears
    tri(p(yel), 22f, 54f, 15f, 16f, 44f, 42f)
    tri(p(tip), 15f, 16f, 18.5f, 31f, 26f, 26f)
    tri(p(yel), 78f, 54f, 85f, 16f, 56f, 42f)
    tri(p(tip), 85f, 16f, 81.5f, 31f, 74f, 26f)
    // body
    circle(p(yel), 50f, 76f, 36f)
    oval(p(Color(0xFFFFEFB0)), 50f, 92f, 40f, 28f)
    // feet + paws
    oval(p(yelD), 36f, 112f, 16f, 8f)
    oval(p(yelD), 64f, 112f, 16f, 8f)
    oval(p(yelD), 38f, 92f, 10f, 7f)
    oval(p(yelD), 62f, 92f, 10f, 7f)
    // face
    eye(p, 38f, 66f, 5.5f)
    eye(p, 62f, 66f, 5.5f)
    circle(p(Color(0xFFFF6B6B)), 25f, 78f, 7f)
    circle(p(Color(0xFFFF6B6B)), 75f, 78f, 7f)
    arc(p(Ink), 46.5f, 74f, 3.5f, 0f, 180f, 2.2f)
    arc(p(Ink), 53.5f, 74f, 3.5f, 0f, 180f, 2.2f)
}

// ---------------------------------------------------------------------------
// 4. Rexi — wind-up toy dino
// ---------------------------------------------------------------------------

private fun DrawScope.drawRexi(p: Pal) {
    val g = Color(0xFF7CCB5B)
    val gD = Color(0xFF5AA83E)
    // wind-up key
    line(p(Gold), 30f, 80f, 17f, 77f, 3.2f)
    oval(p(Gold), 12f, 70f, 10f, 13f)
    oval(p(Gold), 12f, 84f, 10f, 13f)
    // tail
    shape(p(g)) {
        moveTo(34f, 74f)
        cubicTo(18f, 84f, 10f, 96f, 4f, 110f)
        cubicTo(16f, 106f, 30f, 100f, 42f, 96f)
        close()
    }
    // back spikes
    tri(p(Amber), 58f, 14f, 50f, 20f, 58f, 26f)
    tri(p(Amber), 50f, 28f, 42f, 36f, 52f, 40f)
    tri(p(Amber), 46f, 46f, 36f, 52f, 46f, 58f)
    tri(p(Amber), 40f, 62f, 28f, 66f, 38f, 74f)
    // legs
    rrect(p(gD), 34f, 96f, 13f, 19f, 5f)
    rrect(p(gD), 56f, 96f, 13f, 19f, 5f)
    // body
    oval(p(g), 50f, 82f, 50f, 40f)
    oval(p(Color(0xFFD7F2B8)), 57f, 86f, 26f, 28f)
    for (i in 0..2) line(p(Color(0xFFB6DE8E)), 49f, 78f + i * 7f, 65f, 78f + i * 7f, 1.6f)
    // neck + head
    oval(p(g), 62f, 52f, 22f, 32f)
    oval(p(g), 67f, 34f, 38f, 30f)
    eye(p, 73f, 30f, 5f)
    circle(p(Ink), 83f, 38f, 1.4f)
    arc(p(Ink), 74f, 39f, 7f, 10f, 110f, 2.2f)
    // tiny arm
    oval(p(gD), 70f, 74f, 12f, 7f)
}

// ---------------------------------------------------------------------------
// 5. Hootini — wizard owl
// ---------------------------------------------------------------------------

private fun DrawScope.drawHootini(p: Pal) {
    val purple = Color(0xFF9C7BE0)
    val purpleD = Color(0xFF7A5BC4)
    val teal = Color(0xFF2FB5A8)
    val hat = Color(0xFF2B3A8C)
    // wings
    oval(p(purpleD), 21f, 82f, 16f, 36f)
    oval(p(purpleD), 79f, 82f, 16f, 36f)
    // body
    oval(p(purple), 50f, 78f, 60f, 70f)
    oval(p(Color(0xFFE6DAFF)), 50f, 92f, 36f, 36f)
    arc(p(purpleD), 44f, 88f, 4f, 20f, 140f, 1.8f)
    arc(p(purpleD), 56f, 88f, 4f, 20f, 140f, 1.8f)
    arc(p(purpleD), 50f, 98f, 4f, 20f, 140f, 1.8f)
    // striped scarf
    rrect(p(teal), 25f, 68f, 50f, 8f, 4f)
    for (x in listOf(34f, 46f, 58f)) drawRect(p(White), Offset(x, 68f), Size(4f, 8f))
    rrect(p(teal), 60f, 72f, 8f, 18f, 3f)
    // eyes + round glasses
    circle(p(White), 38f, 56f, 11f)
    circle(p(White), 62f, 56f, 11f)
    eye(p, 39f, 57f, 5f)
    eye(p, 61f, 57f, 5f)
    drawCircle(p(Gold), 12f, Offset(38f, 56f), style = Stroke(2.4f))
    drawCircle(p(Gold), 12f, Offset(62f, 56f), style = Stroke(2.4f))
    tri(p(Amber), 46f, 65f, 54f, 65f, 50f, 72f)
    // feet
    oval(p(Amber), 42f, 113f, 10f, 5f)
    oval(p(Amber), 58f, 113f, 10f, 5f)
    // wizard hat
    shape(p(hat)) {
        moveTo(29f, 42f)
        lineTo(71f, 42f)
        lineTo(60f, 14f)
        cubicTo(58f, 6f, 64f, 2f, 70f, 4f)
        cubicTo(60f, 6f, 54f, 10f, 50f, 18f)
        close()
    }
    oval(p(hat), 50f, 43f, 58f, 8f)
    star(p(Gold), 52f, 31f, 5.5f)
}

// ---------------------------------------------------------------------------
// 6. Mochi — squishy blob with a sprout
// ---------------------------------------------------------------------------

private fun DrawScope.drawMochi(p: Pal) {
    val pink = Color(0xFFFF9EC4)
    val leaf = Color(0xFF6CC24A)
    // sprout
    line(p(leaf), 50f, 50f, 50f, 30f, 3f)
    rotate(-30f, Offset(42f, 30f)) { oval(p(leaf), 42f, 30f, 18f, 9f) }
    rotate(30f, Offset(58f, 26f)) { oval(p(leaf), 58f, 26f, 18f, 9f) }
    // blob
    shape(p(pink)) {
        moveTo(10f, 110f)
        cubicTo(4f, 80f, 20f, 46f, 50f, 46f)
        cubicTo(80f, 46f, 96f, 80f, 90f, 110f)
        cubicTo(70f, 118f, 30f, 118f, 10f, 110f)
        close()
    }
    oval(p(Color(0xFFFFD1E3)), 28f, 70f, 10f, 18f)
    circle(p(Color(0xFFFFD1E3)), 34f, 58f, 3f)
    // face
    happyEye(p, 38f, 84f, 5f)
    happyEye(p, 62f, 84f, 5f)
    oval(p(Blush), 27f, 92f, 10f, 6f)
    oval(p(Blush), 73f, 92f, 10f, 6f)
    drawArc(p(Red), 0f, 180f, true, Offset(45f, 88f), Size(10f, 10f))
}

// ---------------------------------------------------------------------------
// 7. Kenji — samurai panda
// ---------------------------------------------------------------------------

private fun DrawScope.drawKenji(p: Pal) {
    val fur = Color(0xFFF4F6F8)
    val dark = Color(0xFF2A2F3A)
    // ears
    circle(p(dark), 28f, 22f, 9f)
    circle(p(dark), 72f, 22f, 9f)
    // bamboo sword
    line(p(Color(0xFF9ED36A)), 80f, 98f, 96f, 60f, 4f)
    line(p(Color(0xFF6FA845)), 85f, 86f, 89f, 87f, 2f)
    line(p(Color(0xFF6FA845)), 90f, 74f, 94f, 75f, 2f)
    // body
    oval(p(dark), 50f, 90f, 54f, 46f)
    oval(p(fur), 50f, 94f, 32f, 30f)
    oval(p(dark), 24f, 88f, 14f, 24f)
    oval(p(dark), 77f, 92f, 14f, 22f)
    oval(p(dark), 38f, 113f, 16f, 9f)
    oval(p(dark), 62f, 113f, 16f, 9f)
    // head
    circle(p(fur), 50f, 44f, 27f)
    rotate(-20f, Offset(39f, 47f)) { oval(p(dark), 39f, 47f, 13f, 17f) }
    rotate(20f, Offset(61f, 47f)) { oval(p(dark), 61f, 47f, 13f, 17f) }
    circle(p(White), 40f, 46f, 3.4f)
    circle(p(White), 60f, 46f, 3.4f)
    oval(p(dark), 50f, 56f, 8f, 5f)
    arc(p(dark), 50f, 58f, 5f, 30f, 120f, 2.2f)
    // headband
    rrect(p(Red), 23f, 27f, 54f, 7f, 3f)
    tri(p(Red), 74f, 29f, 91f, 21f, 88f, 34f)
    circle(p(White), 50f, 30.5f, 2.6f)
}
