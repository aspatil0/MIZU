package com.devinetech.mizu

import com.devinetech.mizu.data.INTRO_GLASS_ML
import com.devinetech.mizu.data.INTRO_GOAL_ML
import com.devinetech.mizu.data.IntroFacts
import com.devinetech.mizu.data.IntroPage
import com.devinetech.mizu.data.introDemoPoints
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The intro: what it's allowed to say, and that its demo shows real numbers. */
class IntroTest {

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    /** The intro's English strings, by name, with the format placeholders taken out. */
    private val strings: Map<String, String> by lazy {
        val xml = File(root, "app/src/main/res/values/strings_intro.xml").readText()
        Regex("""<string name="(\w+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL).findAll(xml)
            .associate { it.groupValues[1] to it.groupValues[2].replace(Regex("""%\d\$[ds]"""), "") }
    }

    @Test
    fun `there are four pages, the same number as the guide's pager`() {
        assertEquals(4, IntroPage.entries.size)
    }

    @Test
    fun `the intro never mentions calories, weight, trials, prices, users or cures`() {
        // It comes before we know the user's age, and never makes a health claim or shows made-up numbers.
        val banned = listOf("calorie", "kcal", "weight", "lose", "trial", "₹", "$", "price", "cure", "disease", "prevent", "treat", "detox", "review", "users")
        strings.forEach { (name, text) ->
            banned.forEach { word -> assertFalse("$name says \"$word\"", word in text.lowercase()) }
        }
    }

    @Test
    fun `every body fact names its source, and the footnote says it isn't medical advice`() {
        assertEquals(4, IntroFacts.all.size)
        assertTrue("not medical advice" in strings.getValue("intro_footnote"))
        // Each fact's resource has a source next to it (same order as in IntroFacts).
        listOf("kidneys", "brain", "temp", "food").forEach { key ->
            assertTrue(key, strings.getValue("intro_fact_$key").isNotBlank())
            assertTrue(key, strings.getValue("intro_src_$key").isNotBlank())
        }
        IntroFacts.all.forEach { f ->
            if (f.spotX != null) assertTrue(f.spotX in 0f..1f && f.spotY!! in 0f..1f)
        }
    }

    @Test
    fun `the demo fills to the goal in whole glasses and shows the points a real day would earn`() {
        assertEquals(0, INTRO_GOAL_ML % INTRO_GLASS_ML)
        // 8 drinks (80) doubled for reaching the goal.
        assertEquals(160, introDemoPoints())
    }
}
