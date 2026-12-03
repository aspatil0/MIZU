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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.IslandItem
import com.devinetech.mizu.data.IslandMood
import com.devinetech.mizu.data.IslandSky
import com.devinetech.mizu.data.IslandView
import com.devinetech.mizu.data.personalityLines
import com.devinetech.mizu.ui.characters.CharacterCanvas
import com.devinetech.mizu.ui.characters.Mood
import com.devinetech.mizu.ui.screens.SpeechBubble
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** What a buddy is doing. Picked at random; some need something that has grown. */
private enum class Pastime { WALK, SIT, SWIM, TREE, SANDCASTLE, FISH, GARDEN }

/** Places on the island surface where buddies like to be, as shares of the scene. */
private val WANDER = listOf(
    Offset(0.30f, 0.66f), Offset(0.45f, 0.60f), Offset(0.58f, 0.64f), Offset(0.40f, 0.74f),
    Offset(0.62f, 0.76f), Offset(0.26f, 0.58f), Offset(0.52f, 0.70f)
)
private val SHORE = listOf(Offset(0.20f, 0.82f), Offset(0.48f, 0.86f), Offset(0.72f, 0.84f))

private fun spotFor(activity: Pastime, random: Random): Offset = when (activity) {
    Pastime.WALK, Pastime.SANDCASTLE -> WANDER[random.nextInt(WANDER.size)]
    Pastime.SIT -> Offset(Spots.HUT.x + 0.10f, Spots.HUT.y + 0.02f)
    Pastime.SWIM -> SHORE[random.nextInt(SHORE.size)]
    Pastime.TREE -> Offset(Spots.TREE.x - 0.02f, Spots.TREE.y + 0.02f)
    Pastime.FISH -> Offset(Spots.PIER.x + 0.05f, Spots.PIER.y - 0.10f)
    Pastime.GARDEN -> Offset(Spots.GARDEN.x - 0.08f, Spots.GARDEN.y + 0.01f)
}

/**
 * The crew in the scene. Home buddies wander and pick things to do; scared ones huddle by the hut
 * and tremble; on a good night they dance round the bonfire; the buddy sailing home today waves
 * from the raft. Tap one to hear what it says.
 */
@Composable
fun IslandCrew(view: IslandView, sky: IslandSky, sceneW: Dp, sceneH: Dp, animate: Boolean = true) {
    var talking by remember { mutableStateOf<String?>(null) }
    val size = sceneW * 0.12f
    val night = sky == IslandSky.NIGHT
    val party = night && view.mood == IslandMood.THRIVING
    val scared = view.mood == IslandMood.SCARED
    val arriving = view.arrivingToday?.takeIf { view.mood == IslandMood.RETURNING }
    val onIsland = view.home.filter { it != arriving }

    onIsland.forEachIndexed { i, id ->
        val start = when {
            scared -> Offset(Spots.HUT.x - 0.06f + i * 0.045f, Spots.HUT.y + 0.06f + (i % 2) * 0.02f)
            party -> partySpot(i, onIsland.size)
            else -> WANDER[(i * 3) % WANDER.size]
        }
        Wanderer(
            id, i, start, size, sceneW, sceneH,
            mode = when {
                scared -> Behaviour.HUDDLE
                party -> Behaviour.DANCE
                view.mood == IslandMood.WAITING -> Behaviour.SLOW
                else -> Behaviour.PLAY
            },
            items = view.items, animate = animate,
            onTap = { talking = if (talking == id) null else id }
        )
    }
    if (arriving != null) {
        Wanderer(
            arriving, 99, Offset(Spots.RAFT.x, Spots.RAFT.y - 0.05f), size, sceneW, sceneH,
            mode = Behaviour.WAVE, items = view.items, animate = animate,
            onTap = { talking = if (talking == arriving) null else arriving }
        )
    }
    talking?.let { id ->
        val buddy = Buddies.byId(id)
        val line = remember(id) { personalityLines(id).random() }
        Box(Modifier.offset(sceneW * 0.06f, sceneH * 0.36f).widthIn(max = sceneW * 0.8f).clickable { talking = null }) {
            SpeechBubble("${buddy.name}: ${line.textEn}")
        }
    }
}

private enum class Behaviour { PLAY, SLOW, HUDDLE, DANCE, WAVE }

private fun partySpot(i: Int, count: Int): Offset {
    val a = 2 * PI * i / count.coerceAtLeast(1)
    return Offset(Spots.BONFIRE.x + 0.13f * kotlin.math.cos(a).toFloat(), Spots.BONFIRE.y + 0.05f * sin(a).toFloat())
}

@Composable
private fun Wanderer(
    id: String, index: Int, start: Offset, size: Dp, sceneW: Dp, sceneH: Dp,
    mode: Behaviour, items: List<IslandItem>, animate: Boolean, onTap: () -> Unit
) {
    val buddy = remember(id) { Buddies.byId(id) }
    val pos = remember(id, mode) { Animatable(start, Offset.VectorConverter) }
    var activity by remember(id, mode) { mutableStateOf(Pastime.WALK) }
    if (animate && (mode == Behaviour.PLAY || mode == Behaviour.SLOW)) {
        LaunchedEffect(id, mode) {
            val random = Random(id.hashCode() + index)
            val slow = if (mode == Behaviour.SLOW) 1.8f else 1f
            delay(random.nextLong(200, 1500))
            while (true) {
                val choices = buildList {
                    add(Pastime.WALK); add(Pastime.WALK); add(Pastime.SIT); add(Pastime.SWIM)
                    add(Pastime.TREE); add(Pastime.SANDCASTLE)
                    if (IslandItem.PIER in items) add(Pastime.FISH)
                    if (IslandItem.GARDEN in items) add(Pastime.GARDEN)
                }
                activity = choices[random.nextInt(choices.size)]
                pos.animateTo(spotFor(activity, random), tween((random.nextInt(2600, 4200) * slow).toInt(), easing = FastOutSlowInEasing))
                delay((random.nextLong(2500, 5000) * slow).toLong())
            }
        }
    }
    val clock = if (animate) rememberInfiniteTransition(label = "buddy") else null
    val wobble = clock?.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(if (mode == Behaviour.HUDDLE) 180 else 1100, easing = LinearEasing), RepeatMode.Reverse),
        label = "wobble"
    )
    Box(
        Modifier
            .offset(sceneW * pos.value.x - size / 2, sceneH * pos.value.y - size)
            .size(size)
            .graphicsLayer {
                val w = wobble?.value ?: 0.5f
                when (mode) {
                    Behaviour.HUDDLE -> rotationZ = (w - 0.5f) * 6f // trembling
                    Behaviour.DANCE -> translationY = -size.toPx() * 0.18f * w
                    Behaviour.WAVE -> rotationZ = (w - 0.5f) * 14f
                    else -> {
                        translationY = -size.toPx() * 0.05f * w
                        // Swimming: only the top half shows above the water.
                        if (activity == Pastime.SWIM && pos.value.y > 0.8f) alpha = 0.85f
                    }
                }
            }
            .semantics {
                contentDescription = buddy.name
                role = Role.Button
                onClick { onTap(); true }
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onTap)
    ) {
        CharacterCanvas(buddy, 1f, Modifier.size(size), mood = if (mode == Behaviour.HUDDLE) Mood.NORMAL else Mood.HAPPY)
    }
}

