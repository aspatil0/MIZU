package com.devinetech.mizu.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * The island's story moments: the message in the bottle, the crew coming home, and each thing
 * that grows. The texts live in app/src/main/assets/story/island_en.json so a writer can edit them
 * without touching code. {name} is the user's first name and {buddy} the buddy in the story.
 */

@Serializable
data class IslandStory(val id: String, val title: String, val text: String, val draft: Boolean = true)

@Serializable
data class IslandStoryBook(val version: Int = 1, val stories: List<IslandStory> = emptyList())

private val StoryJson = Json { ignoreUnknownKeys = true }

/** Reads the story file. A broken file gives an empty book: the island still works without stories. */
fun parseIslandStories(json: String): IslandStoryBook =
    runCatching { StoryJson.decodeFromString(IslandStoryBook.serializer(), json) }.getOrDefault(IslandStoryBook())

object StoryIds {
    const val BOTTLE = "bottle"
    const val RETURN_FIRST = "return_first"
    const val RETURN_ALL = "return_all"

    /** The story for something that grew. */
    fun grow(item: IslandItem) = "grow_" + item.name.lowercase()
}

/** A story with {name} and {buddy} filled in. */
fun IslandStory.filled(name: String, buddy: String = ""): IslandStory =
    copy(title = title.replace("{name}", name).replace("{buddy}", buddy), text = text.replace("{name}", name).replace("{buddy}", buddy))
