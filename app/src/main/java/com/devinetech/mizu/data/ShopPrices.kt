package com.devinetech.mizu.data

/*
 * The Grove shop's prices, in coins, in one place: change them here. Coins are only ever earned
 * (see Coins.kt), never bought.
 *
 * A purchase records what it cost (MoriBuy.price), so changing a price never changes anyone's coins:
 * what was bought keeps costing what it cost then. Purchases saved before prices were recorded cost
 * what that version charged ([BEFORE_RECORDING]), so updating changes nobody's balance either.
 */
object ShopPrices {
    // Land plots
    const val RIVER_BANK = 10
    const val MOUNTAIN_VALLEY = 15
    const val SAKURA_GARDEN = 20
    const val DESERT_OASIS = 25
    const val SNOW_PEAK = 29

    // Trees (for the next seeds)
    const val NEEM = 0
    const val BANYAN = 4
    const val PINE = 6
    const val MAPLE = 8
    const val BAMBOO = 10
    const val SAKURA = 14

    /** What a purchase saved without its price cost then, by item ("plot/<id>" or "tree/<id>"). */
    internal val BEFORE_RECORDING: Map<String, Int> = mapOf(
        "plot/river" to 60, "plot/valley" to 120, "plot/garden" to 200, "plot/oasis" to 300, "plot/snow" to 500,
        "tree/banyan" to 20, "tree/pine" to 30, "tree/maple" to 40, "tree/bamboo" to 60, "tree/sakura" to 80
    )

    /** Today's price of [item], or null if the shop doesn't sell it. */
    fun of(item: String): Int? =
        MoriLand.entries.firstOrNull { it.item == item }?.price ?: MoriSpecies.entries.firstOrNull { it.item == item }?.price
}

/** What this purchase cost: the price it recorded, or for an older one, what it cost then. */
fun MoriBuy.paid(): Int = if (price >= 0) price else ShopPrices.BEFORE_RECORDING[item] ?: ShopPrices.of(item) ?: 0
