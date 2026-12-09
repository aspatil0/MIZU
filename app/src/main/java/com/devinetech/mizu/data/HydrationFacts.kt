package com.devinetech.mizu.data

import java.time.LocalDate

/*
 * Pro's daily water fact on Today: one short, well-established fact about water or the body, with
 * where it comes from. Everyone sees the same fact on the same day.
 *
 * Rules for adding one: it must say what its source says (round, and use "about", where sources
 * give ranges), name a real, public source (a government science agency, a medical institution,
 * a national food database or a peer-reviewed paper), and make no health or medical claims: what
 * water is and where it is, never what it cures, prevents or does for weight or looks. Children
 * use the app too.
 */

/** One fact and the source it comes from. */
data class SourcedFact(val text: String, val source: String)

object HydrationFacts {
    private const val USGS_BODY = "USGS Water Science School, \"The Water in You: Water and the Human Body\""
    private const val USGS_EARTH = "USGS Water Science School, \"How Much Water is There on Earth?\""
    private const val USGS_WHERE = "USGS Water Science School, \"Where is Earth's Water?\""
    private const val USGS_DENSITY = "USGS Water Science School, \"Water Density\""
    private const val USGS_PH = "USGS Water Science School, \"pH and Water\""
    private const val USGS_SURFACE = "USGS Water Science School, \"Surface Tension and Water\""
    private const val USDA = "USDA FoodData Central"
    private const val NIDDK = "NIDDK (U.S. National Institutes of Health), \"Your Kidneys & How They Work\""
    private const val MAYO = "Mayo Clinic, \"Water: How much should you drink every day?\""

    val all: List<SourcedFact> = listOf(
        SourcedFact("Up to 60 % of the adult human body is water.", USGS_BODY),
        SourcedFact("Your brain and heart are each about 73 % water.", USGS_BODY),
        SourcedFact("Your lungs are about 83 % water.", USGS_BODY),
        SourcedFact("Your skin is about 64 % water.", USGS_BODY),
        SourcedFact("Muscles and kidneys are each about 79 % water.", USGS_BODY),
        SourcedFact("Even your bones are watery: about 31 % water.", USGS_BODY),
        SourcedFact("Babies are born about 78 % water. By their first birthday it's nearer 65 %.", USGS_BODY),
        SourcedFact("Your kidneys filter about 150 quarts (around 140 litres) of blood every day.", NIDDK),
        SourcedFact("Food usually provides about 20 % of the water you take in each day.", MAYO),
        SourcedFact("Milk, juice and teas count towards the fluids you get each day, not just plain water.", MAYO),
        SourcedFact("About 71 % of Earth's surface is covered by water.", USGS_EARTH),
        SourcedFact("About 96.5 % of all Earth's water is in the oceans.", USGS_EARTH),
        SourcedFact("Earth holds about 1.386 billion cubic kilometres of water.", USGS_EARTH),
        SourcedFact("Gathered into one ball, all Earth's water would be about 1,385 km across.", USGS_EARTH),
        SourcedFact("Less than 3 % of Earth's water is fresh water.", USGS_WHERE),
        SourcedFact("More than 68 % of Earth's fresh water is frozen in ice caps and glaciers.", USGS_WHERE),
        SourcedFact("About 30 % of Earth's fresh water is underground, as groundwater.", USGS_WHERE),
        SourcedFact("Ice is about 9 % less dense than liquid water. That's why it floats.", USGS_DENSITY),
        SourcedFact("Water is at its densest at about 4 °C, just above freezing.", USGS_DENSITY),
        SourcedFact("Pure water has a pH of 7: right in the middle, neither acidic nor basic.", USGS_PH),
        SourcedFact("Water's surface tension is strong enough for some insects to walk on it.", USGS_SURFACE),
        SourcedFact("A litre of water has a mass of about one kilogram. The kilogram was first defined that way.", "NIST, \"Kilogram: Introduction\" (history of the SI)"),
        SourcedFact("Cucumber is about 95 % water.", USDA),
        SourcedFact("Iceberg lettuce is about 96 % water.", USDA),
        SourcedFact("Watermelon is about 91 % water.", USDA),
        SourcedFact("Tomatoes are about 95 % water.", USDA),
        SourcedFact("Strawberries are about 91 % water.", USDA),
        SourcedFact("Plain yogurt is mostly water: about 85 to 88 %.", USDA),
        SourcedFact("Saliva is about 99 % water.", "Humphrey & Williamson, \"A review of saliva\", Journal of Prosthetic Dentistry, 2001"),
        SourcedFact("A water molecule is two hydrogen atoms joined to one oxygen atom: H₂O.", "USGS Water Science School, \"Water Properties\"")
    )

    /**
     * Today's fact: the same for everyone on [date], going through every fact before any repeats, in
     * an order that doesn't follow the list (so related facts aren't shown on neighbouring days).
     */
    fun forDate(date: LocalDate): SourcedFact {
        val n = all.size
        // A step that shares no factor with n visits every index once per cycle.
        val step = (7..n).first { gcd(it, n) == 1 }
        val day = Math.floorMod(date.toEpochDay(), n.toLong()).toInt()
        return all[(day * step) % n]
    }

    private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
}
