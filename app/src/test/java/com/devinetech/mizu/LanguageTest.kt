package com.devinetech.mizu

import com.devinetech.mizu.data.AppLanguage
import com.devinetech.mizu.data.appLanguageFor
import com.devinetech.mizu.data.latinDigits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

/** The app's language setting, and its translations. */
class LanguageTest {

    private val res = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }
        .let { File(it, "app/src/main/res") }

    /** All the folder's string files: strings.xml, and others such as strings_focus.xml. */
    private fun allStrings(folder: String) =
        File(res, folder).listFiles { f -> f.name.startsWith("strings") && f.name.endsWith(".xml") }!!
            .sortedBy { it.name }.joinToString("
") { it.readText() }

    private fun names(folder: String) =
        Regex("<(?:string|plurals) name=\"([a-z0-9_]+)\"").findAll(allStrings(folder)).map { it.groupValues[1] }.toList()

    @Test
    fun `Android's language tags become a choice`() {
        assertEquals(AppLanguage.SYSTEM, appLanguageFor(""))
        assertEquals(AppLanguage.HINDI, appLanguageFor("hi"))
        assertEquals(AppLanguage.HINDI, appLanguageFor("hi-IN"))
        assertEquals(AppLanguage.MARATHI, appLanguageFor("mr-IN,en"))
        assertEquals(AppLanguage.MARATHI, appLanguageFor(AppLanguage.MARATHI.tag))
        assertEquals(AppLanguage.ENGLISH, appLanguageFor("en-GB"))
        assertEquals("not offered, so it follows the phone", AppLanguage.SYSTEM, appLanguageFor("fr"))
    }

    @Test
    fun `Marathi numbers use 0 to 9`() {
        val phone = latinDigits(Locale.forLanguageTag("mr-IN"))!!
        assertEquals("mr-IN-u-nu-latn", phone.toLanguageTag())
        assertEquals("1,234 · 40%", String.format(phone, "%,d · %d%%", 1234, 40))
        assertNull("already chosen in the app", latinDigits(Locale.forLanguageTag(AppLanguage.MARATHI.tag)))
        assertNull(latinDigits(Locale.forLanguageTag("hi-IN")))
        assertNull(latinDigits(Locale.ENGLISH))
    }

    @Test
    fun `every translation has an English original, and is marked for review`() {
        val english = names("values").toSet()
        listOf("values-hi", "values-mr").forEach { folder ->
            val text = allStrings(folder)
            val translated = names(folder)
            assertTrue(folder, translated.isNotEmpty())
            assertTrue("$folder has strings English doesn't: ${translated - english}", english.containsAll(translated))
            assertEquals("$folder: every string needs <!-- REVIEW -->", translated.size, Regex("<!-- REVIEW -->").findAll(text).count())
            assertEquals(folder, translated.size, translated.toSet().size)
        }
    }

    @Test
    fun `Android's language list matches the choices`() {
        val config = File(res, "xml/locales_config.xml").readText()
        AppLanguage.entries.filter { it.tag.isNotEmpty() }.forEach {
            assertTrue(it.tag, "\"${it.tag.substringBefore('-')}\"" in config)
        }
    }
}
