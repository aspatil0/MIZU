package com.devinetech.mizu.data

/*
 * The Mizu Crew: Pro's crystal avatars. One for each buddy, in the buddies' order, so collecting a
 * buddy collects its avatar and its vessel: progress is shared, and nothing new is saved.
 *
 * Each avatar's picture is res/drawable-nodpi/crew_<id>.webp, made from
 * tools/art/crew/crew_<id>.png by tools/art/convert_images.py. Until a picture exists, Pro shows
 * the buddy's vessel instead. Never change an id: the picture is found by it.
 */

/**
 * One crystal avatar. [colour] is its signature colour (ARGB), used for the glow behind it.
 * [buddyId] is the buddy it stands for in Playful. [golden] ones are drawn in a gold skin: the
 * rare collection (see [CrewAvatars.GOLDEN]).
 */
class CrewAvatar(val id: String, val buddyId: String, val name: String, val colour: Long, val golden: Boolean = false)

object CrewAvatars {

    /** id, name and signature colour, in the buddies' order (CrewAvatarsTest checks the count). */
    private val list = listOf(
        Triple("cadet", "Cadet", 0xFF5B8DEF),
        Triple("scout", "Scout", 0xFF4CAF7A),
        Triple("squire", "Squire", 0xFF9AA7B8),
        Triple("pilot", "Pilot", 0xFF4FA3E0),
        Triple("diver", "Diver", 0xFF1FB5C9),
        Triple("voyager", "Voyager", 0xFF3D7BD9),
        Triple("archer", "Archer", 0xFF6DBE45),
        Triple("monk", "Monk", 0xFFF2A33A),
        Triple("sailor", "Sailor", 0xFF2E86DE),
        Triple("miner", "Miner", 0xFFC98B4B),
        Triple("spartan", "Spartan", 0xFFD64541),
        Triple("raider", "Raider", 0xFFB0703C),
        Triple("gladiator", "Gladiator", 0xFFC9A227),
        Triple("mavla", "Mavla", 0xFFF08A24),
        Triple("shinobi", "Shinobi", 0xFF6C5CE7),
        Triple("paladin", "Paladin", 0xFFF5D76E),
        Triple("musketeer", "Musketeer", 0xFF3B5BDB),
        Triple("centurion", "Centurion", 0xFFC0392B),
        Triple("nomad", "Nomad", 0xFFD9A066),
        Triple("rana", "Rana", 0xFFE8913A),
        Triple("cyber_ronin", "Cyber Ronin", 0xFF00E5FF),
        Triple("mech_pilot", "Mech Pilot", 0xFFFF8C1A),
        Triple("frost_wraith", "Frost Wraith", 0xFF9FE7FF),
        Triple("desert_king", "Desert King", 0xFFE0B04F),
        Triple("eagle_warrior", "Eagle Warrior", 0xFFC97B2B),
        Triple("sea_warden", "Sea Warden", 0xFF0FA3B1),
        Triple("sniper", "Sniper", 0xFF7FA36A),
        Triple("plague_doctor", "Plague Doctor", 0xFF8E6BD1),
        Triple("outlaw", "Outlaw", 0xFFB5623A),
        Triple("arcane_mage", "Arcane Mage", 0xFF9B59FF),
        Triple("ronin", "Ronin", 0xFF3DA9FF),
        Triple("shadow_oni", "Shadow Oni", 0xFFE53950),
        Triple("dragon_lord", "Dragon Lord", 0xFFFF5A36),
        Triple("phoenix", "Phoenix", 0xFFFF7A1A),
        Triple("void_reaper", "Void Reaper", 0xFF8A4DFF),
        Triple("thunder_queen", "Thunder Queen", 0xFFFFD23F),
        Triple("wolf_king", "Wolf King", 0xFF8FA6C4),
        Triple("lion_guard", "Lion Guard", 0xFFE6A23C),
        Triple("serpent_queen", "Serpent Queen", 0xFF2ECC71),
        Triple("bull_titan", "Bull Titan", 0xFFD0453A),
        Triple("shogun", "Shogun", 0xFFD4AF37),
        Triple("iron_tyrant", "Iron Tyrant", 0xFF95A5A6),
        Triple("star_knight", "Star Knight", 0xFFB8C6FF),
        Triple("kraken_lord", "Kraken Lord", 0xFF16A085),
        Triple("sun_warrior", "Sun Warrior", 0xFFFFB300),
        Triple("rakshasa", "Rakshasa", 0xFFE0661A),
        Triple("storm_jarl", "Storm Jarl", 0xFF5DADE2),
        Triple("gear_sentinel", "Gear Sentinel", 0xFFCD7F32),
        Triple("garuda", "Garuda", 0xFFF39C12),
        Triple("ice_empress", "Ice Empress", 0xFFA8E6FF),
        Triple("eternal_emperor", "Eternal Emperor", 0xFFFFD700),
        Triple("celestial", "Celestial", 0xFFE0C3FC),
        Triple("leviathan", "Leviathan", 0xFF1ABC9C),
        Triple("abyss_king", "Abyss King", 0xFF6A5AE0),
        Triple("chronos", "Chronos", 0xFFC8A951),
        Triple("archangel", "Archangel", 0xFFFFF4C2),
        Triple("shadow_emperor", "Shadow Emperor", 0xFFC2334D),
        Triple("sky_dragon", "Sky Dragon", 0xFF48C9F0),
        Triple("nova", "Nova", 0xFFFF6FD8),
        Triple("mizu_god", "Mizu God", 0xFF5CE1FF)
    )

    /** How many avatars are golden. */
    const val GOLDEN = 12

    /**
     * The golden ones, by buddy: every Legendary, then the last Epics in crew order (the later a
     * buddy comes, the longer it takes to meet) until there are [GOLDEN]. Worked out from rarity,
     * so it follows the buddies and is never saved.
     */
    private val goldenBuddies: Set<String> = run {
        val legendary = Buddies.all.filter { it.rarity == Rarity.LEGENDARY }.map { it.id }
        val epic = Buddies.all.filter { it.rarity == Rarity.EPIC }.map { it.id }
        (legendary + epic.takeLast((GOLDEN - legendary.size).coerceAtLeast(0))).toSet()
    }

    /** Every avatar, paired 1:1 with Buddies.all by position. */
    val all: List<CrewAvatar> = list.mapIndexed { i, (id, name, colour) ->
        val buddy = Buddies.all.getOrNull(i)?.id ?: id
        CrewAvatar(id, buddy, name, colour, golden = buddy in goldenBuddies)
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
