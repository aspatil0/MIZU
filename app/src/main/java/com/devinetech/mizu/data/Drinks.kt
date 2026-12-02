package com.devinetech.mizu.data

import com.devinetech.mizu.R

/** What a serving comes in. `ServingIcon.kt` has a picture for each. */
enum class Container {
    SMALL_GLASS, GLASS, LARGE_GLASS, BOTTLE, LARGE_BOTTLE,
    TEA_GLASS, SMALL_CUP, CUP, LARGE_CUP, MUG, COCONUT, CARTON,
    SMALL_TEA_GLASS, SMALL_KULHAD, KULHAD, LARGE_KULHAD, SMALL_TUMBLER, TUMBLER, KATORI
}

class Serving(val ml: Int, val label: String, val container: Container)

/**
 * A drink to log. None of this is saved except [id] (see [WaterEntry]), so it's safe to change
 * anything else here. Drinks that are already logged keep the amount of water they had then.
 *
 * @param noun the drink's name in a sentence.
 * @param title its name in "How drinks count".
 * @param waterPercent how much of its **volume** is water. Food tables list water by weight, but
 * drinks are logged in ml. Multiply the table's figure by the drink's weight in grams per ml.
 * @param color must show up inside a white cup, so milk is a warm cream.
 * @param detail more about its water. Say what's in the drink, and never make health claims.
 * @param servings the four quick-add sizes, smallest first.
 * @param sweet has a lot of sugar, so a friendly note says so. Never use it to scold.
 */
class Drink(
    val id: String,
    val name: String,
    val noun: String,
    val title: String,
    val waterPercent: Int,
    val color: Long,
    val detail: String,
    val servings: List<Serving>,
    val sweet: Boolean = false
)

/**
 * Every drink. Water stays first: it's the default, and what reminders add. Never remove a drink
 * or change its id, because saved drinks use it.
 *
 * Milk, juice and coconut water come from USDA FoodData Central (SR Legacy), using its grams per
 * 236.6 ml cup: milk 171265 (88.13 % by weight, 244 g), orange juice 169098 (88.30 %, 248 g)
 * and coconut water 170174 (94.99 %, 240 g; one coconut holds about 206 g). Tea and coffee with
 * milk and sugar depend on the recipe, so theirs are estimates. Plain black tea (173227) is
 * almost all water.
 *
 * Survey (FNDDS) foods give grams per fl oz or cup too: sugar cane beverage 2710606 (79.6 %,
 * 31 g per fl oz), buttermilk 2705393 (89.8 %, 244 g per cup) for chaas, and lemonade, fruit
 * juice drink 2710570 (87.9 %, 31 g per fl oz) for nimbu pani. The other Indian drinks have no
 * USDA match, so they're estimates. Each one's comment says how it was worked out.
 */
val DRINKS = listOf(
    Drink(
        "water", "Water", "water", "Water", 100, 0xFF4FD6E8, "All of it counts.",
        listOf(
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS),
            Serving(750, "Bottle", Container.BOTTLE),
            Serving(1000, "Big bottle", Container.LARGE_BOTTLE)
        )
    ),
    Drink(
        "coconut", "Coconut", "coconut water", "Coconut water", 96, 0xFFB8E986,
        "The rest is mostly natural sugar and minerals.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(200, "1 coconut", Container.COCONUT),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS)
        )
    ),
    Drink(
        "tea", "Tea", "tea", "Tea with milk and sugar", 90, 0xFFC98A4B,
        "An estimate for tea with milk and sugar.",
        listOf(
            Serving(100, "Cutting chai", Container.TEA_GLASS),
            Serving(150, "Cup", Container.CUP),
            Serving(200, "Big cup", Container.LARGE_CUP),
            Serving(300, "Mug", Container.MUG)
        )
    ),
    Drink(
        "milk", "Milk", "milk", "Milk", 91, 0xFFF0DDB5,
        "The rest is milk sugar, fat and protein.",
        listOf(
            Serving(150, "Cup", Container.CUP),
            Serving(200, "Small glass", Container.SMALL_GLASS),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS)
        )
    ),
    Drink(
        "juice", "Juice", "juice", "Fruit juice", 93, 0xFFFFA94D,
        "The rest is mostly natural sugar.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(200, "Juice box", Container.CARTON),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS)
        ),
        sweet = true
    ),
    Drink(
        "coffee", "Coffee", "coffee", "Coffee with milk and sugar", 90, 0xFF8A5A3C,
        "An estimate for coffee with milk and sugar.",
        listOf(
            Serving(100, "Small cup", Container.SMALL_CUP),
            Serving(150, "Cup", Container.CUP),
            Serving(200, "Big cup", Container.LARGE_CUP),
            Serving(300, "Mug", Container.MUG)
        )
    ),
    // Estimate: stronger, milkier and sweeter than a normal cup of tea.
    Drink(
        "cutting_chai", "Cutting", "cutting chai", "Cutting chai", 88, 0xFFB97A45,
        "An estimate for strong, sweet chai with milk.",
        listOf(
            Serving(60, "Small cutting", Container.SMALL_TEA_GLASS),
            Serving(90, "Cutting", Container.TEA_GLASS),
            Serving(150, "Cup", Container.CUP),
            Serving(200, "Big cup", Container.LARGE_CUP)
        )
    ),
    // Estimate: like tea with milk and sugar, but often a little thicker.
    Drink(
        "kulhad_chai", "Kulhad", "kulhad chai", "Kulhad chai", 89, 0xFFC4864F,
        "An estimate for chai with milk and sugar, served in a clay cup.",
        listOf(
            Serving(80, "Small kulhad", Container.SMALL_KULHAD),
            Serving(120, "Kulhad", Container.KULHAD),
            Serving(150, "Cup", Container.CUP),
            Serving(180, "Big kulhad", Container.LARGE_KULHAD)
        )
    ),
    // Estimate: coffee decoction topped up with plenty of boiled milk and some sugar.
    Drink(
        "filter_coffee", "Filter coffee", "filter coffee", "Filter coffee", 88, 0xFF9A6A47,
        "An estimate for decoction with boiled milk and sugar.",
        listOf(
            Serving(80, "Small tumbler", Container.SMALL_TUMBLER),
            Serving(120, "Tumbler", Container.TUMBLER),
            Serving(150, "Cup", Container.CUP),
            Serving(200, "Big cup", Container.LARGE_CUP)
        )
    ),
    // USDA lemonade. Nimbu pani with less sugar has a little more water.
    Drink(
        "nimbu_pani", "Nimbu pani", "nimbu pani", "Nimbu pani", 92, 0xFFE8F07A,
        "Lemon water with sugar. The rest is mostly sugar.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS),
            Serving(750, "Bottle", Container.BOTTLE)
        ),
        sweet = true
    ),
    // USDA buttermilk. Homemade chaas is often thinner, with a little more water.
    Drink(
        "chaas", "Chaas", "chaas", "Chaas (buttermilk)", 93, 0xFFE9F2E6,
        "The rest is milk sugar, protein and a little fat.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(200, "Pack", Container.CARTON),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS)
        )
    ),
    // Estimate: thick curd blended with sugar and a little water or milk.
    Drink(
        "sweet_lassi", "Lassi", "sweet lassi", "Sweet lassi", 80, 0xFFF6E7C1,
        "An estimate for thick curd blended with sugar. The rest is milk sugar, sugar, fat and protein.",
        listOf(
            Serving(200, "Small glass", Container.SMALL_GLASS),
            Serving(250, "Glass", Container.GLASS),
            Serving(300, "Kulhad", Container.LARGE_KULHAD),
            Serving(400, "Large glass", Container.LARGE_GLASS)
        ),
        sweet = true
    ),
    // USDA sugar cane beverage.
    Drink(
        "sugarcane", "Sugarcane", "sugarcane juice", "Sugarcane juice", 83, 0xFFB9D98A,
        "The rest is mostly the cane's own sugar.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS),
            Serving(750, "Bottle", Container.BOTTLE)
        ),
        sweet = true
    ),
    // Estimate: water with roasted cumin, mint, black salt and a little sugar or tamarind.
    Drink(
        "jaljeera", "Jaljeera", "jaljeera", "Jaljeera", 97, 0xFF9CCB6B,
        "An estimate. It's water with spices, salt and a little sugar.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS),
            Serving(750, "Bottle", Container.BOTTLE)
        )
    ),
    // Estimate: kokum syrup diluted with water. Shop syrups are mostly sugar.
    Drink(
        "kokum_sharbat", "Kokum", "kokum sharbat", "Kokum sharbat", 90, 0xFFB73A6E,
        "An estimate for kokum syrup mixed with water. The rest is mostly sugar.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS),
            Serving(750, "Bottle", Container.BOTTLE)
        ),
        sweet = true
    ),
    // Estimate: kokum water mixed with coconut milk, about two parts to one.
    Drink(
        "sol_kadhi", "Sol kadhi", "sol kadhi", "Sol kadhi", 87, 0xFFE59AB5,
        "An estimate for kokum with coconut milk. The rest is mostly coconut fat.",
        listOf(
            Serving(100, "Katori", Container.KATORI),
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS)
        )
    ),
    // Estimate: cooked raw-mango pulp with sugar and spices, diluted with water.
    Drink(
        "aam_panna", "Aam panna", "aam panna", "Aam panna", 88, 0xFFC8D96A,
        "An estimate for raw mango pulp with sugar, mixed with water.",
        listOf(
            Serving(150, "Small glass", Container.SMALL_GLASS),
            Serving(200, "Pack", Container.CARTON),
            Serving(250, "Glass", Container.GLASS),
            Serving(500, "Large glass", Container.LARGE_GLASS)
        ),
        sweet = true
    )
)

/** The drinks whose water comes from USDA food data. The guide names them. */
const val USDA_DRINKS = "Milk, juice, coconut water, chaas, nimbu pani and sugarcane juice"

/** Shown on sweet drinks. Kind, never scolding. */
val SUGAR_NOTE = Txt(R.string.sugar_note)

fun drinkById(id: String) = DRINKS.firstOrNull { it.id == id } ?: DRINKS.first()

/** The water in [ml] of this drink, to the nearest ml. This is what counts towards the goal. */
// Whole numbers only: with decimals, some halves would round down.
fun Drink.waterIn(ml: Int): Int = (ml * waterPercent + 50) / 100

val Drink.isAllWater: Boolean get() = waterPercent == 100

/** "about 90% water" */
val Drink.waterShare: Txt
    get() = if (isAllWater) Txt(R.string.drink_share_all) else Txt(R.string.drink_share_about, waterPercent)

/** "150 ml of tea has about 135 ml of water." */
fun Drink.waterText(ml: Int): Txt =
    Txt(if (isAllWater) R.string.water_text_all else R.string.water_text, formatMl(ml), noun, formatMl(waterIn(ml)))

/** What TalkBack says for a serving button. */
fun Drink.addLabel(ml: Int): Txt =
    if (isAllWater) Txt(R.string.add_label_all, ml, noun) else Txt(R.string.add_label_part, ml, noun, waterIn(ml))

/** "Undo Tea +135 ml (4 more)": the amount that will come off today's total. */
fun DayLog.undoLabel(): Txt {
    val left = undosLeft()
    val last = water.lastOrNull()
    if (last == null || left == 0) return Txt(R.string.undo_none)
    val name = drinkById(last.drinkId).name
    return if (left == 1) Txt(R.string.undo_last, name, formatMl(last.hydrationMl))
    else Txt(R.string.undo_more, name, formatMl(last.hydrationMl), left - 1)
}
