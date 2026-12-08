package com.devinetech.mizu.data

/*
 * Pro's collection: one vessel for each buddy, with the same id order, rarity and unlock rule, so
 * progress is shared between the styles. Collecting a buddy is collecting its vessel. Nothing
 * here is saved except a vessel's id (AppData.activeVessel), so never change an id.
 */

/** The vessel shapes (drawn in ui/focus/VesselArt.kt). */
enum class VesselFamily {
    TUMBLER, CARAFE, FLASK, BOTTLE, LOTA, KALASH, MATKA, CANTEEN, HOURGLASS, LAB_FLASK, SHAKER,
    SPORTS, THERMOS, TEACUP, BAMBOO, DECANTER
}

/**
 * What a vessel is made of. [clear] ones show the water through the whole body; the others have a
 * window down the middle, like a real steel or copper bottle with a level window.
 */
enum class VesselMaterial(val clear: Boolean) {
    GLASS(true), FROSTED(true), TINTED(true), PLASTIC(true), CLAY(false), BAMBOO(false),
    STEEL(false), COPPER(false), MATTE_BLACK(false),
    TITANIUM(false), BRASS(false),
    CRYSTAL(true), DIAMOND(true)
}

/** One vessel. [buddyId] is the buddy it stands for in Playful. */
class Vessel(
    val id: String,
    val buddyId: String,
    val name: String,
    val family: VesselFamily,
    val material: VesselMaterial,
    val rarity: Rarity
)

object Vessels {
    private fun v(buddy: String, name: String, family: VesselFamily, material: VesselMaterial) = Vessel(
        id = "v_" + family.name.lowercase() + "_" + material.name.lowercase(),
        buddyId = buddy, name = name, family = family, material = material,
        rarity = Buddies.byId(buddy).rarity
    )

    /** In the buddies' order, so the collection reads the same in both styles. */
    val all: List<Vessel> = listOf(
        v("mizu", "Clear Glass Tumbler", VesselFamily.TUMBLER, VesselMaterial.GLASS),
        v("botto", "Clear Sports Bottle", VesselFamily.SPORTS, VesselMaterial.PLASTIC),
        v("pipko", "Frosted Tumbler", VesselFamily.TUMBLER, VesselMaterial.FROSTED),
        v("rexi", "Gym Shaker", VesselFamily.SHAKER, VesselMaterial.PLASTIC),
        v("hootini", "Steel Flask", VesselFamily.FLASK, VesselMaterial.STEEL),
        v("mochi", "Glass Teacup", VesselFamily.TEACUP, VesselMaterial.GLASS),
        v("kenji", "Copper Lota", VesselFamily.LOTA, VesselMaterial.COPPER),
        v("kumo", "Frosted Carafe", VesselFamily.CARAFE, VesselMaterial.FROSTED),
        v("tako", "Lab Flask", VesselFamily.LAB_FLASK, VesselMaterial.GLASS),
        v("sora", "Blue Glass Bottle", VesselFamily.BOTTLE, VesselMaterial.TINTED),
        v("pebble", "Steel Canteen", VesselFamily.CANTEEN, VesselMaterial.STEEL),
        v("fizz", "Blue Glass Tumbler", VesselFamily.TUMBLER, VesselMaterial.TINTED),
        v("nori", "Bamboo Bottle", VesselFamily.BAMBOO, VesselMaterial.BAMBOO),
        v("bun", "Clay Matka", VesselFamily.MATKA, VesselMaterial.CLAY),
        v("coco", "Clear Canteen", VesselFamily.CANTEEN, VesselMaterial.PLASTIC),
        v("lumi", "Matte Black Bottle", VesselFamily.BOTTLE, VesselMaterial.MATTE_BLACK),
        v("taro", "Glass Hourglass", VesselFamily.HOURGLASS, VesselMaterial.GLASS),
        v("zap", "Steel Thermos", VesselFamily.THERMOS, VesselMaterial.STEEL),
        v("pudding", "Frosted Teacup", VesselFamily.TEACUP, VesselMaterial.FROSTED),
        v("snowpuff", "Titanium Canteen", VesselFamily.CANTEEN, VesselMaterial.TITANIUM),
        v("chai", "Copper Teacup", VesselFamily.TEACUP, VesselMaterial.COPPER),
        v("mango", "Blue Sports Bottle", VesselFamily.SPORTS, VesselMaterial.TINTED),
        v("ollie", "Glass Carafe", VesselFamily.CARAFE, VesselMaterial.GLASS),
        v("pixel", "Steel Shaker", VesselFamily.SHAKER, VesselMaterial.STEEL),
        v("sprout", "Glass Lota", VesselFamily.LOTA, VesselMaterial.GLASS),
        v("nimbus", "Copper Carafe", VesselFamily.CARAFE, VesselMaterial.COPPER),
        v("forge", "Brass Kalash", VesselFamily.KALASH, VesselMaterial.BRASS),
        v("inspector_ink", "Titanium Flask", VesselFamily.FLASK, VesselMaterial.TITANIUM),
        v("raiko", "Brass Lota", VesselFamily.LOTA, VesselMaterial.BRASS),
        v("kero", "Steel Sports Bottle", VesselFamily.SPORTS, VesselMaterial.STEEL),
        v("ponpoko", "Clay Lota", VesselFamily.LOTA, VesselMaterial.CLAY),
        v("yuki", "Titanium Thermos", VesselFamily.THERMOS, VesselMaterial.TITANIUM),
        v("kinmaru", "Copper Kalash", VesselFamily.KALASH, VesselMaterial.COPPER),
        v("daru", "Frosted Bottle", VesselFamily.BOTTLE, VesselMaterial.FROSTED),
        v("mecha_kenji", "Crystal Carafe", VesselFamily.CARAFE, VesselMaterial.CRYSTAL),
        v("astro", "Matte Black Thermos", VesselFamily.THERMOS, VesselMaterial.MATTE_BLACK),
        v("glorp", "Frosted Lab Flask", VesselFamily.LAB_FLASK, VesselMaterial.FROSTED),
        v("tsuki", "Steel Tumbler", VesselFamily.TUMBLER, VesselMaterial.STEEL),
        v("sol", "Brass Carafe", VesselFamily.CARAFE, VesselMaterial.BRASS),
        v("ember", "Titanium Bottle", VesselFamily.BOTTLE, VesselMaterial.TITANIUM),
        v("blaze", "Crystal Hourglass", VesselFamily.HOURGLASS, VesselMaterial.CRYSTAL),
        v("marina", "Blue Gym Shaker", VesselFamily.SHAKER, VesselMaterial.TINTED),
        v("captain_flip", "Copper Canteen", VesselFamily.CANTEEN, VesselMaterial.COPPER),
        v("merlina", "Brass Hourglass", VesselFamily.HOURGLASS, VesselMaterial.BRASS),
        v("sir_prickle", "Matte Black Flask", VesselFamily.FLASK, VesselMaterial.MATTE_BLACK),
        v("bjorn", "Copper Bottle", VesselFamily.BOTTLE, VesselMaterial.COPPER),
        v("masala", "Clay Kalash", VesselFamily.KALASH, VesselMaterial.CLAY),
        v("sher", "Matte Black Shaker", VesselFamily.SHAKER, VesselMaterial.MATTE_BLACK),
        v("gajju", "Copper Matka", VesselFamily.MATKA, VesselMaterial.COPPER),
        v("barish", "Glass Decanter", VesselFamily.DECANTER, VesselMaterial.GLASS),
        v("kettle", "Steel Lota", VesselFamily.LOTA, VesselMaterial.STEEL),
        v("tiffin", "Frosted Hourglass", VesselFamily.HOURGLASS, VesselMaterial.FROSTED),
        v("mor", "Brass Matka", VesselFamily.MATKA, VesselMaterial.BRASS),
        v("ret", "Blue Teacup", VesselFamily.TEACUP, VesselMaterial.TINTED),
        v("shila", "Titanium Sports Bottle", VesselFamily.SPORTS, VesselMaterial.TITANIUM),
        v("nebula", "Crystal Lab Flask", VesselFamily.LAB_FLASK, VesselMaterial.CRYSTAL),
        v("quartz", "Titanium Tumbler", VesselFamily.TUMBLER, VesselMaterial.TITANIUM),
        v("tsuru", "Crystal Kalash", VesselFamily.KALASH, VesselMaterial.CRYSTAL),
        v("aqua_rex", "Crystal Decanter", VesselFamily.DECANTER, VesselMaterial.CRYSTAL),
        v("mizu_legend", "Diamond Decanter", VesselFamily.DECANTER, VesselMaterial.DIAMOND)
    )

    private val byBuddy = all.associateBy { it.buddyId }
    private val byVesselId = all.associateBy { it.id }

    /** The vessel for a buddy. Every buddy has one (VesselsTest checks). */
    fun forBuddy(buddyId: String): Vessel = byBuddy[buddyId] ?: all.first()

    fun byId(id: String): Vessel? = byVesselId[id]
}

/** Collected in either style: collecting a buddy collects its vessel. */
fun AppData.hasVessel(vessel: Vessel): Boolean = vessel.buddyId in collected

/**
 * The vessel Home fills: the one chosen in Crew ("Set as active") if it's collected, otherwise
 * the vessel for today's buddy, the one being collected today.
 */
fun AppData.shownVessel(): Vessel =
    activeVessel?.let { Vessels.byId(it) }?.takeIf { hasVessel(it) } ?: Vessels.forBuddy(todayBuddy().id)

/** Chooses the vessel Home fills. Only a collected one can be chosen; null goes back to today's. */
fun AppData.withActiveVessel(vessel: Vessel?): AppData = when {
    vessel == null -> copy(activeVessel = null)
    hasVessel(vessel) -> copy(activeVessel = vessel.id)
    else -> this
}
