package com.devinetech.mizu.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.devinetech.mizu.R
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.IslandMood
import com.devinetech.mizu.data.IslandSky
import com.devinetech.mizu.data.IslandSpots
import com.devinetech.mizu.data.IslandView
import com.devinetech.mizu.data.SceneSpot
import com.devinetech.mizu.data.personalityLines
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.screens.SpeechBubble
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** About 13 % of the island's width, so the crew reads clearly on the painting. */
private const val BUDDY_SIZE = 0.13f

private enum class Behaviour { PLAY, SLOW, HUDDLE, DANCE, WAVE }

/**
 * The crew on the painted island. Buddies stand only on walkable spots, each with a soft shadow,
 * nearer ones in front. Happy ones hop, wander (sometimes in pairs) and show hearts or notes;
 * scared ones huddle by the hut and droop; on a good night they dance round the fire; the buddy
 * coming home today waves from the raft. Tap one to hear what it says.
 */
@Composable
fun IslandCrew(view: IslandView, sky: IslandSky, stage: Int, sceneW: Dp, sceneH: Dp, animate: Boolean = true) {
    var talking by remember { mutableStateOf<String?>(null) }
    val buddySize = sceneW * BUDDY_SIZE
    val walkable = remember(stage) { IslandSpots.walkable(stage) }
    val party = sky == IslandSky.NIGHT && view.mood == IslandMood.THRIVING
    val behaviour = when (view.mood) {
        IslandMood.SCARED -> Behaviour.HUDDLE
        IslandMood.WAITING -> Behaviour.SLOW
        else -> if (party) Behaviour.DANCE else Behaviour.PLAY
    }
    val arriving = view.arrivingToday?.takeIf { view.mood == IslandMood.RETURNING }
    val onIsland = view.home.filter { it != arriving }
    // Where each buddy is heading, shared so a buddy can join a friend.
    val targets = remember { mutableStateMapOf<String, SceneSpot>() }

    Box(Modifier.fillMaxSize()) {
        onIsland.forEachIndexed { i, id ->
            val start = when (behaviour) {
                Behaviour.HUDDLE -> SceneSpot(IslandSpots.HUDDLE.x - 0.08f + i * 0.04f, IslandSpots.HUDDLE.y + 0.02f + (i % 2) * 0.015f)
                Behaviour.DANCE -> {
                    val a = 2 * PI * i / onIsland.size.coerceAtLeast(1)
                    SceneSpot(IslandSpots.BONFIRE.x + 0.15f * cos(a).toFloat(), IslandSpots.BONFIRE.y + 0.035f * sin(a).toFloat())
                }
                else -> walkable[(i * 3) % walkable.size]
            }
            Walker(id, i, start, buddySize, sceneW, sceneH, behaviour, walkable, targets, animate) {
                talking = if (talking == id) null else id
            }
        }
        if (arriving != null) {
            val rw = sceneW * 0.24f
            val rh = rw * (512f / 455f)
            Image(
                painterResource(R.drawable.island_raft), null,
                Modifier
                    .offset(sceneW * IslandSpots.RAFT.x - rw / 2, sceneH * IslandSpots.RAFT.y - rh * 0.8f)
                    .size(rw, rh)
                    .zIndex(IslandSpots.RAFT.y),
                contentScale = ContentScale.Fit
            )
            Walker(
                arriving, 99, SceneSpot(IslandSpots.RAFT.x + 0.01f, IslandSpots.RAFT.y - 0.035f), buddySize, sceneW, sceneH,
                Behaviour.WAVE, walkable, targets, animate
            ) { talking = if (talking == arriving) null else arriving }
        }
        talking?.let { id ->
            val line = remember(id) { personalityLines(id).random() }
            Box(
                Modifier
                    .offset(sceneW * 0.06f, sceneH * 0.30f)
                    .widthIn(max = sceneW * 0.85f)
                    .zIndex(10f)
                    .clickable { talking = null }
            ) { SpeechBubble("${Buddies.byId(id).name}: ${line.textEn}") }
        }
    }
}

@Composable
private fun Walker(
    id: String, index: Int, start: SceneSpot, bs: Dp, sceneW: Dp, sceneH: Dp,
    behaviour: Behaviour, walkable: List<SceneSpot>, targets: MutableMap<String, SceneSpot>,
    animate: Boolean, onTap: () -> Unit
) {
    val buddy = remember(id) { Buddies.byId(id) }
    val pos = remember(id, behaviour) { Animatable(Offset(start.x, start.y), Offset.VectorConverter) }
    val hop = remember(id) { Animatable(0f) }
    var depth by remember(id, behaviour) { mutableStateOf(start.y) }
    var cheer by remember { mutableStateOf<String?>(null) }

    if (animate && (behaviour == Behaviour.PLAY || behaviour == Behaviour.SLOW)) {
        LaunchedEffect(id, behaviour) {
            val random = Random(id.hashCode() + index)
            val slow = if (behaviour == Behaviour.SLOW) 1.8f else 1f
            delay(random.nextLong(300, 1800))
            while (true) {
                // Somewhere nearby, or along with a friend now and then.
                val friend = targets.entries.firstOrNull { it.key != id && random.nextInt(4) == 0 }?.value
                val here = pos.value
                val next = friend?.let { SceneSpot((it.x + 0.07f).coerceAtMost(0.9f), it.y + 0.01f) }
                    ?: walkable.sortedBy { hypot(it.x - here.x, it.y - here.y) }.take(4).random(random)
                targets[id] = next
                depth = next.y
                pos.animateTo(Offset(next.x, next.y), tween((random.nextInt(2400, 4000) * slow).toInt(), easing = FastOutSlowInEasing))
                repeat(random.nextInt(0, 3)) {
                    hop.animateTo(1f, tween(170)); hop.animateTo(0f, tween(190))
                }
                if (behaviour == Behaviour.PLAY && random.nextInt(3) == 0) {
                    cheer = if (random.nextBoolean()) "♥" else "♪"
                    launch { delay(1400); cheer = null }
                }
                delay((random.nextLong(2200, 4800) * slow).toLong())
            }
        }
    }
    val clock = if (animate) rememberInfiniteTransition(label = "buddy") else null
    val wobble = clock?.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(if (behaviour == Behaviour.HUDDLE) 160 else 900, easing = LinearEasing), RepeatMode.Reverse),
        label = "wobble"
    )
    val box = bs * 1.25f
    Box(
        Modifier
            .zIndex(depth)
            .size(box)
            .graphicsLayer {
                translationX = sceneW.toPx() * pos.value.x - box.toPx() / 2
                translationY = sceneH.toPx() * pos.value.y - box.toPx()
            }
            .semantics {
                contentDescription = buddy.name
                role = Role.Button
                onClick { onTap(); true }
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onTap)
    ) {
        // A soft contact shadow on the sand.
        Canvas(Modifier.fillMaxSize()) {
            val squash = 1f - 0.35f * hop.value
            drawOval(
                Color(0x40203040),
                topLeft = Offset(this.size.width / 2 - bs.toPx() * 0.34f * squash, this.size.height - bs.toPx() * 0.12f),
                size = Size(bs.toPx() * 0.68f * squash, bs.toPx() * 0.14f)
            )
        }
        Box(
            Modifier
                .offset(x = (box - bs) / 2)
                .size(bs)
                .graphicsLayer {
                    val w = wobble?.value ?: 0.5f
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    translationY = -bs.toPx() * (0.32f * hop.value + 0.04f) + (box - bs).toPx() * 0.6f
                    when (behaviour) {
                        Behaviour.HUDDLE -> {
                            rotationZ = (w - 0.5f) * 5f   // trembling
                            scaleY = 0.93f                 // a little droop
                        }
                        Behaviour.DANCE -> translationY -= bs.toPx() * 0.16f * w
                        Behaviour.WAVE -> rotationZ = (w - 0.5f) * 14f
                        Behaviour.SLOW -> rotationZ = (w - 0.5f) * 2f
                        Behaviour.PLAY -> translationY -= bs.toPx() * 0.04f * w
                    }
                }
        ) {
            CharacterCanvas(buddy, 1f, Modifier.fillMaxSize(), mood = if (behaviour == Behaviour.HUDDLE) Mood.NORMAL else Mood.HAPPY)
        }
        cheer?.let {
            Text(
                it, color = if (it == "♥") Color(0xFFFF6B8B) else Color(0xFF3D7BFF), fontSize = 16.sp,
                modifier = Modifier.offset(x = box * 0.62f).graphicsLayer { translationY = -bs.toPx() * 0.15f }
            )
        }
    }
}
