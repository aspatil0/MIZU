package com.devinetech.mizu.data

import androidx.annotation.DrawableRes
import com.devinetech.mizu.R

enum class Rarity(val label: String) { COMMON("Common"), RARE("Rare"), EPIC("Epic"), LEGENDARY("Legendary") }

/**
 * One collectible buddy.
 *
 * @param id saved in the user's data, so it must never change.
 * @param art a 100 × 120 VectorDrawable. Named groups in it drive the expressions (see README).
 * If there's a picture called `drawable-nodpi/char_<id>.webp`, the app shows that instead.
 * @param accent ARGB colour used for backgrounds and highlights.
 * @param streakDays for Legendary buddies only: the streak that unlocks them.
 */
class Buddy(
    val id: String,
    val name: String,
    val vibe: String,
    val rarity: Rarity,
    val accent: Long,
    @DrawableRes val art: Int,
    val story: String,
    val streakDays: Int? = null
)

object Buddies {

    /**
     * Every buddy, in crew order. Daily buddies appear in this order. To add one, put its art
     * in `res/drawable/buddy_<id>.xml` and add a line here.
     */
    val all: List<Buddy> = listOf(
        Buddy("mizu", "Mizu", "Droplet samurai", Rarity.COMMON, 0xFF4FCBEF, R.drawable.buddy_mizu,
            "Mizu fell from the very first raincloud and has been guarding thirsty travellers ever since."),
        Buddy("botto", "Botto", "Gadget robot", Rarity.COMMON, 0xFF63D6B4, R.drawable.buddy_botto,
            "Botto can fix anything with one wrench, except the habit of naming every single bolt."),
        Buddy("pipko", "Pipko", "Spark hamster", Rarity.COMMON, 0xFFF2936B, R.drawable.buddy_pipko,
            "Pipko powers a whole treehouse with cheek static and shares the glow with everyone."),
        Buddy("rexi", "Rexi", "Wind-up dino", Rarity.COMMON, 0xFF3FC1B0, R.drawable.buddy_rexi,
            "Three turns of the key and Rexi is off, usually in the wrong direction and always delighted."),
        Buddy("hootini", "Hootini", "Wizard owl", Rarity.RARE, 0xFF9A78E8, R.drawable.buddy_hootini,
            "Hootini spent a hundred nights perfecting a potion. It turned out to be very good water."),
        Buddy("mochi", "Mochi", "Squishy dumpling", Rarity.COMMON, 0xFFFFA5C8, R.drawable.buddy_mochi,
            "Mochi gives the softest hugs in the valley. Please return Mochi to its original shape afterwards."),
        Buddy("kenji", "Kenji", "Samurai panda", Rarity.RARE, 0xFF6F93DE, R.drawable.buddy_kenji,
            "Kenji trains with a bamboo sword at dawn, then eats half of it at breakfast."),
        Buddy("kumo", "Kumo", "Cloud sheep", Rarity.COMMON, 0xFFB9D4FF, R.drawable.buddy_kumo,
            "Count on Kumo to help you sleep, and to drift off first."),
        Buddy("tako", "Tako", "Octopus chef", Rarity.COMMON, 0xFFFF7668, R.drawable.buddy_tako,
            "With eight arms, Tako can stir, chop, taste, plate and wave hello all at once."),
        Buddy("sora", "Sora", "Kite bird", Rarity.COMMON, 0xFF4BB4F5, R.drawable.buddy_sora,
            "Sora's string snapped one windy day, and the best adventure ever began."),
        Buddy("pebble", "Pebble", "Rock golem kid", Rarity.RARE, 0xFF93A4C2, R.drawable.buddy_pebble,
            "Pebble waited two hundred years for that flower to bloom and says it was worth it."),
        Buddy("fizz", "Fizz", "Soda sprite", Rarity.COMMON, 0xFF8BE04E, R.drawable.buddy_fizz,
            "Fizz giggles in bubbles. One good joke can tickle noses across a whole picnic."),
        Buddy("nori", "Nori", "Sushi cat", Rarity.COMMON, 0xFFFF8A5C, R.drawable.buddy_nori,
            "Nori rolls up for naps in perfect portions and wakes only for the scent of fresh rice."),
        Buddy("bun", "Bun", "Bao bunny", Rarity.COMMON, 0xFFDDA066, R.drawable.buddy_bun,
            "Bun lives in the cosiest basket on the street and always saves you a warm seat."),
        Buddy("coco", "Coco", "Coconut crab", Rarity.COMMON, 0xFFFF6F4E, R.drawable.buddy_coco,
            "Coco found half a coconut, called it a helmet and became captain of the beach."),
        Buddy("lumi", "Lumi", "Firefly", Rarity.RARE, 0xFFD9F24F, R.drawable.buddy_lumi,
            "When the lanterns went out, Lumi led the whole village home, one tiny flash at a time."),
        Buddy("taro", "Taro", "Boba turtle", Rarity.COMMON, 0xFFB79BEA, R.drawable.buddy_taro,
            "Taro is never in a hurry. Good things, like the last pearl, take time."),
        Buddy("zap", "Zap", "Battery bot", Rarity.RARE, 0xFFFFE14A, R.drawable.buddy_zap,
            "Zap runs on sunshine and encouragement, and gives both back at double voltage."),
        Buddy("pudding", "Pudding", "Flan slime", Rarity.COMMON, 0xFFFFD977, R.drawable.buddy_pudding,
            "Pudding wobbles when happy, wobbles when nervous, and wobbles right now."),
        Buddy("snowpuff", "Snowpuff", "Yeti cub", Rarity.EPIC, 0xFF7CB9F0, R.drawable.buddy_snowpuff,
            "Climbers tell tales of a giant on the peak. It's only Snowpuff, asking to play."),
        Buddy("chai", "Chai", "Teacup dragon", Rarity.RARE, 0xFFE8A15C, R.drawable.buddy_chai,
            "Chai guards no gold, just one perfect cup, kept warm with the gentlest fire."),
        Buddy("mango", "Mango", "Orchard parrot", Rarity.COMMON, 0xFFFFC23D, R.drawable.buddy_mango,
            "Mango knows forty words, and thirty-nine of them mean \"ripe\"."),
        Buddy("ollie", "Ollie", "River otter", Rarity.COMMON, 0xFFFF6F7D, R.drawable.buddy_ollie,
            "Ollie swims like a champion and still wears the ring, because it's a very good ring."),
        Buddy("pixel", "Pixel", "8-bit ghost", Rarity.RARE, 0xFFA58CFF, R.drawable.buddy_pixel,
            "Pixel lives in an old arcade machine and cheers for every player, even at game over."),
        Buddy("sprout", "Sprout", "Seedling knight", Rarity.COMMON, 0xFF63C764, R.drawable.buddy_sprout,
            "The smallest knight in the garden made the biggest promise: no plant gets left behind."),
        Buddy("nimbus", "Nimbus", "Rain wizard", Rarity.RARE, 0xFF4C7DE0, R.drawable.buddy_nimbus,
            "Nimbus can call a storm, but mostly sends light drizzle to people who forgot their flowers."),
        Buddy("forge", "Forge", "Armoured inventor", Rarity.EPIC, 0xFF2FA7A0, R.drawable.buddy_forge,
            "Forge built the suit from scrap and bright ideas. It steams a little. That's a feature."),
        Buddy("inspector_ink", "Inspector Ink", "Hooded detective", Rarity.EPIC, 0xFF7D6BE0, R.drawable.buddy_inspector_ink,
            "Inspector Ink's glowing quill writes only what's true, and it has solved every missing-sock case."),
        Buddy("raiko", "Raiko", "Thunder drummer", Rarity.EPIC, 0xFF2FA3A0, R.drawable.buddy_raiko,
            "That rumble over the hills is Raiko practising. The neighbours say it's getting much better."),
        Buddy("kero", "Kero", "Ninja frog", Rarity.RARE, 0xFF79D25C, R.drawable.buddy_kero,
            "Kero moves without a ripple. The surprise croak at the end still needs work."),
        Buddy("ponpoko", "Ponpoko", "Trickster tanuki", Rarity.COMMON, 0xFFC08E63, R.drawable.buddy_ponpoko,
            "With one magic leaf Ponpoko can become anything, so why does every disguise have a tail?"),
        Buddy("yuki", "Yuki", "Snow fox spirit", Rarity.EPIC, 0xFF8FD3FF, R.drawable.buddy_yuki,
            "Yuki's blue flames never burn. They only light the way for someone walking home in the snow."),
        Buddy("kinmaru", "Kinmaru", "Lucky koi", Rarity.RARE, 0xFFFF9A4A, R.drawable.buddy_kinmaru,
            "Kinmaru swims up the waterfall a little further every day. Today is a good day to try again."),
        Buddy("daru", "Daru", "Never-give-up daruma", Rarity.COMMON, 0xFFE8484F, R.drawable.buddy_daru,
            "Knock Daru over seven times and Daru will get up eight."),
        Buddy("mecha_kenji", "Mecha-Kenji", "Robot samurai", Rarity.LEGENDARY, 0xFF5CF2FF, R.drawable.buddy_mecha_kenji,
            "Kenji's loyal friend, built for the hardest battles and programmed to bow first.", streakDays = 21),
        Buddy("astro", "Astro", "Astronaut pup", Rarity.RARE, 0xFF4FC3F0, R.drawable.buddy_astro,
            "Astro sniffed all the way to the Moon and brought back one rock. It was the best rock."),
        Buddy("glorp", "Glorp", "Friendly alien", Rarity.COMMON, 0xFFF28CCB, R.drawable.buddy_glorp,
            "Glorp came to study Earth, found out about snacks and cancelled the trip home."),
        Buddy("tsuki", "Tsuki", "Moon rabbit", Rarity.RARE, 0xFFB79CFF, R.drawable.buddy_tsuki,
            "On full-moon nights Tsuki makes sweet rice cakes, always one more than there are guests."),
        Buddy("sol", "Sol", "Sun lion", Rarity.EPIC, 0xFFFFB03D, R.drawable.buddy_sol,
            "When Sol yawns, the sun comes up. Sol would like everyone to stop asking for five more minutes."),
        Buddy("ember", "Ember", "Dragon whelp", Rarity.EPIC, 0xFFE0607A, R.drawable.buddy_ember,
            "Ember's first flame was the size of a candle, just right for a birthday cake."),
        Buddy("blaze", "Blaze", "Phoenix chick", Rarity.LEGENDARY, 0xFFFF7A3D, R.drawable.buddy_blaze,
            "Blaze hatches only for those who keep a flame alive for seven days in a row.", streakDays = 7),
        Buddy("marina", "Marina", "Sailor seal", Rarity.COMMON, 0xFF8FB3DA, R.drawable.buddy_marina,
            "Marina knows every harbour by its smell and every starfish by its name."),
        Buddy("captain_flip", "Captain Flip", "Pirate penguin", Rarity.RARE, 0xFFD8506E, R.drawable.buddy_captain_flip,
            "Captain Flip searched the seven seas for treasure and found something better: cold, clear water."),
        Buddy("merlina", "Merlina", "Wizard cat", Rarity.EPIC, 0xFFD65CA4, R.drawable.buddy_merlina,
            "Merlina's crystal ball shows the future. It's mostly naps, and Merlina approves."),
        Buddy("sir_prickle", "Sir Prickle", "Hedgehog knight", Rarity.RARE, 0xFFC08A68, R.drawable.buddy_sir_prickle,
            "Sir Prickle is brave, loyal and gallant, and is working very hard on hugs."),
        Buddy("bjorn", "Bjorn", "Viking hamster", Rarity.RARE, 0xFFF2A33D, R.drawable.buddy_bjorn,
            "Bjorn sailed a walnut shell across the great puddle, and the songs about it are very loud."),
        Buddy("masala", "Masala", "Chef bear", Rarity.COMMON, 0xFFFF9A2E, R.drawable.buddy_masala,
            "Masala's secret ingredient is sitting down and enjoying the meal together."),
        Buddy("sher", "Sher", "Tiger cricketer", Rarity.RARE, 0xFFFFA245, R.drawable.buddy_sher,
            "Last ball, six to win: Sher takes a sip of water, smiles, and swings."),
        Buddy("gajju", "Gajju", "Tabla elephant", Rarity.RARE, 0xFF93A6DC, R.drawable.buddy_gajju,
            "When Gajju plays, even the monsoon keeps time. Gajju never forgets a rhythm."),
        Buddy("barish", "Barish", "Monsoon frog", Rarity.COMMON, 0xFFFFD23F, R.drawable.buddy_barish,
            "Barish waits all year for the first rain, then stands in it and grins for hours."),
        Buddy("kettle", "Kettle", "Chai robot", Rarity.RARE, 0xFFE8875A, R.drawable.buddy_kettle,
            "Kettle whistles only when it's happy. The station platform hasn't been quiet in years."),
        Buddy("tiffin", "Tiffin", "Lunchbox bot", Rarity.COMMON, 0xFF4FC5B8, R.drawable.buddy_tiffin,
            "Three tiers, three surprises. Tiffin has never been late for lunch."),
        Buddy("mor", "Mor", "Peacock dancer", Rarity.EPIC, 0xFF3FA0E8, R.drawable.buddy_mor,
            "At the first clap of thunder Mor opens every feather, and the whole forest stops to watch."),
        Buddy("ret", "Ret", "Desert camel", Rarity.COMMON, 0xFFE3B272, R.drawable.buddy_ret,
            "Ret crosses the dunes by starlight and knows that a steady pace beats a fast start."),
        Buddy("shila", "Shila", "Snow leopard", Rarity.EPIC, 0xFFA9C8F2, R.drawable.buddy_shila,
            "Few ever see Shila on the high peaks. Those who do say the mountain winked at them."),
        Buddy("nebula", "Nebula", "Galaxy whale", Rarity.LEGENDARY, 0xFF9B7CFF, R.drawable.buddy_nebula,
            "Nebula sings between the stars. Fourteen days of patience brings the song close enough to hear.",
            streakDays = 14),
        Buddy("quartz", "Quartz", "Crystal golem", Rarity.EPIC, 0xFFE58AE8, R.drawable.buddy_quartz,
            "Quartz grew one tiny facet a day, and now the whole cave shines."),
        Buddy("tsuru", "Tsuru", "Golden crane shogun", Rarity.LEGENDARY, 0xFFFFC93F, R.drawable.buddy_tsuru,
            "It takes a thousand folds to make a crane like Tsuru, or thirty days that never skipped a beat.",
            streakDays = 30),
        Buddy("aqua_rex", "Aqua Rex", "Water dragon king", Rarity.LEGENDARY, 0xFF20B5C9, R.drawable.buddy_aqua_rex,
            "Every river bows to Aqua Rex. Aqua Rex bows to anyone who keeps going for forty-five days.",
            streakDays = 45),
        Buddy("mizu_legend", "Mizu Legend", "Golden guardian", Rarity.LEGENDARY, 0xFFFFD35C, R.drawable.buddy_mizu_legend,
            "One small droplet kept a promise for sixty days, and the sky gave it golden armour.",
            streakDays = 60)
    )

    private val ids = all.associateBy { it.id }

    /** Found by finishing a day's water goal, one after another. */
    val daily: List<Buddy> = all.filter { it.streakDays == null }

    /** Found only by reaching a streak. */
    val legendary: List<Buddy> = all.filter { it.streakDays != null }.sortedBy { it.streakDays }

    /** Falls back to Mizu, so a save that mentions an unknown buddy still opens. */
    fun byId(id: String): Buddy = ids[id] ?: all.first()
}
