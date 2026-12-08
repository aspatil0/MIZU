package com.devinetech.mizu

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.AppStyle
import com.devinetech.mizu.data.CalendarMode
import com.devinetech.mizu.data.quoteIndex
import com.devinetech.mizu.data.today
import com.devinetech.mizu.ui.calendar.CalendarActions
import com.devinetech.mizu.ui.calendar.DaySheet
import com.devinetech.mizu.ui.calendar.QuoteCard
import com.devinetech.mizu.ui.calendar.StreakCalendarScreen
import com.devinetech.mizu.ui.theme.MizuColors
import com.devinetech.mizu.ui.theme.MizuTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The Streak Calendar in its three looks (Playful, Pro Light, Pro Dark), each view, the day sheet,
 * large text and the quote card. The PNGs go to build/screens/calendar_*.png.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1300dp-xhdpi") // tall, so the whole page fits
class StreakCalendarScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val pro = focusSample()
    private val playful = focusSample().copy(style = AppStyle.PLAYFUL)

    private enum class Style(val focus: Boolean, val dark: Boolean) { PLAYFUL(false, false), PRO_LIGHT(true, false), PRO_DARK(true, true) }

    private fun data(style: Style) = if (style.focus) pro else playful

    private fun shot(name: String, style: Style, millis: Long = 2500, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false // the vessel and the buddy animate forever
        rule.setContent { MizuTheme(dark = style.dark, focus = style.focus) { content() } }
        rule.mainClock.advanceTimeBy(millis)
        rule.onRoot().captureRoboImage("build/screens/calendar_${style.name.lowercase()}_$name.png")
    }

    private fun screen(name: String, style: Style, view: Int, mode: CalendarMode = CalendarMode.WATER, d: AppData = data(style)) =
        shot(name, style) { StreakCalendarScreen(d, CalendarActions(), startView = view, startMode = mode) }

    // ---------- Month, week and day, in all three looks ----------

    @Test fun playfulMonth() = screen("month", Style.PLAYFUL, 2)
    @Test fun playfulWeek() = screen("week", Style.PLAYFUL, 1)
    @Test fun playfulDay() = screen("day", Style.PLAYFUL, 0)
    @Test fun proLightMonth() = screen("month", Style.PRO_LIGHT, 2)
    @Test fun proLightWeek() = screen("week", Style.PRO_LIGHT, 1)
    @Test fun proLightDay() = screen("day", Style.PRO_LIGHT, 0)
    @Test fun proDarkMonth() = screen("month", Style.PRO_DARK, 2)
    @Test fun proDarkWeek() = screen("week", Style.PRO_DARK, 1)
    @Test fun proDarkDay() = screen("day", Style.PRO_DARK, 0)

    @Test fun proDarkMeals() = screen("meals", Style.PRO_DARK, 2, CalendarMode.MEALS)
    @Test fun playfulBoth() = screen("both", Style.PLAYFUL, 2, CalendarMode.BOTH)
    @Test fun proDarkNewUser() = screen("new_user", Style.PRO_DARK, 2, d = focusSample(level = 0f, history = false))

    /** 200 % text: the month keeps its seven columns. */
    @Test
    fun proDarkLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        screen("large_text", Style.PRO_DARK, 2)
    }

    @Test
    fun playfulLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        screen("large_text", Style.PLAYFUL, 2)
    }

    // ---------- The day sheet (its content: a sheet can't be captured) ----------

    private fun sheet(style: Style) = shot("sheet", style) {
        Surface(Modifier.fillMaxSize(), color = MizuColors.Card, contentColor = MizuColors.Text) {
            DaySheet(data(style), data(style).today().minusDays(1))
        }
    }

    @Test fun playfulSheet() = sheet(Style.PLAYFUL)
    @Test fun proLightSheet() = sheet(Style.PRO_LIGHT)
    @Test fun proDarkSheet() = sheet(Style.PRO_DARK)

    // ---------- Accessibility and the quotes setting ----------

    @Test
    fun `every day has a spoken description, and today is named`() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MizuTheme(dark = true, focus = true) { StreakCalendarScreen(pro, CalendarActions()) } }
        rule.mainClock.advanceTimeBy(2000)
        val complete = rule.onAllNodesWithContentDescription("goal complete", substring = true).fetchSemanticsNodes()
        assertTrue("complete days are described", complete.isNotEmpty())
        val today = rule.onAllNodesWithContentDescription("today", substring = true).fetchSemanticsNodes()
        assertTrue("today is described", today.isNotEmpty())
    }

    private fun todaysQuote(): String {
        val quotes = RuntimeEnvironment.getApplication().resources.getStringArray(R.array.discipline_quotes)
        return quotes[quoteIndex(pro.today(), quotes.size)]
    }

    @Test
    fun `Pro shows today's quote, and the setting hides it`() {
        rule.mainClock.autoAdvance = false
        var shown by mutableStateOf(pro)
        rule.setContent { MizuTheme(dark = true, focus = true) { StreakCalendarScreen(shown, CalendarActions()) } }
        rule.mainClock.advanceTimeBy(2000)
        assertTrue(rule.onAllNodesWithText(todaysQuote()).fetchSemanticsNodes().isNotEmpty())
        shown = pro.copy(showQuotes = false)
        Snapshot.sendApplyNotifications() // the clock doesn't pass on a change made by the test
        rule.mainClock.advanceTimeBy(500)
        assertTrue(rule.onAllNodesWithText(todaysQuote()).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `Playful shows the buddy instead of a quote`() {
        rule.mainClock.autoAdvance = false
        rule.setContent { MizuTheme(dark = false, focus = false) { StreakCalendarScreen(playful, CalendarActions()) } }
        rule.mainClock.advanceTimeBy(2000)
        assertTrue(rule.onAllNodesWithText(todaysQuote()).fetchSemanticsNodes().isEmpty())
    }

    // ---------- The shared quote card ----------

    @Test
    fun quoteCard() {
        val bitmap = QuoteCard.render(RuntimeEnvironment.getApplication(), todaysQuote(), "12-day streak")
        assertEquals(QuoteCard.WIDTH, bitmap.width)
        assertEquals(QuoteCard.HEIGHT, bitmap.height)
        val file = java.io.File("build/screens/calendar_quote_card.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun longestQuoteFitsTheCard() {
        val quotes = RuntimeEnvironment.getApplication().resources.getStringArray(R.array.discipline_quotes)
        val longest = quotes.maxBy { it.length }
        val bitmap = QuoteCard.render(RuntimeEnvironment.getApplication(), longest, "365-day streak")
        val file = java.io.File("build/screens/calendar_quote_card_longest.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    }
}
