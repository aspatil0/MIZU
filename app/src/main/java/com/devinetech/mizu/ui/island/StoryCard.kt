package com.devinetech.mizu.ui.island

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.devinetech.mizu.R
import com.devinetech.mizu.data.IslandStory
import com.devinetech.mizu.data.IslandStoryBook
import com.devinetech.mizu.data.parseIslandStories
import com.devinetech.mizu.ui.theme.HeadingFont
import com.devinetech.mizu.ui.theme.MizuColors

/** The island's stories, read once from assets/story/island_en.json. */
@Composable
fun rememberIslandStories(): IslandStoryBook {
    val context = LocalContext.current
    return remember {
        runCatching { context.assets.open("story/island_en.json").bufferedReader().use { it.readText() } }
            .map(::parseIslandStories).getOrDefault(IslandStoryBook())
    }
}

/** A story moment, like a page from a little book. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorySheet(story: IslandStory, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MizuColors.AmberSoft
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) { StoryPage(story, onDismiss) }
    }
}

@Composable
fun StoryPage(story: IslandStory, onClose: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("~ ✦ ~", color = MizuColors.AmberText, fontSize = 16.sp)
        Text(
            story.title, modifier = Modifier.semantics { heading() }, color = MizuColors.Text, fontSize = 24.sp,
            fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
        )
        Text(story.text, color = MizuColors.Text, fontSize = 17.sp, lineHeight = 27.sp, textAlign = TextAlign.Center)
        TextButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.island_story_close), color = MizuColors.Link, fontWeight = FontWeight.Bold)
        }
    }
}
