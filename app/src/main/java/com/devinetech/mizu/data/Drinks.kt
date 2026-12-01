package com.devinetech.mizu.data

/** What a serving comes in. `ServingIcon.kt` has a picture for each. */
enum class Container {
    SMALL_GLASS, GLASS, LARGE_GLASS, BOTTLE, LARGE_BOTTLE,
    TEA_GLASS, SMALL_CUP, CUP, LARGE_CUP, MUG, COCONUT, CARTON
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
 */
class Drink(
    val id: String,
    val name: String,
    val noun: String,
    val title: String,
    val waterPercent: Int,
    val color: Long,
    val detail: String,
    val servings: List<Serving>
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
        )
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
    )
)

fun drinkById(id: String) = DRINKS.firstOrNull { it.id == id } ?: DRINKS.first()

/** The water in [ml] of this drink, to the nearest ml. This is what counts towards the goal. */
// Whole numbers only: with decimals, some halves would round down.
fun Drink.waterIn(ml: Int): Int = (ml * waterPercent + 50) / 100

val Drink.isAllWater: Boolean get() = waterPercent == 100

/** "about 90% water" */
val Drink.waterShare: String get() = if (isAllWater) "100% water" else "about $waterPercent% water"

/** "150 ml of tea has about 135 ml of water." */
fun Drink.waterText(ml: Int): String =
    "${formatMl(ml)} ml of $noun has ${if (isAllWater) "" else "about "}${formatMl(waterIn(ml))} ml of water."

/** What TalkBack says for a serving button. */
fun Drink.addLabel(ml: Int): String =
    "Add $ml millilitres of $noun" + if (isAllWater) "" else ", with about ${waterIn(ml)} millilitres of water"

/** "Undo Tea +135 ml (4 more)": the amount that will come off today's total. */
fun DayLog.undoLabel(): String {
    val left = undosLeft()
    val last = water.lastOrNull()
    if (last == null || left == 0) return "No more undos"
    val label = "Undo ${drinkById(last.drinkId).name} +${formatMl(last.hydrationMl)} ml"
    return if (left == 1) label else "$label (${left - 1} more)"
}
