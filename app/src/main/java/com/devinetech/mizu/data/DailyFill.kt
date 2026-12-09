package com.devinetech.mizu.data

import java.time.LocalDate

/*
 * What Pro's Today fills with water. The avatar being collected (or the one set as active) once it
 * has its crystal picture; until then, a different fill each day from [DailyFills.cycle]: the crystal
 * samurai, the extra oni pictures, glass vessels, and shapes drawn in code (a sword, an aquarium, a
 * tree, a cat, a dog and a human figure). The same for everyone on a day. Only what's drawn
 * changes: nothing is saved or collected, and the goal is the same water goal.
 */

/** The kinds of fill. Shapes are drawn in code (ui/focus/ShapeFills.kt). */
enum class FillKind { AVATAR, PICTURE, VESSEL, SWORD, AQUARIUM, TREE, CAT, DOG, BODY }

/**
 * One day's fill. [id] is the crew avatar's id ([FillKind.AVATAR]), the extra picture's name
 * ([FillKind.PICTURE], res/drawable-nodpi/fill_<id>), or the vessel's id ([FillKind.VESSEL]).
 */
data class DailyFill(val kind: FillKind, val id: String = "")

object DailyFills {
    /** The extra pictures (tools/art/crew/unused, made into fill_<name>.webp). */
    val PICTURES = listOf("red_oni_a", "red_oni_b", "red_oni_c", "red_oni_d")

    /** The rotation: crystal pictures between the drawn shapes and glasses, so neighbouring days differ. */
    val cycle: List<DailyFill> = listOf(
        DailyFill(FillKind.AVATAR, "ronin"),
        DailyFill(FillKind.BODY),
        DailyFill(FillKind.VESSEL, Vessels.all.first().id),
        DailyFill(FillKind.AVATAR, "shadow_oni"),
        DailyFill(FillKind.AQUARIUM),
        DailyFill(FillKind.SWORD),
        DailyFill(FillKind.AVATAR, "shinobi"),
        DailyFill(FillKind.CAT),
        DailyFill(FillKind.PICTURE, "red_oni_a"),
        DailyFill(FillKind.TREE),
        DailyFill(FillKind.AVATAR, "sea_warden"),
        DailyFill(FillKind.DOG),
        DailyFill(FillKind.VESSEL, Vessels.forBuddy("kumo").id),
        DailyFill(FillKind.AVATAR, "shogun"),
        DailyFill(FillKind.PICTURE, "red_oni_b"),
        DailyFill(FillKind.AQUARIUM),
        DailyFill(FillKind.AVATAR, "storm_jarl"),
        DailyFill(FillKind.SWORD),
        DailyFill(FillKind.PICTURE, "red_oni_c"),
        DailyFill(FillKind.CAT),
        DailyFill(FillKind.VESSEL, Vessels.forBuddy("tsuru").id),
        DailyFill(FillKind.DOG),
        DailyFill(FillKind.PICTURE, "red_oni_d"),
        DailyFill(FillKind.TREE),
        DailyFill(FillKind.BODY)
    )

    /** The rotation's fill for [date]: the same for everyone that day. */
    fun forDate(date: LocalDate): DailyFill = cycle[Math.floorMod(date.toEpochDay(), cycle.size.toLong()).toInt()]
}

/**
 * Today's fill on Pro's Today. The avatar set as active, or the one being collected today, wins as
 * soon as it has its crystal picture ([hasPicture]); otherwise the day's fill from the rotation.
 */
fun AppData.todayFill(hasPicture: (CrewAvatar) -> Boolean): DailyFill {
    val shown = shownVessel().crew
    if (hasPicture(shown)) return DailyFill(FillKind.AVATAR, shown.id)
    // The day's fill; an avatar in the rotation whose picture isn't in the app is skipped.
    val cycle = DailyFills.cycle
    val start = Math.floorMod(today().toEpochDay(), cycle.size.toLong()).toInt()
    return (cycle.indices).asSequence().map { cycle[(start + it) % cycle.size] }.first { f ->
        f.kind != FillKind.AVATAR || CrewAvatars.byId(f.id)?.let(hasPicture) == true
    }
}
