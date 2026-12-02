package com.devinetech.mizu

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.res.vectorResource
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.AppData
import com.devinetech.mizu.data.Container
import com.devinetech.mizu.data.DRINKS
import com.devinetech.mizu.data.SUGAR_NOTE
import com.devinetech.mizu.data.USDA_DRINKS
import com.devinetech.mizu.data.WaterCheck
import com.devinetech.mizu.data.WaterEntry
import com.devinetech.mizu.data.WaterLimits
import com.devinetech.mizu.data.addLabel
import com.devinetech.mizu.data.drinkById
import com.devinetech.mizu.data.drunkMl
import com.devinetech.mizu.data.hydrationMl
import com.devinetech.mizu.data.isAllWater
import com.devinetech.mizu.data.isDone
import com.devinetech.mizu.data.logWater
import com.devinetech.mizu.data.todayKey
import com.devinetech.mizu.data.todayLog
import com.devinetech.mizu.data.tryLogWater
import com.devinetech.mizu.data.undoLabel
import com.devinetech.mizu.data.undoWater
import com.devinetech.mizu.data.waterIn
import com.devinetech.mizu.data.waterShare
import com.devinetech.mizu.data.waterText
import com.devinetech.mizu.data.withToday
import com.devinetech.mizu.ui.components.icon
import com.devinetech.mizu.ui.components.withLiquid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** How much water each drink counts for. */
@RunWith(RobolectricTestRunner::class)
class DrinksTest {

    private val t0 = 1_800_000_000_000L
    private val minute = 60_000L
    private val fresh = AppData(profile = sampleProfile).withToday()
    private val tea = drinkById("tea")

    private fun AppData.log() = todayLog()!!

    @Test
    fun `each drink counts only its water`() {
        val in250 = DRINKS.associate { it.id to it.waterIn(250) }
        assertEquals(
            mapOf(
                "water" to 250, "coconut" to 240, "tea" to 225, "milk" to 228, "juice" to 233, "coffee" to 225,
                "cutting_chai" to 220, "kulhad_chai" to 223, "filter_coffee" to 220, "nimbu_pani" to 230,
                "chaas" to 233, "sweet_lassi" to 200, "sugarcane" to 208, "jaljeera" to 243,
                "kokum_sharbat" to 225, "sol_kadhi" to 218, "aam_panna" to 220
            ),
            in250
        )
    }

    @Test
    fun `bigger servings count in proportion`() {
        assertEquals(listOf(90, 135, 180, 270), tea.servings.map { tea.waterIn(it.ml) })
        assertEquals(listOf(250, 500, 750, 1000), DRINKS.first().servings.map { DRINKS.first().waterIn(it.ml) })
        assertEquals(1820, drinkById("milk").waterIn(2000))
        assertEquals(9, tea.waterIn(10))
    }

    /** Compares each percentage with USDA's grams of water per 100 g and grams per cup. */
    @Test
    fun `the percentages are by volume and match the food data`() {
        val cupMl = 236.588
        // Survey foods give grams per fl oz: 31 g per fl oz is 248 g per cup.
        mapOf(
            "milk" to (88.13 to 244.0), "juice" to (88.30 to 248.0), "coconut" to (94.99 to 240.0),
            "sugarcane" to (79.6 to 248.0), "chaas" to (89.8 to 244.0), "nimbu_pani" to (87.9 to 248.0)
        )
            .forEach { (id, food) ->
                val (waterPer100g, gramsPerCup) = food
                assertEquals(id, waterPer100g * gramsPerCup / cupMl, drinkById(id).waterPercent.toDouble(), 0.51)
            }
    }

    @Test
    fun `saved ids never change, and water stays first`() {
        assertEquals(listOf("water", "coconut", "tea", "milk", "juice", "coffee"), DRINKS.map { it.id }.take(6))
        assertEquals(DRINKS.size, DRINKS.map { it.id }.toSet().size)
        assertEquals("an unknown drink is treated as water", "water", drinkById("lemonade").id)
    }

    @Test
    fun `every drink has four different sizes, smallest first`() {
        DRINKS.forEach { drink ->
            val sizes = drink.servings.map { it.ml }
            assertEquals(drink.id, 4, sizes.size)
            assertEquals(drink.id, sizes.distinct().sorted(), sizes)
            assertEquals(drink.id, 4, drink.servings.map { it.label }.distinct().size)
            assertEquals(drink.id, 4, drink.servings.map { it.container }.distinct().size)
            assertTrue(drink.id, drink.waterPercent in 1..100)
        }
        assertEquals(listOf("Cutting chai", "Cup", "Big cup", "Mug"), tea.servings.map { it.label })
    }

    @Test
    fun `estimates say so, and only data-based drinks are named as USDA`() {
        val usda = setOf("milk", "juice", "coconut", "chaas", "nimbu_pani", "sugarcane")
        assertEquals("Milk, juice, coconut water, chaas, nimbu pani and sugarcane juice", USDA_DRINKS)
        DRINKS.filter { it.id !in usda && !it.isAllWater && it.id != "tea" && it.id != "coffee" }
            .forEach { assertTrue(it.id, "estimate" in it.detail.lowercase()) }
        DRINKS.forEach { assertTrue(it.id, it.detail.endsWith(".")) }
    }

    @Test
    fun `sweet drinks get a kind note, and the others don't`() {
        assertEquals(
            setOf("juice", "nimbu_pani", "sweet_lassi", "sugarcane", "kokum_sharbat", "aam_panna"),
            DRINKS.filter { it.sweet }.map { it.id }.toSet()
        )
        assertEquals("Sweet drink 🍬. Water is still Mizu's favourite.", SUGAR_NOTE.en())
        listOf("bad", "avoid", "unhealthy", "should", "don't").forEach { assertFalse(it, it in SUGAR_NOTE.en().lowercase()) }
    }

    @Test
    fun `logging saves the full drink and its water`() {
        val entry = fresh.logWater(tea, 150, t0).log().water.single()
        assertEquals("tea", entry.drinkId)
        assertEquals(150, entry.ml)
        assertEquals(135, entry.hydrationMl)
    }

    @Test
    fun `the goal needs enough water, not just enough drink`() {
        val small = fresh.copy(days = fresh.days.mapValues { it.value.copy(waterGoalMl = 270) })
        val almost = small.logWater(tea, 290, t0)
        assertFalse("290 ml of tea has 261 ml of water", almost.log().isDone)
        assertTrue(small.logWater(tea, 300, t0).log().isDone)
    }

    @Test
    fun `drinks that are already saved keep their amount`() {
        // Saved when coffee counted as 80 %.
        val old = WaterEntry(1, t0, "coffee", ml = 250, hydrationMl = 200)
        val d = fresh.copy(days = mapOf(fresh.todayKey() to fresh.log().copy(water = listOf(old))))
        assertEquals(200, d.withToday().log().hydrationMl)
        assertEquals("Undo Coffee +200 ml", d.log().undoLabel().en())
        assertEquals(425, d.logWater(drinkById("coffee"), 250, t0 + minute).log().hydrationMl)
    }

    @Test
    fun `safety limits count the whole drink`() {
        // 1,500 ml of tea has only 1,350 ml of water, but one more sip still needs a yes.
        val burst = fresh.logWater(tea, WaterLimits.BURST_ML, t0)
        assertEquals(1350, burst.log().hydrationMl)
        assertEquals(WaterCheck.CONFIRM_BURST, burst.tryLogWater(tea, 100, t0 + minute).check)

        val full = fresh.logWater(tea, WaterLimits.DAILY_CAP_ML, t0)
        assertEquals(WaterLimits.DAILY_CAP_ML, full.log().drunkMl)
        assertEquals(WaterCheck.DAILY_CAP, full.tryLogWater(tea, 100, t0 + 60 * minute).check)
    }

    @Test
    fun `undo names the drink and takes off what it added`() {
        val d = fresh.logWater(DRINKS.first(), 250, t0).logWater(tea, 150, t0 + minute)
        assertEquals(385, d.log().hydrationMl)
        assertEquals("Undo Tea +135 ml (1 more)", d.log().undoLabel().en())

        val undone = d.undoWater(t0 + 2 * minute)
        assertEquals(250, undone.log().hydrationMl)
        assertEquals("Undo Water +250 ml", undone.log().undoLabel().en())
        assertEquals("No more undos", fresh.log().undoLabel().en())
    }

    @Test
    fun `the wording gives the real amounts`() {
        assertEquals("about 90% water", tea.waterShare.en())
        assertEquals("100% water", DRINKS.first().waterShare.en())
        assertEquals("1,000 ml of tea has about 900 ml of water.", tea.waterText(1000).en())
        assertEquals("200 ml of coconut water has about 192 ml of water.", drinkById("coconut").waterText(200).en())
        assertEquals("Add 250 millilitres of water", DRINKS.first().addLabel(250).en())
        assertEquals(
            "Add 150 millilitres of tea, with about 135 millilitres of water", tea.addLabel(150).en()
        )
    }

    /** If the art's colours change, the swap would silently stop working. */
    @Test
    fun `every picture can take the drink's colour`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val test = Color(0xFF123456)
        Container.entries.forEach { container ->
            val source = ImageVector.vectorResource(app.theme, app.resources, container.icon)
            assertFalse(container.name, test in source.root.fills())
            assertTrue(container.name, test in source.withLiquid(test).root.fills())
        }
    }

    private fun VectorGroup.fills(): List<Color> = flatMap { node ->
        when (node) {
            is VectorGroup -> node.fills()
            is VectorPath -> listOfNotNull((node.fill as? SolidColor)?.value)
        }
    }
}
