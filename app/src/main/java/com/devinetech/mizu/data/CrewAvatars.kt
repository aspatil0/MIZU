package com.devinetech.mizu.data

import androidx.annotation.StringRes
import com.devinetech.mizu.R

/*
 * The Mizu Crew: Pro's 60 crystal avatars. One for each buddy slot, in the buddies' order, so
 * collecting a buddy collects its avatar: progress (and the unlock rules) are shared with Playful.
 * The avatar's tier and rarity are Pro's own and don't change the slot's unlock rule.
 *
 * Each avatar's picture is res/drawable-nodpi/crew_<id>.webp, made from
 * tools/art/crew/crew_<id>.png by tools/art/convert_images.py. Every avatar is its own picture:
 * never recolour or tint one to stand in for another. Never change an id: the picture is found by it.
 */

/** Pro's six tiers, ten avatars each, from Recruit to Legend. */
enum class CrewTier(val label: String, val rarity: Rarity) {
    RECRUIT("Recruit", Rarity.COMMON),
    WARRIOR("Warrior", Rarity.RARE),
    SOLDIER("Soldier", Rarity.RARE),
    SAMURAI("Samurai", Rarity.EPIC),
    SHOGUN("Shogun", Rarity.EPIC),
    LEGEND("Legend", Rarity.LEGENDARY)
}

/**
 * One crystal avatar. [colour] is its signature colour (ARGB): its glow, its line in the showroom
 * and its water at the unlock. [buddyId] is the slot it shares with Playful. [lore] is its line.
 */
class CrewAvatar(
    val id: String,
    val buddyId: String,
    val name: String,
    val colour: Long,
    val tier: CrewTier = CrewTier.RECRUIT,
    @StringRes val lore: Int = 0
) {
    val rarity: Rarity get() = tier.rarity
}

object CrewAvatars {

    private class Entry(val id: String, val name: String, val colour: Long, val tier: CrewTier, val lore: Int)

    private fun a(id: String, name: String, colour: Long, tier: CrewTier, @StringRes lore: Int) = Entry(id, name, colour, tier, lore)

    /** In the buddies' order (CrewAvatarsTest checks the count and the order). */
    private val list = listOf(
        // Recruit
        a("cadet", "The Cadet", 0xFF6EC1FF, CrewTier.RECRUIT, R.string.lore_cadet),
        a("scout", "The Scout", 0xFF3FA66B, CrewTier.RECRUIT, R.string.lore_scout),
        a("squire", "The Squire", 0xFFC9D3DE, CrewTier.RECRUIT, R.string.lore_squire),
        a("pilot", "The Pilot", 0xFF2BB3A8, CrewTier.RECRUIT, R.string.lore_pilot),
        a("diver", "The Diver", 0xFF36D6E7, CrewTier.RECRUIT, R.string.lore_diver),
        a("voyager", "The Voyager", 0xFFE6F4FF, CrewTier.RECRUIT, R.string.lore_voyager),
        a("archer", "The Archer", 0xFF9BD84A, CrewTier.RECRUIT, R.string.lore_archer),
        a("monk", "The Monk", 0xFF3FBF8F, CrewTier.RECRUIT, R.string.lore_monk),
        a("sailor", "The Captain", 0xFF2D5BD8, CrewTier.RECRUIT, R.string.lore_sailor),
        a("miner", "The Miner", 0xFFFFB547, CrewTier.RECRUIT, R.string.lore_miner),
        // Warrior
        a("spartan", "The Spartan", 0xFFE03A3A, CrewTier.WARRIOR, R.string.lore_spartan),
        a("raider", "The Raider", 0xFF5D8FC9, CrewTier.WARRIOR, R.string.lore_raider),
        a("gladiator", "The Gladiator", 0xFFC98A4B, CrewTier.WARRIOR, R.string.lore_gladiator),
        a("mavla", "The Mavla", 0xFFFF9A2E, CrewTier.WARRIOR, R.string.lore_mavla),
        a("shinobi", "The Shinobi", 0xFF8C5CFF, CrewTier.WARRIOR, R.string.lore_shinobi),
        a("paladin", "The Paladin", 0xFF3D6BFF, CrewTier.WARRIOR, R.string.lore_paladin),
        a("musketeer", "The Duelist", 0xFF9E2A4E, CrewTier.WARRIOR, R.string.lore_musketeer),
        a("centurion", "The Centurion", 0xFFE5553A, CrewTier.WARRIOR, R.string.lore_centurion),
        a("nomad", "The Nomad", 0xFFD9B56A, CrewTier.WARRIOR, R.string.lore_nomad),
        a("rana", "The Rana", 0xFF7A3FD1, CrewTier.WARRIOR, R.string.lore_rana),
        // Soldier
        a("cyber_ronin", "Cyber Ronin", 0xFF22F0FF, CrewTier.SOLDIER, R.string.lore_cyber_ronin),
        a("mech_pilot", "Mech Pilot", 0xFF7BE34A, CrewTier.SOLDIER, R.string.lore_mech_pilot),
        a("frost_wraith", "Frost Wraith", 0xFFBFE8FF, CrewTier.SOLDIER, R.string.lore_frost_wraith),
        a("desert_king", "Desert King", 0xFFFFC93C, CrewTier.SOLDIER, R.string.lore_desert_king),
        a("eagle_warrior", "Eagle Warrior", 0xFF2FBF7A, CrewTier.SOLDIER, R.string.lore_eagle_warrior),
        a("sea_warden", "Sea Warden", 0xFF1E9E9A, CrewTier.SOLDIER, R.string.lore_sea_warden),
        a("sniper", "The Ghost", 0xFF7C8B4A, CrewTier.SOLDIER, R.string.lore_sniper),
        a("plague_doctor", "Plague Doctor", 0xFF5FD35F, CrewTier.SOLDIER, R.string.lore_plague_doctor),
        a("outlaw", "The Outlaw", 0xFFC0562F, CrewTier.SOLDIER, R.string.lore_outlaw),
        a("arcane_mage", "Arcane Mage", 0xFF5B4BDB, CrewTier.SOLDIER, R.string.lore_arcane_mage),
        // Samurai
        a("ronin", "The Ronin", 0xFF2F8BFF, CrewTier.SAMURAI, R.string.lore_ronin),
        a("shadow_oni", "Shadow Oni", 0xFFE3162B, CrewTier.SAMURAI, R.string.lore_shadow_oni),
        a("dragon_lord", "Dragon Lord", 0xFFFF6A1A, CrewTier.SAMURAI, R.string.lore_dragon_lord),
        a("phoenix", "The Phoenix", 0xFFFF4E2A, CrewTier.SAMURAI, R.string.lore_phoenix),
        a("void_reaper", "Void Reaper", 0xFF6B2BB8, CrewTier.SAMURAI, R.string.lore_void_reaper),
        a("thunder_queen", "Thunder Queen", 0xFFA35CFF, CrewTier.SAMURAI, R.string.lore_thunder_queen),
        a("wolf_king", "Wolf King", 0xFF2A3F8F, CrewTier.SAMURAI, R.string.lore_wolf_king),
        a("lion_guard", "Lion Guard", 0xFFF2A23A, CrewTier.SAMURAI, R.string.lore_lion_guard),
        a("serpent_queen", "Serpent Queen", 0xFF18B36B, CrewTier.SAMURAI, R.string.lore_serpent_queen),
        a("bull_titan", "Bull Titan", 0xFFB8432E, CrewTier.SAMURAI, R.string.lore_bull_titan),
        // Shogun
        a("shogun", "The Shogun", 0xFFF2C230, CrewTier.SHOGUN, R.string.lore_shogun),
        a("iron_tyrant", "Iron Tyrant", 0xFFA3121F, CrewTier.SHOGUN, R.string.lore_iron_tyrant),
        a("star_knight", "Star Knight", 0xFF8A7CFF, CrewTier.SHOGUN, R.string.lore_star_knight),
        a("kraken_lord", "Kraken Lord", 0xFF0F7F86, CrewTier.SHOGUN, R.string.lore_kraken_lord),
        a("sun_warrior", "Sun Warrior", 0xFFFFD52E, CrewTier.SHOGUN, R.string.lore_sun_warrior),
        a("rakshasa", "Rakshasa", 0xFFB0217A, CrewTier.SHOGUN, R.string.lore_rakshasa),
        a("storm_jarl", "Storm Jarl", 0xFF3FD0FF, CrewTier.SHOGUN, R.string.lore_storm_jarl),
        a("gear_sentinel", "Gear Sentinel", 0xFF5FB3B3, CrewTier.SHOGUN, R.string.lore_gear_sentinel),
        a("garuda", "Garuda", 0xFFF59B23, CrewTier.SHOGUN, R.string.lore_garuda),
        a("ice_empress", "Ice Empress", 0xFFDDEBF5, CrewTier.SHOGUN, R.string.lore_ice_empress),
        // Legend
        a("eternal_emperor", "Eternal Emperor", 0xFFE8B630, CrewTier.LEGEND, R.string.lore_eternal_emperor),
        a("celestial", "The Celestial", 0xFFC38BFF, CrewTier.LEGEND, R.string.lore_celestial),
        a("leviathan", "Leviathan", 0xFF19C6FF, CrewTier.LEGEND, R.string.lore_leviathan),
        a("abyss_king", "Abyss King", 0xFF39E07A, CrewTier.LEGEND, R.string.lore_abyss_king),
        a("chronos", "Chronos", 0xFFC2873A, CrewTier.LEGEND, R.string.lore_chronos),
        a("archangel", "The Archangel", 0xFFFFF1C2, CrewTier.LEGEND, R.string.lore_archangel),
        a("shadow_emperor", "Shadow Emperor", 0xFF7B3BFF, CrewTier.LEGEND, R.string.lore_shadow_emperor),
        a("sky_dragon", "Sky Dragon", 0xFF3FCF9A, CrewTier.LEGEND, R.string.lore_sky_dragon),
        a("nova", "Nova", 0xFFFF5FA8, CrewTier.LEGEND, R.string.lore_nova),
        a("mizu_god", "Mizu, the Water God", 0xFF5FE8FF, CrewTier.LEGEND, R.string.lore_mizu_god)
    )

    /** Every avatar, paired 1:1 with Buddies.all by position. */
    val all: List<CrewAvatar> = list.mapIndexed { i, e ->
        CrewAvatar(e.id, Buddies.all.getOrNull(i)?.id ?: e.id, e.name, e.colour, e.tier, e.lore)
    }

    private val byBuddy = all.associateBy { it.buddyId }
    private val byAvatarId = all.associateBy { it.id }

    /** The avatar for a buddy. Every buddy has one (CrewAvatarsTest checks). */
    fun forBuddy(buddyId: String): CrewAvatar = byBuddy[buddyId] ?: all.first()

    fun byId(id: String): CrewAvatar? = byAvatarId[id]
}

/** The avatar that stands for [vessel]: the same buddy. */
val Vessel.crew: CrewAvatar get() = CrewAvatars.forBuddy(buddyId)

/** The avatar Home shows while the one it would show has no picture yet. */
const val STAND_IN_AVATAR = "ronin"

/**
 * The vessel (and so the avatar) Pro's Home fills: [shownVessel] once its avatar has a picture,
 * otherwise the stand-in ([STAND_IN_AVATAR]), so Home never shows an empty silhouette. As soon as
 * the real one's picture exists, Home shows it again. Only what's drawn changes: nothing is saved
 * or collected. [hasPicture] says whether an avatar's picture is in the app.
 */
fun AppData.homeVessel(hasPicture: (CrewAvatar) -> Boolean): Vessel = standInFor(shownVessel(), hasPicture)

/** [vessel], or the stand-in's while [vessel]'s avatar has no picture (see [homeVessel]). */
fun standInFor(vessel: Vessel, hasPicture: (CrewAvatar) -> Boolean): Vessel {
    if (hasPicture(vessel.crew)) return vessel
    val standIn = CrewAvatars.byId(STAND_IN_AVATAR)?.takeIf(hasPicture) ?: return vessel
    return Vessels.forBuddy(standIn.buddyId)
}
