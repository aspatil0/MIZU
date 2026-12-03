package com.devinetech.mizu.data

/*
 * What each buddy says when it's tapped on the island. DRAFT: three lines per buddy, for the
 * owner to rewrite. Kept in English for now, like buddy names and stories. Cute and kind, and
 * never about bodies, weight or health claims.
 */

/** One line a buddy can say. [draft] marks text that still needs a writer's pass. */
data class PersonalityLine(val textEn: String, val draft: Boolean = true)

private val LINES: Map<String, List<String>> = mapOf(
    "mizu" to listOf("Every sip makes this island sparkle!", "My goggles are for spotting water. And snacks.", "Race you to the shore!"),
    "botto" to listOf("I could build a pier from driftwood. Probably.", "Beep! Water levels: excellent.", "This bolt is called Gerald."),
    "pipko" to listOf("Zzzap! I'm charged up for today!", "My cheeks glow brighter when you drink.", "Let's light up the night!"),
    "rexi" to listOf("Wind me up and watch me splash!", "Rawr! That's dino for 'more water'.", "I'm small, but my stomps are mighty."),
    "hootini" to listOf("I predict a glass of water in your future.", "Hoo! Did you see that wave?", "Magic is just hydration with style."),
    "mochi" to listOf("I'm extra squishy after a good sip.", "Hug time? Hug time.", "This sand is almost as soft as me!"),
    "kenji" to listOf("A calm mind starts with one sip.", "Bamboo grows tall. So will this streak.", "Breathe in. Sip. Breathe out."),
    "kumo" to listOf("I'm a cloud, so I'm basically a water bottle.", "Floating is my favourite sport.", "Baa-utiful day, isn't it?"),
    "tako" to listOf("Eight arms, eight cups of water!", "Today's special: coconut water.", "Chef's tip: everything's better by the sea."),
    "sora" to listOf("I can see the whole island from up here!", "The wind says it's a great day.", "Let's fly a kite over the waves!"),
    "pebble" to listOf("I'm a rock. Rocks love the beach.", "I'll guard the sandcastle!", "Slow and steady fills the ocean."),
    "fizz" to listOf("Pop! Fizz! Splash!", "I'm bubbling with excitement!", "Water's my favourite flavour."),
    "nori" to listOf("Mrrp. The fish here are very polite.", "Napping in the sun is an art.", "I'll guard the pier. From a nap."),
    "bun" to listOf("Hop hop hooray for water!", "Soft, warm and happy. That's me!", "Want to share a picnic?"),
    "coco" to listOf("This island is my favourite shell.", "Pinch! That's a crab hug.", "I found a coconut! It's mine now."),
    "lumi" to listOf("I'll light the way to the shore.", "Twinkle twinkle, time to drink!", "The night sky and I are best friends."),
    "taro" to listOf("Slow sips are the best sips.", "My shell holds my boba. Obviously.", "Let's take the scenic route."),
    "zap" to listOf("Battery at one hundred percent!", "Recharging with a splash.", "Bzzt! You're doing great!"),
    "pudding" to listOf("Wobble wobble, I'm so happy!", "I jiggle when the waves come in.", "Sweet days are the best days."),
    "snowpuff" to listOf("Brr! Even I like a warm beach.", "Snowballs are just frozen sips.", "Can I build a sand-snowman?"),
    "chai" to listOf("Steep, sip, smile.", "A little dragon in a big teacup.", "Tea time is any time with friends."),
    "mango" to listOf("Squawk! Water, water, water!", "I'll repeat it: you're doing great!", "Smells like ripe mangoes and sea breeze."),
    "ollie" to listOf("Swim with me, the water's lovely!", "I know every wave by name.", "Otters hold hands. Want to?"),
    "pixel" to listOf("Boo! Did I scare you? No? Good.", "Achievement unlocked: beach day!", "My favourite level is this island."),
    "sprout" to listOf("I protect the garden, sword drawn!", "A little water and I grow brave.", "Every leaf counts."),
    "nimbus" to listOf("A spell for rain? Coming right up.", "I keep the ocean topped up. Mostly.", "Storm clouds are just shy."),
    "forge" to listOf("I'm inventing a better watering can.", "Clank! That's my happy sound.", "Every tool needs a little care."),
    "inspector_ink" to listOf("The case of the missing sip: solved!", "Clue: you looked thirsty.", "Elementary, my dear crewmate."),
    "raiko" to listOf("Ba-dum! That's the beat of the waves.", "Thunder's just the sky drumming.", "Let's make some noise at the bonfire!"),
    "kero" to listOf("Ribbit. I'm here, then I'm not.", "Ninja tip: stay hydrated.", "The lily pads miss me."),
    "ponpoko" to listOf("Was that leaf a boat? It's a secret.", "Hee hee, guess where I hid?", "Tricks are better with friends."),
    "yuki" to listOf("Snow fox, beach fox, same fox.", "My tails keep the sunshine in.", "Shhh, the waves are singing."),
    "kinmaru" to listOf("Good luck splashes everywhere!", "I swim upstream for fun.", "Make a wish on the waves."),
    "daru" to listOf("Knock me down, I bounce right back!", "Never give up, never dry up.", "One more sip, one more step."),
    "mecha_kenji" to listOf("System status: zen.", "Hydration protocol: complete.", "Beep. Bow. Sip."),
    "astro" to listOf("From space, this island looks perfect!", "One small sip for pup-kind.", "Houston, we have a beach day."),
    "glorp" to listOf("Glorp! Your planet's water is amazing!", "Take me to your sandcastle.", "On my planet we sip with three mouths."),
    "tsuki" to listOf("The moon pulls the tide just for us.", "I made rice cakes for the crew!", "Night swims are the dreamiest."),
    "sol" to listOf("Sunshine and a full ocean, perfect!", "Roar! That's my happy roar.", "Shade, please. And water."),
    "ember" to listOf("I'm warm, but I'm not hot-headed.", "Toasting marshmallows is my talent.", "A little sip keeps the spark going."),
    "blaze" to listOf("Rising and shining, every single day!", "I'm a phoenix. I always come back!", "Bonfire, anyone?"),
    "marina" to listOf("Ahoy! Fair winds today!", "I know all the best fishing spots.", "Anchors aweigh, sips away!"),
    "captain_flip" to listOf("Arr! The treasure is a full ocean!", "Flip flop, I don't stop!", "Hoist the sails, crew!"),
    "merlina" to listOf("Abracadabra, a sparkling sea!", "My hat is full of seashells.", "Purr-fect spell, if I say so."),
    "sir_prickle" to listOf("I shall defend this island!", "Spiky outside, soft inside.", "A knight never skips water."),
    "bjorn" to listOf("Ho! To the shores, crew!", "Small hamster, big adventure.", "Vikings love a good splash."),
    "masala" to listOf("Coconut chutney, anyone?", "A pinch of spice, a cup of water.", "The secret ingredient is friendship."),
    "sher" to listOf("Howzat! That's a full ocean!", "Six runs for every glass!", "Beach cricket after lunch?"),
    "gajju" to listOf("Dha dhin dhin dha! The waves keep time.", "My trunk is a built-in water spout.", "Let's play by the bonfire!"),
    "barish" to listOf("Rain dance? Rain dance!", "Monsoon is my favourite season.", "Puddles are tiny oceans."),
    "kettle" to listOf("Whistle! The chai is ready!", "Boiling with excitement!", "Two cups? Make it three."),
    "tiffin" to listOf("Lunch is served, in layers!", "I packed snacks for the beach.", "Clack clack, that's my lid saying hi."),
    "mor" to listOf("When it rains, I dance.", "Every feather is a little rainbow.", "Shall we dance by the waves?"),
    "ret" to listOf("I've seen deserts. This is better.", "Slow and steady, like the dunes.", "Water is treasure. You found it!"),
    "shila" to listOf("Quiet paws, big heart.", "The mountains say hello.", "I'll watch over the crew tonight."),
    "nebula" to listOf("The stars reflect in our ocean.", "Whale songs travel very far.", "Every sip makes a new star."),
    "quartz" to listOf("I sparkle more when the sun is out.", "Solid as a rock, gentle as a wave.", "Crystal clear water, crystal clear mind."),
    "tsuru" to listOf("Grace, patience, and a full ocean.", "A crane's wings carry good luck.", "Our island is golden today."),
    "aqua_rex" to listOf("The waves answer to me. Politely.", "Every river bows to this crew.", "A king protects his ocean."),
    "mizu_legend" to listOf("A legend is just many days in a row.", "The golden tide is rising!", "Together we're unstoppable.")
)

private val GENERIC = listOf(
    "I love it here!",
    "Splash! The water's perfect today.",
    "Thanks for keeping our ocean full."
)

/** Three things [id] says on the island. */
fun personalityLines(id: String): List<PersonalityLine> = (LINES[id] ?: GENERIC).map { PersonalityLine(it) }

/** Every buddy with its own lines, for the tests. */
internal val buddiesWithLines: Set<String> get() = LINES.keys
