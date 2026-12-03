package com.devinetech.mizu.data

/*
 * Places on the painted island scenes, as shares of the scene's width (x) and height (y). The four
 * stages share the island, camera and framing, so a spot is the same on every stage; later stages
 * add spots near what they add. Buddies stand only on walkable spots (the point is under their feet).
 */

/** A point on the scene: [x] across, [y] down, both 0 to 1. */
data class SceneSpot(val x: Float, val y: Float)

object IslandSpots {
    /** The open sand in the middle, on every stage. */
    val SAND = listOf(
        SceneSpot(0.30f, 0.52f), SceneSpot(0.42f, 0.50f), SceneSpot(0.55f, 0.53f), SceneSpot(0.38f, 0.60f),
        SceneSpot(0.52f, 0.62f), SceneSpot(0.25f, 0.63f), SceneSpot(0.62f, 0.58f), SceneSpot(0.45f, 0.67f),
        SceneSpot(0.33f, 0.69f)
    )
    val BY_HUT = listOf(SceneSpot(0.50f, 0.45f), SceneSpot(0.60f, 0.47f))
    val BY_PALM = listOf(SceneSpot(0.31f, 0.44f))
    val SHORE = listOf(SceneSpot(0.16f, 0.67f), SceneSpot(0.86f, 0.60f))

    /** Stage 2 and up. */
    val PIER_END = listOf(SceneSpot(0.80f, 0.76f), SceneSpot(0.71f, 0.71f))

    /** Stage 3 and up. */
    val BY_GARDEN = listOf(SceneSpot(0.68f, 0.53f))
    val BY_SECOND_HUT = listOf(SceneSpot(0.22f, 0.50f))

    /** Where the scared crew huddles: in front of the hut. */
    val HUDDLE = SceneSpot(0.58f, 0.49f)

    /** The campfire on good nights, in the middle of the sand. */
    val BONFIRE = SceneSpot(0.44f, 0.58f)

    /** The raft, out in the water, and the bottle on the beach. */
    val RAFT = SceneSpot(0.30f, 0.84f)
    val BOTTLE = SceneSpot(0.36f, 0.68f)

    /** Things that glow at dusk and night: hut windows and lanterns, the pier lantern, the lighthouse. */
    val GLOWS_STAGE1 = listOf(SceneSpot(0.57f, 0.355f), SceneSpot(0.79f, 0.345f))
    val GLOWS_STAGE2 = listOf(SceneSpot(0.89f, 0.72f))
    val GLOWS_STAGE3 = listOf(SceneSpot(0.18f, 0.44f), SceneSpot(0.28f, 0.43f))
    val LIGHTHOUSE_LAMP = SceneSpot(0.11f, 0.20f)

    /** Palm crowns that sway: a box (left, top, right, bottom) around each, and the trunk's foot. */
    val BIG_PALM = floatArrayOf(0.14f, 0.15f, 0.51f, 0.30f)
    val SMALL_PALM = floatArrayOf(0.80f, 0.30f, 0.98f, 0.40f)

    /** Where the shore foams, the fish jump, the crab walks and butterflies flutter. */
    val FOAM = listOf(SceneSpot(0.06f, 0.56f), SceneSpot(0.13f, 0.67f), SceneSpot(0.30f, 0.73f), SceneSpot(0.52f, 0.71f), SceneSpot(0.95f, 0.58f))
    val FISH = listOf(SceneSpot(0.14f, 0.86f), SceneSpot(0.78f, 0.93f))
    val CRAB_FROM = SceneSpot(0.40f, 0.66f)
    val CRAB_TO = SceneSpot(0.56f, 0.66f)
    val BUTTERFLIES = SceneSpot(0.77f, 0.45f)

    /** Where buddies may stand on a stage. */
    fun walkable(stage: Int): List<SceneSpot> = SAND + BY_HUT + BY_PALM + SHORE +
        (if (stage >= 2) PIER_END else emptyList()) +
        (if (stage >= 3) BY_GARDEN + BY_SECOND_HUT else emptyList())

    fun glows(stage: Int): List<SceneSpot> = GLOWS_STAGE1 +
        (if (stage >= 2) GLOWS_STAGE2 else emptyList()) +
        (if (stage >= 3) GLOWS_STAGE3 else emptyList())

    /** The painted scenes, wet and dry, for each stage. */
    fun wetArt(stage: Int): Int = when (stage) {
        1 -> com.devinetech.mizu.R.drawable.island_stage1
        2 -> com.devinetech.mizu.R.drawable.island_stage2
        3 -> com.devinetech.mizu.R.drawable.island_stage3
        else -> com.devinetech.mizu.R.drawable.island_stage4
    }

    fun dryArt(stage: Int): Int = when (stage) {
        1 -> com.devinetech.mizu.R.drawable.island_stage1_dry
        2 -> com.devinetech.mizu.R.drawable.island_stage2_dry
        3 -> com.devinetech.mizu.R.drawable.island_stage3_dry
        else -> com.devinetech.mizu.R.drawable.island_stage4_dry
    }

    /** Width over height of the painted scenes. */
    const val ASPECT = 1003f / 1568f
}
