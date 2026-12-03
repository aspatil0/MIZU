package com.devinetech.mizu.ui.island

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.devinetech.mizu.R
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.IslandItem
import com.devinetech.mizu.data.IslandMood
import com.devinetech.mizu.data.IslandSky
import com.devinetech.mizu.data.IslandStory
import com.devinetech.mizu.data.IslandView
import com.devinetech.mizu.data.StoryIds
import com.devinetech.mizu.data.bestStreak
import com.devinetech.mizu.data.filled
import com.devinetech.mizu.data.islandGrowth
import com.devinetech.mizu.data.islandName
import com.devinetech.mizu.data.islandSkyAt
import com.devinetech.mizu.data.islandStateFor
import com.devinetech.mizu.data.newIslandItems
import com.devinetech.mizu.ui.components.GlassSurface
import com.devinetech.mizu.ui.components.MizuCard
import com.devinetech.mizu.ui.components.ScreenHeader
import com.devinetech.mizu.ui.components.text
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuShapes
import com.devinetech.mizu.ui.theme.Space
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

/** The Island tab: the island itself, what's going on, and what grows next. */
@Composable
fun IslandScreen(data: AppData, actions: IslandActions, island: Pair<IslandView, IslandSky> = rememberIsland(data)) {
    val (view, sky) = island
    val stories = rememberIslandStories()
    var story by remember { mutableStateOf<IslandStory?>(null) }
    var picking by remember { mutableStateOf(false) }
    val name = data.profile?.name?.trim()?.split(' ')?.firstOrNull().orEmpty()
    fun open(id: String, buddy: String = "") {
        story = stories.stories.firstOrNull { it.id == id }?.filled(name, buddy)
    }

    // Something grew: a toast, the new thing popping in, and its story. Each level plays once.
    val grown = remember(data.island.grownSeen, data.bestStreak()) { data.newIslandItems() }
    var celebrating by remember { mutableStateOf<IslandItem?>(null) }
    if (grown.isNotEmpty()) {
        LaunchedEffect(grown) {
            celebrating = grown.last()
            actions.onGrowthSeen(data.islandGrowth())
        }
    }
    // The crew coming home: the first buddy's story, or the last one's when everyone is back.
    val returnStory = view.arrivingToday?.takeIf { view.mood == IslandMood.RETURNING }?.let { id ->
        (if (view.away.isEmpty()) StoryIds.RETURN_ALL else StoryIds.RETURN_FIRST) to Buddies.byId(id).name
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.screen),
        verticalArrangement = Arrangement.spacedBy(Space.l)
    ) {
        ScreenHeader(data.islandName().text())
        celebrating?.let { item ->
            val label = stringResource(itemName(item)).replaceFirstChar { it.uppercase() }
            GlassSurface(color = MizuColors.AmberSoft, onClick = { open(StoryIds.grow(item)) }) {
                Column(Modifier.fillMaxWidth().padding(Space.m).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                    Text(stringResource(R.string.island_grew, label), color = MizuColors.AmberText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.island_read_story) + " ›", color = MizuColors.Link, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        GlassSurface(shape = MizuShapes.Card) {
            IslandScene(
                view, sky, Modifier.fillMaxWidth().aspectRatio(0.82f),
                popping = setOfNotNull(celebrating),
                onBottle = { open(StoryIds.BOTTLE) }
            ) { w, h -> IslandCrew(view, sky, w, h) }
        }
        MizuCard {
            Text(
                statusText(view), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MizuColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp
            )
            if (view.away.isNotEmpty() && view.mood != IslandMood.DEPARTED) {
                Text(
                    stringResource(R.string.island_still_away, view.away.size),
                    color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                OutlinedButton(onClick = { picking = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.island_choose_crew), color = MizuColors.Link)
                }
                returnStory?.let { (id, buddy) ->
                    OutlinedButton(onClick = { open(id, buddy) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.island_read_story), color = MizuColors.Link)
                    }
                }
                if (view.mood == IslandMood.DEPARTED) {
                    OutlinedButton(onClick = { open(StoryIds.BOTTLE) }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.island_read_message), color = MizuColors.Link)
                    }
                }
            }
        }
        MizuCard {
            Text(nextGrowthText(data), color = MizuColors.Muted, fontSize = 14.sp, lineHeight = 19.sp)
        }
    }
    story?.let { StorySheet(it) { story = null } }
    if (picking) CrewPickerSheet(data, onSave = { actions.onCrewSaved(it); picking = false }, onDismiss = { picking = false })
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

/** What grows next, or that everything has. */
@Composable
private fun nextGrowthText(data: AppData): String {
    val best = data.bestStreak()
    val next = IslandItem.entries.firstOrNull { it.bestStreak > best } ?: return stringResource(R.string.island_all_grown)
    return stringResource(R.string.island_next, stringResource(itemName(next)), next.bestStreak)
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
}
