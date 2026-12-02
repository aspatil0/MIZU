package com.devinetech.mizu

import com.devinetech.mizu.data.FOODS
import com.devinetech.mizu.data.MealType
import com.devinetech.mizu.data.mealTypeAt
import com.devinetech.mizu.data.Portion
import com.devinetech.mizu.data.Region
import com.devinetech.mizu.data.THALI_MAX
import com.devinetech.mizu.data.THALI_START
import com.devinetech.mizu.data.ThaliPart
import com.devinetech.mizu.data.amount
import com.devinetech.mizu.data.foodById
import com.devinetech.mizu.data.logged
import com.devinetech.mizu.data.portionCount
import com.devinetech.mizu.data.searchFoods
import com.devinetech.mizu.data.thali
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The quick-add foods: the table itself, portions and search. */
class FoodsTest {

    private fun first(query: String) = searchFoods(query).firstOrNull()?.id

    @Test
    fun `the food menu opens on the meal for the time of day`() {
        assertEquals(MealType.BREAKFAST, mealTypeAt(7))
        assertEquals(MealType.LUNCH, mealTypeAt(13))
        assertEquals(MealType.SNACKS, mealTypeAt(17))
        assertEquals(MealType.DINNER, mealTypeAt(21))
        assertEquals("a midnight snack counts as dinner", MealType.DINNER, mealTypeAt(1))
        (0..23).forEach { mealTypeAt(it) } // every hour has a meal
    }

    @Test
    fun `there are about 150 foods, in every region`() {
        assertTrue(FOODS.size >= 150)
        assertEquals(FOODS.size, FOODS.map { it.id }.toSet().size)
        assertEquals(FOODS.size, FOODS.map { it.name.lowercase() }.toSet().size)
        Region.entries.forEach { region -> assertTrue(region.label, FOODS.count { it.region == region } >= 8) }
        Portion.entries.forEach { portion -> assertTrue(portion.label, FOODS.any { it.portion == portion }) }
    }

    @Test
    fun `values are sensible`() {
        FOODS.forEach {
            assertTrue(it.id, it.kcal in 10..800)
            assertTrue("${it.id}: protein has 4 kcal per gram", it.proteinG * 4 <= it.kcal)
            assertTrue(it.id, Regex("[a-z0-9_]+").matches(it.id))
            assertTrue(it.id, it.name.isNotBlank() && it.name.length <= 30)
        }
    }

    @Test
    fun `the brief's regional favourites are all there`() {
        listOf(
            "misal_pav", "poha", "sabudana_khichdi", "puran_poli", "thalipeeth", "vada_pav", "pav_bhaji", "idli",
            "masala_dosa", "pongal", "upma", "rajma_chawal", "chole_bhature", "dal_baati", "dhokla", "thepla",
            "litti_chokha", "fish_curry_rice", "chicken_biryani", "veg_biryani", "khichdi", "paratha"
        ).forEach { assertTrue(it, foodById(it) != null) }
    }

    @Test
    fun `portions read naturally`() {
        assertEquals(listOf("½", "1", "1½", "2", "3"), listOf(2, 4, 6, 8, 12).map(::portionCount))
        assertEquals("½ katori", Portion.KATORI.amount(2))
        assertEquals("1 plate", Portion.PLATE.amount(4))
        assertEquals("1½ rotis", Portion.ROTI.amount(6))
        assertEquals("3 glasses", Portion.GLASS.amount(12))
        assertEquals("1 ladle", Portion.LADLE.amount(4))
    }

    @Test
    fun `what's logged is scaled to the portion`() {
        val roti = foodById("roti")!!
        val two = roti.logged(8)
        assertEquals("Roti (2 rotis)", two.name)
        assertEquals(roti.kcal * 2, two.kcal)
        assertEquals(roti.proteinG * 2, two.proteinG)
        val half = foodById("poha")!!.logged(2)
        assertEquals("Poha (½ plate)", half.name)
        assertEquals(135, half.kcal)
    }

    @Test
    fun `search finds Hindi, Marathi and other spellings`() {
        assertEquals("roti", first("chapati"))
        assertEquals("roti", first("Chapatti"))
        assertEquals("roti", first("पोळी"))
        assertEquals("roti", first("phulka"))
        assertEquals("mixed_sabzi", first("bhaji"))
        assertEquals("amti", first("amti"))
        assertEquals("dal", first("दाल"))
        assertEquals("pani_puri", first("golgappa"))
        assertEquals("pani_puri", first("PAANI puri"))
        assertEquals("khichdi", first("khichdee"))
        assertEquals("chole", first("chhole"))
        assertEquals("idli", first("iddli"))
        assertTrue(searchFoods("biriyani").map { it.id }.containsAll(listOf("veg_biryani", "chicken_biryani")))
        assertTrue(searchFoods("biryani").map { it.id }.containsAll(listOf("veg_biryani", "chicken_biryani")))
    }

    @Test
    fun `a thali is logged as one meal with every part`() {
        val usual = thali(THALI_START)!!
        assertEquals("Thali (dal, rice, 2× roti, sabzi, salad)", usual.name)
        val parts = listOf("dal" to 1, "rice" to 1, "roti" to 2, "mixed_sabzi" to 1, "salad" to 1)
        assertEquals(parts.sumOf { (id, n) -> foodById(id)!!.kcal * n }, usual.kcal)
        assertEquals(parts.sumOf { (id, n) -> foodById(id)!!.proteinG * n }, usual.proteinG)

        val big = thali(listOf(2, 0, 3, 1, 0, 1, 1))!!
        assertEquals("Thali (2× dal, 3× roti, sabzi, curd, sweet)", big.name)
        assertNull("an empty thali can't be added", thali(List(ThaliPart.entries.size) { 0 }))
        assertEquals(ThaliPart.entries.size, THALI_START.size)
        ThaliPart.entries.forEach { assertTrue(it.name, foodById(it.foodId) != null && it.start in 0..THALI_MAX) }
    }

    @Test
    fun `exact names come first, and nothing matches nonsense`() {
        assertEquals("poha", first("poha"))
        assertEquals("dosa search starts with plain dosa's spelling", "plain_dosa", first("dosa"))
        assertEquals(FOODS, searchFoods("  "))
        assertTrue(searchFoods("zzqx").isEmpty())
    }
}
