package com.devinetech.mizu.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.ISLAND_STAGE_AT
import com.devinetech.mizu.data.IslandItem
import com.devinetech.mizu.data.IslandMood
import com.devinetech.mizu.data.IslandSky
import com.devinetech.mizu.data.IslandSpots
import com.devinetech.mizu.data.IslandStory
import com.devinetech.mizu.data.IslandView
import com.devinetech.mizu.data.StoryIds
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.filled
import com.devinetech.mizu.data.islandGrowth
import com.devinetech.mizu.data.islandName
import com.devinetech.mizu.data.islandSkyAt
import com.devinetech.mizu.data.islandStage
import com.devinetech.mizu.data.islandStageFor
import com.devinetech.mizu.data.islandStateFor
import com.devinetech.mizu.data.newIslandItems
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuShapes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

class IslandActions(
    val onCrewSaved: (List<String>) -> Unit = {},
    val onGrowthSeen: (Int) -> Unit = {},
    val onStorySeen: (String) -> Unit = {}
)

/** The island and the time it's shown at, worked out again when the data changes or the app comes back. */
@Composable
fun rememberIsland(data: AppData): Pair<IslandView, IslandSky> {
    val screen by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return remember(data, screen) {
        val now = ZonedDateTime.now()
        islandStateFor(data, now) to islandSkyAt(now)
    }
}

private const val MAX_ZOOM = 1.8f

/**
 * The Island tab, edge to edge: the painted island behind the status bar, its name floating at
 * the top, and small chips at the bottom ([bottom] keeps them above the nav bar). Pinch to zoom
 * (up to 1.8×) and drag to look around; double-tap to go back.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IslandScreen(
    data: AppData,
    actions: IslandActions,
    island: Pair<IslandView, IslandSky> = rememberIsland(data),
    bottom: PaddingValues = PaddingValues(0.dp),
    animate: Boolean = true
) {
    val (view, sky) = island
    val stories = rememberIslandStories()
    var story by remember { mutableStateOf<IslandStory?>(null) }
    var picking by remember { mutableStateOf(false) }
    val name = data.profile?.name?.trim()?.split(' ')?.firstOrNull().orEmpty()
    fun open(id: String, buddy: String = "") {
        story = stories.stories.firstOrNull { it.id == id }?.filled(name, buddy)
    }

    // Something grew: the old stage fades into the new one with sparkles, and a chip offers its story.
    val stage = data.islandStage()
    val grown = remember(data.island.grownSeen, data.bestStreak()) { data.newIslandItems() }
    var celebrating by remember { mutableStateOf<IslandItem?>(null) }
    var shownStage by remember { mutableStateOf(stage) }
    if (grown.isNotEmpty()) {
        LaunchedEffect(grown) {
            val item = grown.last()
            celebrating = item
            if (item.bestStreak in ISLAND_STAGE_AT) {
                shownStage = islandStageFor(item.bestStreak - 1)
                delay(700)
            }
            shownStage = stage
            actions.onGrowthSeen(data.islandGrowth())
        }
    } else if (celebrating == null) {
        shownStage = stage
    }
    val returnStory = view.arrivingToday?.takeIf { view.mood == IslandMood.RETURNING }?.let { id ->
        (if (view.away.isEmpty()) StoryIds.RETURN_ALL else StoryIds.RETURN_FIRST) to Buddies.byId(id).name
    }

    val dry = view.mood == IslandMood.DEPARTED
    // Below the painting, the same sea colour as its bottom edge, tinted for the time of day like the
    // painting itself, so there's no seam.
    val sea = if (dry) SceneColours.SeaDry else SceneColours.SeaWet
    val behind = when (sky) {
        IslandSky.NIGHT -> lerp(sea, Color(0xFF0B1638), 0.46f)
        IslandSky.EVENING -> lerp(sea, Color(0xFFFF8A3D), 0.15f)
        IslandSky.MORNING -> lerp(sea, Color(0xFFFF9A8A), 0.08f)
        IslandSky.DAY -> sea
    }
    Box(Modifier.fillMaxSize().background(behind)) {
        ZoomPan {
            IslandScene(
                view, sky, shownStage, Modifier.fillMaxWidth(), animate = animate,
                celebrating = celebrating != null,
                onBottle = { open(StoryIds.BOTTLE) }
            ) { w, h -> IslandCrew(view, sky, shownStage, w, h, animate = animate) }
        }

        // The island's name, floating at the top.
        Text(
            data.islandName().text(),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp).semantics { heading() },
            style = TextStyle(
                color = Color.White, fontSize = 30.sp, fontFamily = HeadingFont, fontWeight = FontWeight.Bold,
                shadow = Shadow(Color(0x99102030), Offset(0f, 3f), 10f)
            )
        )

        // Small chips at the bottom, above the nav bar.
        FlowRow(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            celebrating?.let { item ->
                val label = stringResource(itemName(item)).replaceFirstChar { it.uppercase() }
                Chip(stringResource(R.string.island_grew, label) + " · " + stringResource(R.string.island_read_story), strong = true) {
                    open(StoryIds.grow(item))
                }
            }
            Chip(statusText(view), live = true)
            if (view.away.isNotEmpty() && view.mood != IslandMood.DEPARTED) {
                Chip(stringResource(R.string.island_still_away, view.away.size))
            }
            returnStory?.let { (id, buddy) -> Chip(stringResource(R.string.island_read_story), strong = true) { open(id, buddy) } }
            if (dry) Chip(stringResource(R.string.island_read_message), strong = true) { open(StoryIds.BOTTLE) }
            Chip(stringResource(R.string.island_choose_crew), strong = true) { picking = true }
            Chip(nextGrowthText(data))
        }
    }
    story?.let { StorySheet(it) { story = null } }
    if (picking) CrewPickerSheet(data, onSave = { actions.onCrewSaved(it); picking = false }, onDismiss = { picking = false })
}

/** Pinch to zoom (1× to 1.8×) and drag within bounds; double-tap to go back to the whole island. */
@Composable
private fun ZoomPan(content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val zoom = remember { Animatable(1f) }
    val pan = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, move, gesture, _ ->
                    scope.launch {
                        val z = (zoom.value * gesture).coerceIn(1f, MAX_ZOOM)
                        zoom.snapTo(z)
                        val maxX = (z - 1f) * size.width / 2f
                        val maxY = (z - 1f) * size.height / 2f
                        val next = pan.value + move
                        pan.snapTo(Offset(next.x.coerceIn(-maxX, maxX), next.y.coerceIn(-maxY, maxY)))
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    scope.launch { launch { zoom.animateTo(1f) }; pan.animateTo(Offset.Zero) }
                })
            }
            .graphicsLayer {
                scaleX = zoom.value
                scaleY = zoom.value
                translationX = pan.value.x
                translationY = pan.value.y
            }
    ) { content() }
}

@Composable
private fun Chip(text: String, strong: Boolean = false, live: Boolean = false, onClick: (() -> Unit)? = null) {
    val modifier = Modifier
        .heightIn(min = if (onClick != null) 44.dp else 36.dp)
        .then(if (live) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)
    val colour = if (strong) Color(0xF2FFFFFF) else Color(0xCCFFFFFF)
    val content: @Composable () -> Unit = {
        Box(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
            Text(
                text, color = if (strong) Color(0xFF0E5AA8) else Color(0xFF1B2B44), fontSize = 14.sp,
                fontWeight = if (strong) FontWeight.Bold else FontWeight.SemiBold, lineHeight = 18.sp
            )
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = MizuShapes.Pill, color = colour, content = content)
    } else {
        Surface(modifier = modifier, shape = MizuShapes.Pill, color = colour, content = content)
    }
}

@Composable
internal fun statusText(view: IslandView): String = when (view.mood) {
    IslandMood.THRIVING -> stringResource(R.string.island_thriving)
    IslandMood.WAITING -> stringResource(if (view.waterLevel < 1f) R.string.island_waiting_evening else R.string.island_waiting)
    IslandMood.SCARED -> stringResource(R.string.island_scared)
    IslandMood.DEPARTED -> stringResource(R.string.island_departed)
    IslandMood.RETURNING -> view.arrivingToday?.let { stringResource(R.string.island_returning_buddy, Buddies.byId(it).name) }
        ?: stringResource(R.string.island_returning)
}

/** What grows next (the headline of the next level), or that everything has. */
@Composable
private fun nextGrowthText(data: AppData): String {
    val best = data.bestStreak()
    val nextAt = IslandItem.entries.map { it.bestStreak }.distinct().firstOrNull { it > best }
        ?: return stringResource(R.string.island_all_grown)
    val headline = IslandItem.entries.last { it.bestStreak == nextAt }
    return stringResource(R.string.island_next, stringResource(itemName(headline)), nextAt)
}

internal fun itemName(item: IslandItem): Int = when (item) {
    IslandItem.HUT -> R.string.island_item_hut
    IslandItem.COCONUT_TREE -> R.string.island_item_tree
    IslandItem.SECOND_TREE -> R.string.island_item_second_tree
    IslandItem.PIER -> R.string.island_item_pier
    IslandItem.GARDEN -> R.string.island_item_garden
    IslandItem.SECOND_HUT -> R.string.island_item_second_hut
    IslandItem.LIGHTHOUSE -> R.string.island_item_lighthouse
    IslandItem.WATERFALL -> R.string.island_item_waterfall
    IslandItem.RAINBOW -> R.string.island_item_rainbow
}

/** A still picture of the island for Home: the current stage, wet or dry, cropped to [modifier]. */
@Composable
fun IslandPicture(view: IslandView, stage: Int, modifier: Modifier) {
    Box(modifier) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(IslandSpots.wetArt(stage)), null, Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop, alignment = androidx.compose.ui.BiasAlignment(0f, -0.05f)
        )
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(IslandSpots.dryArt(stage)), null,
            Modifier.fillMaxSize().graphicsLayer { alpha = 1f - view.waterLevel },
            contentScale = androidx.compose.ui.layout.ContentScale.Crop, alignment = androidx.compose.ui.BiasAlignment(0f, -0.05f)
        )
    }
}
