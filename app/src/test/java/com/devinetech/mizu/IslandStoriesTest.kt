package com.devinetech.mizu

import com.devinetech.mizu.data.Buddies
import com.devinetech.mizu.data.IslandItem
import com.devinetech.mizu.data.StoryIds
import com.devinetech.mizu.data.filled
import com.devinetech.mizu.data.parseIslandStories
import com.devinetech.mizu.data.personalityLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The island's words: the story file, the buddies' lines, and the tone. */
class IslandStoriesTest {

    private val main = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }
        .let { File(it, "app/src/main") }

    private val book = parseIslandStories(File(main, "assets/story/island_en.json").readText())

    /** Never anything morbid: buddies sail away and always come back. */
    private val forbidden = Regex("\\b(grave|graves|rip|r\\.i\\.p|skull|skulls|death|dead|die|dies|dying|died|funeral|ghostly)\\b", RegexOption.IGNORE_CASE)

    @Test
    fun `every story the island needs is in the file`() {
        val ids = book.stories.map { it.id }.toSet()
        val needed = listOf(StoryIds.BOTTLE, StoryIds.RETURN_FIRST, StoryIds.RETURN_ALL) +
            // One story per growth level, about its headline (the level's last item).
            IslandItem.entries.filter { it.bestStreak > 0 }.groupBy { it.bestStreak }.map { StoryIds.grow(it.value.last()) }
        assertTrue("missing: ${needed - ids}", ids.containsAll(needed))
        assertEquals("each id once", book.stories.size, ids.size)
    }

    @Test
    fun `stories fill in the name and the buddy`() {
        val bottle = book.stories.first { it.id == StoryIds.BOTTLE }.filled("Asha")
        assertTrue(bottle.text.contains("Asha"))
        assertFalse(bottle.text.contains("{name}"))
        assertTrue(book.stories.first { it.id == StoryIds.RETURN_FIRST }.filled("Asha", "Pipko").text.contains("Pipko"))
    }

    @Test
    fun `a broken story file gives an empty book, not a crash`() {
        assertTrue(parseIslandStories("{ not json").stories.isEmpty())
    }

    @Test
    fun `every buddy has three things to say`() {
        Buddies.all.forEach { b ->
            val lines = personalityLines(b.id)
            assertEquals(b.id, 3, lines.size)
            assertTrue(b.id, lines.all { it.textEn.isNotBlank() })
        }
    }

    @Test
    fun `the island never talks about death, graves or skulls`() {
        val words = book.stories.flatMap { listOf(it.title, it.text) } +
            Buddies.all.flatMap { b -> personalityLines(b.id).map { it.textEn } }
        words.forEach { assertFalse("morbid wording: $it", forbidden.containsMatchIn(it)) }
        // The island's strings, in every language file.
        listOf("values", "values-hi", "values-mr").forEach { folder ->
            val xml = File(main, "res/$folder/strings.xml").readText()
            Regex("<string name=\"island_[a-z0-9_]+\">(.*?)</string>").findAll(xml).forEach { m ->
                assertFalse("morbid wording in $folder: ${m.value}", forbidden.containsMatchIn(m.groupValues[1]))
            }
        }
    }
}
