package com.devinetech.mizu.data

import java.text.Normalizer
import java.util.Locale
import kotlin.math.roundToInt

/*
 * The quick-add foods, in one table so they're easy to edit. Nothing here is saved: a logged
 * meal keeps its own name, calories and protein, so changing a value never changes the past.
 *
 * Every value is approximate, for one usual home portion. Real recipes vary a lot, especially
 * with oil, ghee, sugar and portion size. They're rounded estimates for typical recipes, in the
 * range of public nutrition tables such as ICMR-NIN's Indian Food Composition Tables (2017) and
 * USDA FoodData Central. They haven't each been checked against one source, so please review them.
 */

/** A home measure. [label] is one of it, and [plural] is two or more. */
enum class Portion(val label: String, val plural: String) {
    KATORI("katori", "katoris"),
    PLATE("plate", "plates"),
    PIECE("piece", "pieces"),
    ROTI("roti", "rotis"),
    LADLE("ladle", "ladles"),
    GLASS("glass", "glasses")
}

enum class Region(val label: String) {
    EVERYDAY("Everyday"),
    MAHARASHTRIAN("Maharashtrian"),
    NORTH("North"),
    SOUTH("South"),
    GUJARATI("Gujarati"),
    BENGALI("Bengali"),
    STREET("Street food"),
    SNACKS("Snacks"),
    SWEETS("Sweets"),
    FRUITS("Fruits")
}

/**
 * One food, per one [portion].
 *
 * @param aliases other spellings and names people search for, in English, Hindi or Marathi,
 * written in Latin or Devanagari letters.
 */
class Food(
    val id: String,
    val name: String,
    val region: Region,
    val portion: Portion,
    val kcal: Int,
    val proteinG: Int,
    val aliases: List<String> = emptyList()
)

private fun food(
    id: String, name: String, region: Region, portion: Portion, kcal: Int, protein: Int, vararg aliases: String
) = Food(id, name, region, portion, kcal, protein, aliases.toList())

private val E = Region.EVERYDAY
private val MH = Region.MAHARASHTRIAN
private val N = Region.NORTH
private val S = Region.SOUTH
private val GJ = Region.GUJARATI
private val BN = Region.BENGALI
private val ST = Region.STREET
private val SN = Region.SNACKS
private val SW = Region.SWEETS
private val FR = Region.FRUITS
private val KATORI = Portion.KATORI
private val PLATE = Portion.PLATE
private val PIECE = Portion.PIECE
private val ROTI = Portion.ROTI
private val LADLE = Portion.LADLE
private val GLASS = Portion.GLASS

/** Ids must be unique. Add foods freely, and fix any value that looks wrong. */
val FOODS: List<Food> = listOf(
    // ---------------------------------------------------------------- everyday
    food("roti", "Roti", E, ROTI, 100, 3, "chapati", "chapatti", "phulka", "fulka", "poli", "polya", "रोटी", "चपाती", "पोळी", "फुलका"),
    food("roti_ghee", "Roti with ghee", E, ROTI, 140, 3, "ghee chapati", "tup poli", "घी रोटी"),
    food("rice", "Plain rice", E, KATORI, 200, 4, "chawal", "chaval", "bhaat", "bhat", "steamed rice", "चावल", "भात"),
    food("jeera_rice", "Jeera rice", E, KATORI, 250, 4, "cumin rice", "जीरा राइस"),
    food("dal", "Dal", E, KATORI, 150, 8, "daal", "toor dal", "arhar dal", "varan", "दाल", "डाळ", "वरण"),
    food("dal_tadka", "Dal tadka", E, KATORI, 190, 9, "dal fry", "tadka dal", "दाल तड़का"),
    food("mixed_sabzi", "Mixed veg sabzi", E, KATORI, 150, 4, "sabji", "subzi", "bhaji", "mix veg", "सब्जी", "भाजी"),
    food("aloo_sabzi", "Aloo sabzi", E, KATORI, 180, 3, "batata bhaji", "aloo bhaji", "potato sabzi", "आलू सब्जी", "बटाटा भाजी"),
    food("bhindi", "Bhindi fry", E, KATORI, 160, 3, "bhendi", "okra", "lady finger", "भिंडी", "भेंडी"),
    food("paneer_bhurji", "Paneer bhurji", E, KATORI, 280, 16, "paneer", "पनीर भुर्जी"),
    food("curd", "Curd", E, KATORI, 100, 5, "dahi", "yogurt", "दही"),
    food("raita", "Raita", E, KATORI, 90, 4, "boondi raita", "रायता"),
    food("salad", "Green salad", E, KATORI, 30, 1, "kachumber", "koshimbir", "salad", "सलाद", "कोशिंबीर"),
    food("papad", "Papad", E, PIECE, 40, 2, "papadum", "poppadom", "पापड़", "पापड"),
    food("boiled_egg", "Boiled egg", E, PIECE, 78, 6, "egg", "anda", "ande", "अंडा", "अंडे"),
    food("omelette", "Omelette (2 eggs)", E, PIECE, 180, 12, "omlet", "egg omelette", "आमलेट", "ऑम्लेट"),
    food("egg_curry", "Egg curry", E, KATORI, 220, 13, "anda curry", "अंडा करी"),
    food("chicken_curry", "Chicken curry", E, KATORI, 280, 24, "chicken", "murgh", "चिकन"),
    food("fish_fry", "Fish fry", E, PIECE, 180, 18, "fish", "machhi", "मछली", "मासे"),
    food("sprouts", "Sprouts salad", E, KATORI, 120, 8, "moong sprouts", "ankurit", "मोड आलेले"),
    food("oats", "Oats", E, KATORI, 160, 6, "oatmeal", "porridge", "ओट्स"),
    food("bread", "Bread slice", E, PIECE, 75, 3, "pav", "toast", "ब्रेड"),
    food("bread_butter", "Bread with butter", E, PIECE, 115, 3, "butter toast", "bread butter"),
    food("protein_shake", "Protein shake", E, GLASS, 150, 24, "whey", "protein"),
    food("banana_shake", "Banana milkshake", E, GLASS, 250, 8, "milkshake", "shake", "केला शेक"),

    // ---------------------------------------------------------------- Maharashtrian
    food("misal_pav", "Misal pav", MH, PLATE, 450, 15, "misal", "missal", "मिसळ", "मिसळ पाव"),
    food("poha", "Poha", MH, PLATE, 270, 5, "pohe", "kanda pohe", "batata pohe", "पोहे", "पोहा"),
    food("sabudana_khichdi", "Sabudana khichdi", MH, PLATE, 400, 6, "sabudana", "sago khichdi", "साबुदाणा खिचडी", "साबूदाना खिचड़ी"),
    food("puran_poli", "Puran poli", MH, PIECE, 300, 7, "puranpoli", "holige", "obbattu", "पुरणपोळी"),
    food("thalipeeth", "Thalipeeth", MH, PIECE, 220, 6, "thalipith", "थालीपीठ"),
    food("bhakri", "Jowar bhakri", MH, ROTI, 150, 4, "bhakri", "jowar roti", "jolada rotti", "भाकरी", "ज्वारी भाकरी"),
    food("zunka_bhakri", "Zunka bhakri", MH, PLATE, 380, 12, "jhunka", "zunka", "झुणका भाकर"),
    food("pithla", "Pithla", MH, KATORI, 180, 8, "pithle", "पिठलं", "पिठले"),
    food("varan_bhaat", "Varan bhaat", MH, PLATE, 330, 11, "varan bhat", "dal rice", "वरण भात"),
    food("amti", "Amti", MH, LADLE, 70, 3, "aamti", "katachi amti", "आमटी"),
    food("usal", "Matki usal", MH, KATORI, 200, 10, "usal", "matki", "उसळ", "मटकी उसळ"),
    food("masale_bhaat", "Masale bhaat", MH, PLATE, 350, 7, "masala bhat", "मसाले भात"),
    food("bharli_vangi", "Bharli vangi", MH, KATORI, 220, 5, "stuffed brinjal", "bharwa baingan", "भरली वांगी"),
    food("kothimbir_vadi", "Kothimbir vadi", MH, PIECE, 60, 2, "kothimbir wadi", "कोथिंबीर वडी"),
    food("sabudana_vada", "Sabudana vada", MH, PIECE, 150, 2, "sabudana wada", "साबुदाणा वडा"),
    food("kolhapuri_chicken", "Kolhapuri chicken", MH, KATORI, 320, 26, "tambda rassa", "कोल्हापुरी चिकन"),
    food("fish_curry_rice", "Fish curry rice", MH, PLATE, 450, 25, "konkani fish curry", "malvani", "मासे भात"),

    // ---------------------------------------------------------------- North
    food("rajma_chawal", "Rajma chawal", N, PLATE, 450, 14, "rajma rice", "rajma", "राजमा चावल"),
    food("chole_bhature", "Chole bhature", N, PLATE, 600, 15, "chhole bhature", "chole bhatura", "छोले भटूरे"),
    food("chole", "Chole", N, KATORI, 220, 9, "chhole", "chana masala", "छोले"),
    food("aloo_paratha", "Aloo paratha", N, PIECE, 290, 6, "aaloo paratha", "alu paratha", "आलू पराठा"),
    food("paratha", "Plain paratha", N, PIECE, 230, 5, "parantha", "parotha", "पराठा"),
    food("paneer_paratha", "Paneer paratha", N, PIECE, 320, 12, "पनीर पराठा"),
    food("gobi_paratha", "Gobi paratha", N, PIECE, 260, 6, "cauliflower paratha", "गोभी पराठा"),
    food("paneer_butter_masala", "Paneer butter masala", N, KATORI, 350, 14, "butter paneer", "paneer makhani", "पनीर बटर मसाला"),
    food("palak_paneer", "Palak paneer", N, KATORI, 270, 13, "saag paneer", "पालक पनीर"),
    food("matar_paneer", "Matar paneer", N, KATORI, 280, 12, "mutter paneer", "मटर पनीर"),
    food("kadhi_chawal", "Kadhi chawal", N, PLATE, 400, 10, "kadhi rice", "kadhi pakora", "कढ़ी चावल"),
    food("aloo_gobi", "Aloo gobi", N, KATORI, 160, 4, "आलू गोभी"),
    food("baingan_bharta", "Baingan bharta", N, KATORI, 150, 3, "vangyache bharit", "bharit", "बैंगन भर्ता", "भरीत"),
    food("dal_makhani", "Dal makhani", N, KATORI, 280, 10, "maa ki dal", "दाल मखनी"),
    food("butter_chicken", "Butter chicken", N, KATORI, 400, 25, "murgh makhani", "बटर चिकन"),
    food("naan", "Naan", N, PIECE, 260, 8, "nan", "नान"),
    food("butter_naan", "Butter naan", N, PIECE, 310, 8, "बटर नान"),
    food("puri", "Puri", N, PIECE, 100, 2, "poori", "पूरी", "पुरी"),
    food("pulao", "Veg pulao", N, KATORI, 250, 5, "pulav", "pilaf", "पुलाव"),
    food("veg_biryani", "Veg biryani", N, PLATE, 450, 9, "biriyani", "veg biriyani", "बिरयानी"),
    food("khichdi", "Khichdi", N, KATORI, 220, 8, "khichri", "khichadi", "खिचड़ी", "खिचडी"),
    food("dal_baati", "Dal baati", N, PLATE, 600, 15, "dal bati", "dal baati churma", "दाल बाटी"),
    food("litti_chokha", "Litti chokha", N, PLATE, 420, 12, "litti", "लिट्टी चोखा"),
    food("sattu", "Sattu sharbat", N, GLASS, 180, 8, "sattu drink", "सत्तू"),

    // ---------------------------------------------------------------- South
    food("idli", "Idli", S, PIECE, 40, 2, "iddli", "idly", "इडली"),
    food("plain_dosa", "Plain dosa", S, PIECE, 170, 4, "dosai", "dose", "डोसा"),
    food("masala_dosa", "Masala dosa", S, PIECE, 350, 7, "masala dosai", "मसाला डोसा"),
    food("rava_dosa", "Rava dosa", S, PIECE, 220, 4, "rava dosai", "रवा डोसा"),
    food("uttapam", "Uttapam", S, PIECE, 220, 6, "uthappam", "उत्तपम"),
    food("medu_vada", "Medu vada", S, PIECE, 140, 4, "vadai", "uddina vada", "मेदू वडा"),
    food("pongal", "Pongal", S, KATORI, 250, 7, "ven pongal", "khara pongal", "पोंगल"),
    food("upma", "Upma", S, KATORI, 250, 6, "uppit", "upit", "uppittu", "उपमा", "उप्पीट"),
    food("sambar", "Sambar", S, LADLE, 65, 3, "saambar", "sambhar", "सांबार", "सांभर"),
    food("rasam", "Rasam", S, LADLE, 25, 1, "saaru", "रसम"),
    food("coconut_chutney", "Coconut chutney", S, KATORI, 100, 2, "chutney", "nariyal chutney", "नारळ चटणी"),
    food("curd_rice", "Curd rice", S, KATORI, 220, 6, "thayir sadam", "dahi chawal", "dahi bhat", "दही भात"),
    food("lemon_rice", "Lemon rice", S, KATORI, 250, 4, "chitranna", "nimbu rice"),
    food("bisi_bele_bath", "Bisi bele bath", S, KATORI, 300, 9, "bisibelebath"),
    food("appam", "Appam", S, PIECE, 120, 2, "aappam"),
    food("puttu", "Puttu", S, PIECE, 200, 4),
    food("avial", "Avial", S, KATORI, 180, 4, "aviyal"),
    food("pesarattu", "Pesarattu", S, PIECE, 200, 9, "moong dosa"),
    food("neer_dosa", "Neer dosa", S, PIECE, 70, 1, "nir dosa"),
    food("ragi_mudde", "Ragi mudde", S, PIECE, 200, 5, "ragi ball", "nachni", "नाचणी"),
    food("kerala_parotta", "Kerala parotta", S, PIECE, 280, 5, "malabar parotta", "porotta"),
    food("chicken_biryani", "Chicken biryani", S, PLATE, 550, 25, "hyderabadi biryani", "biriyani", "चिकन बिरयानी"),
    food("ragi_malt", "Ragi malt", S, GLASS, 150, 4, "ragi ambli", "ragi java"),

    // ---------------------------------------------------------------- Gujarati
    food("dhokla", "Dhokla", GJ, PIECE, 70, 3, "khaman", "khaman dhokla", "ढोकला"),
    food("thepla", "Thepla", GJ, PIECE, 120, 3, "methi thepla", "थेपला"),
    food("khakhra", "Khakhra", GJ, PIECE, 90, 3, "खाखरा"),
    food("handvo", "Handvo", GJ, PIECE, 200, 6, "हांडवो"),
    food("undhiyu", "Undhiyu", GJ, KATORI, 300, 6, "उंधियू"),
    food("gujarati_kadhi", "Gujarati kadhi", GJ, LADLE, 60, 2, "kadhi", "कढ़ी"),
    food("dal_dhokli", "Dal dhokli", GJ, KATORI, 300, 10, "दाल ढोकली"),
    food("khandvi", "Khandvi", GJ, PLATE, 200, 7, "suralichi vadi", "खांडवी", "सुरळीची वडी"),
    food("fafda", "Fafda", GJ, PLATE, 300, 7, "fafda jalebi", "फाफडा"),
    food("muthiya", "Muthiya", GJ, PLATE, 220, 6, "muthia", "मुठिया"),

    // ---------------------------------------------------------------- Bengali
    food("maach_bhaat", "Maach bhaat", BN, PLATE, 450, 25, "machh bhat", "fish rice", "माछ भात"),
    food("machher_jhol", "Machher jhol", BN, KATORI, 220, 20, "fish curry", "maacher jhol"),
    food("luchi", "Luchi", BN, PIECE, 120, 2, "लूची"),
    food("aloo_posto", "Aloo posto", BN, KATORI, 220, 4, "posto"),
    food("shukto", "Shukto", BN, KATORI, 150, 4),
    food("cholar_dal", "Cholar dal", BN, KATORI, 200, 9, "chana dal"),
    food("kosha_mangsho", "Kosha mangsho", BN, KATORI, 380, 25, "mutton curry"),
    food("ghugni", "Ghugni", BN, KATORI, 200, 9, "ghughni"),
    food("begun_bhaja", "Begun bhaja", BN, PIECE, 100, 1, "fried brinjal"),
    food("mishti_doi", "Mishti doi", BN, KATORI, 200, 6, "sweet curd", "मिष्टी दोई"),
    food("rasgulla", "Rasgulla", BN, PIECE, 120, 2, "rosogolla", "rasagola", "रसगुल्ला"),
    food("sandesh", "Sandesh", BN, PIECE, 100, 3, "sondesh", "संदेश"),

    // ---------------------------------------------------------------- street food
    food("vada_pav", "Vada pav", ST, PIECE, 290, 6, "wada pav", "vadapav", "वडा पाव", "वडापाव"),
    food("pav_bhaji", "Pav bhaji", ST, PLATE, 400, 10, "pao bhaji", "पाव भाजी"),
    food("pani_puri", "Pani puri", ST, PLATE, 200, 4, "golgappa", "gol gappe", "puchka", "phuchka", "पाणीपुरी", "गोलगप्पे"),
    food("sev_puri", "Sev puri", ST, PLATE, 250, 5, "शेवपुरी"),
    food("bhel_puri", "Bhel puri", ST, PLATE, 250, 6, "bhel", "भेळ"),
    food("dahi_puri", "Dahi puri", ST, PLATE, 280, 7, "दही पुरी"),
    food("ragda_pattice", "Ragda pattice", ST, PLATE, 350, 9, "ragda patties", "रगडा पॅटिस"),
    food("samosa", "Samosa", ST, PIECE, 260, 4, "samosa", "सामोसा", "समोसा"),
    food("kachori", "Kachori", ST, PIECE, 190, 4, "kachauri", "कचौरी"),
    food("veg_momos", "Veg momos (6)", ST, PLATE, 250, 8, "momo", "dumplings", "मोमोज"),
    food("chicken_momos", "Chicken momos (6)", ST, PLATE, 300, 16, "momo"),
    food("kathi_roll", "Kathi roll", ST, PIECE, 350, 12, "frankie", "roll", "काठी रोल"),
    food("dabeli", "Dabeli", ST, PIECE, 250, 5, "kutchi dabeli", "दाबेली"),
    food("aloo_tikki", "Aloo tikki", ST, PIECE, 150, 3, "tikki", "आलू टिक्की"),
    food("papdi_chaat", "Papdi chaat", ST, PLATE, 300, 7, "chaat", "पापडी चाट"),
    food("bombay_sandwich", "Veg sandwich", ST, PIECE, 250, 6, "bombay sandwich", "sandwich", "सँडविच"),
    food("egg_bhurji_pav", "Egg bhurji pav", ST, PLATE, 400, 18, "anda bhurji", "अंडा भुर्जी"),
    food("bhutta", "Bhutta", ST, PIECE, 150, 5, "corn", "makka", "मका", "भुट्टा"),
    food("hakka_noodles", "Hakka noodles", ST, PLATE, 450, 10, "noodles", "chowmein", "नूडल्स"),
    food("fried_rice", "Veg fried rice", ST, PLATE, 400, 8, "fried rice"),
    food("manchurian", "Gobi manchurian", ST, KATORI, 300, 6, "manchurian", "मंचुरियन"),

    // ---------------------------------------------------------------- snacks
    food("kanda_bhaji", "Kanda bhaji", SN, PLATE, 300, 6, "pakoda", "pakora", "bhajiya", "onion pakoda", "कांदा भजी", "पकौड़ा"),
    food("batata_vada", "Batata vada", SN, PIECE, 180, 3, "aloo bonda", "bonda", "बटाटा वडा"),
    food("bread_pakora", "Bread pakora", SN, PIECE, 230, 5, "ब्रेड पकौड़ा"),
    food("chakli", "Chakli", SN, PIECE, 70, 1, "murukku", "चकली"),
    food("mathri", "Mathri", SN, PIECE, 100, 2, "मठरी"),
    food("chivda", "Chivda", SN, KATORI, 250, 6, "chiwda", "namkeen", "mixture", "चिवडा", "नमकीन"),
    food("roasted_chana", "Roasted chana", SN, KATORI, 120, 6, "chana", "chane", "phutana", "भुने चने", "फुटाणे"),
    food("peanuts", "Peanuts", SN, KATORI, 170, 7, "shengdana", "moongphali", "groundnuts", "शेंगदाणे", "मूंगफली"),
    food("makhana", "Roasted makhana", SN, KATORI, 100, 3, "fox nuts", "lotus seeds", "मखाना"),
    food("biscuit", "Biscuit", SN, PIECE, 45, 1, "cookie", "बिस्कीट", "बिस्कुट"),
    food("khari", "Khari", SN, PIECE, 60, 1, "puff", "खारी"),
    food("banana_chips", "Banana chips", SN, KATORI, 250, 1, "वेफर्स"),
    food("dry_fruits", "Dry fruits", SN, KATORI, 170, 5, "badam", "kaju", "almonds", "cashews", "सुका मेवा", "सुकामेवा"),
    food("sprouts_chaat", "Sprouts chaat", SN, KATORI, 150, 9, "chana chaat"),

    // ---------------------------------------------------------------- sweets
    food("gulab_jamun", "Gulab jamun", SW, PIECE, 150, 2, "gulabjamun", "गुलाब जामुन"),
    food("jalebi", "Jalebi", SW, PIECE, 75, 1, "jilebi", "जलेबी"),
    food("besan_ladoo", "Besan ladoo", SW, PIECE, 180, 4, "laddu", "ladu", "लड्डू", "लाडू"),
    food("motichoor_ladoo", "Motichoor ladoo", SW, PIECE, 150, 2, "boondi ladoo", "मोतीचूर"),
    food("kaju_katli", "Kaju katli", SW, PIECE, 60, 1, "kaju barfi", "काजू कतली"),
    food("barfi", "Barfi", SW, PIECE, 120, 3, "burfi", "बर्फी"),
    food("peda", "Peda", SW, PIECE, 80, 2, "pedha", "पेढा", "पेड़ा"),
    food("kheer", "Kheer", SW, KATORI, 250, 7, "payasam", "payesh", "kheer", "खीर"),
    food("gajar_halwa", "Gajar halwa", SW, KATORI, 300, 6, "carrot halwa", "गाजर हलवा"),
    food("sheera", "Sheera", SW, KATORI, 300, 4, "suji halwa", "rava sheera", "kesari", "शिरा", "हलवा"),
    food("shrikhand", "Shrikhand", SW, KATORI, 300, 8, "श्रीखंड"),
    food("basundi", "Basundi", SW, KATORI, 300, 8, "rabdi", "rabri", "बासुंदी", "रबड़ी"),
    food("modak", "Ukadiche modak", SW, PIECE, 120, 2, "modak", "मोदक"),
    food("rasmalai", "Rasmalai", SW, PIECE, 180, 6, "रसमलाई"),
    food("kulfi", "Kulfi", SW, PIECE, 180, 5, "कुल्फी"),
    food("ice_cream", "Ice cream (1 scoop)", SW, PIECE, 140, 2, "icecream", "आइसक्रीम"),
    food("chikki", "Chikki", SW, PIECE, 120, 3, "gajak", "चिक्की"),
    food("mysore_pak", "Mysore pak", SW, PIECE, 180, 2, "मैसूर पाक"),

    // ---------------------------------------------------------------- fruits
    food("banana", "Banana", FR, PIECE, 105, 1, "kela", "keli", "केला", "केळ"),
    food("apple", "Apple", FR, PIECE, 95, 0, "seb", "safarchand", "सेब", "सफरचंद"),
    food("mango", "Mango", FR, PIECE, 200, 3, "aam", "amba", "alphonso", "hapus", "आम", "आंबा"),
    food("papaya", "Papaya", FR, KATORI, 60, 1, "papita", "पपीता", "पपई"),
    food("watermelon", "Watermelon", FR, KATORI, 45, 1, "tarbooz", "kalingad", "तरबूज", "कलिंगड"),
    food("orange", "Orange", FR, PIECE, 60, 1, "santra", "santre", "mosambi", "संतरा", "संत्री", "मोसंबी"),
    food("guava", "Guava", FR, PIECE, 70, 3, "amrood", "peru", "अमरूद", "पेरू"),
    food("chikoo", "Chikoo", FR, PIECE, 80, 1, "sapota", "chiku", "चीकू", "चिक्कू"),
    food("grapes", "Grapes", FR, KATORI, 70, 1, "angoor", "draksh", "अंगूर", "द्राक्षे"),
    food("pomegranate", "Pomegranate", FR, KATORI, 80, 2, "anar", "dalimb", "अनार", "डाळिंब"),
    food("pineapple", "Pineapple", FR, KATORI, 80, 1, "ananas", "अनानास"),
    food("dates", "Dates", FR, PIECE, 23, 0, "khajur", "खजूर"),
    food("custard_apple", "Custard apple", FR, PIECE, 120, 2, "sitaphal", "सीताफल"),
    food("fruit_bowl", "Fruit bowl", FR, KATORI, 90, 1, "mixed fruit", "fruit salad", "फल")
)

fun foodById(id: String): Food? = FOODS.firstOrNull { it.id == id }

// ---------------------------------------------------------------- portions

/** The amounts people can pick, in quarters so ½ and 1½ are exact. */
val PORTION_STEPS = listOf(2, 4, 6, 8, 12)

/** "½", "1", "1½", "2", "3" */
fun portionCount(quarters: Int): String {
    val whole = quarters / 4
    val half = quarters % 4 == 2
    return when {
        whole == 0 && half -> "½"
        half -> "$whole½"
        else -> "$whole"
    }
}

/** "1 plate", "2 rotis", "½ katori" */
fun Portion.amount(quarters: Int): String =
    "${portionCount(quarters)} ${if (quarters > 4) plural else label}"

/** What's logged: its name, calories and protein for [quarters] portions. */
class LoggedFood(val name: String, val kcal: Int, val proteinG: Int)

fun Food.logged(quarters: Int): LoggedFood = LoggedFood(
    "$name (${portion.amount(quarters)})",
    (kcal * quarters / 4.0).roundToInt(),
    (proteinG * quarters / 4.0).roundToInt()
)

// ---------------------------------------------------------------- search

private val ACCENTS = Regex("[\\u0300-\\u036f]") // Latin accents, but not Devanagari's own marks
private val NOT_LETTERS = Regex("[^\\p{L}\\p{N}\\p{M}]")
private val DOUBLED = Regex("([a-z])\\1+")

/**
 * Makes different spellings match: "Chapatti" and "chapati", "paani" and "pani", "khichdee" and
 * "khichdi", "chhole" and "chole", "biriyani" and "biryani". Devanagari is kept as it is.
 */
internal fun searchKey(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(ACCENTS, "")
        .replace(NOT_LETTERS, "")
        .replace("ee", "i").replace("oo", "u")
        .replace("w", "v").replace("ph", "f").replace("y", "i")
        .replace(DOUBLED, "$1")

/** Foods matching [query] in any name or spelling, best matches first. Empty means everything. */
fun searchFoods(query: String, foods: List<Food> = FOODS): List<Food> {
    val q = searchKey(query)
    if (q.isEmpty()) return foods
    return foods
        .mapNotNull { food ->
            val keys = (listOf(food.name) + food.aliases).map(::searchKey)
            when {
                keys.any { it == q } -> food to 0
                keys.any { it.startsWith(q) } -> food to 1
                keys.any { q in it } -> food to 2
                else -> null
            }
        }
        .sortedBy { it.second }
        .map { it.first }
}

// ---------------------------------------------------------------- thali

/**
 * The parts of a thali, each counted in whole portions of one of the foods above.
 *
 * @param emoji decorative only.
 * @param short its name in the logged meal, such as "Thali (2× roti, dal, rice)".
 */
enum class ThaliPart(val title: String, val short: String, val emoji: String, val foodId: String, val start: Int) {
    DAL("Dal", "dal", "🥣", "dal", 1),
    RICE("Rice", "rice", "🍚", "rice", 1),
    // 🫓 would be closer, but phones before Android 11 show it as an empty box.
    ROTI("Roti", "roti", "🥞", "roti", 2),
    SABZI("Sabzi", "sabzi", "🥘", "mixed_sabzi", 1),
    SALAD("Salad", "salad", "🥗", "salad", 1),
    CURD("Curd", "curd", "🥛", "curd", 0),
    SWEET("Sweet", "sweet", "🍮", "gulab_jamun", 0);

    val food: Food get() = foodById(foodId) ?: error("No food called $foodId")
}

const val THALI_MAX = 6

/** A usual thali to start from. The order matches [ThaliPart]. */
val THALI_START: List<Int> = ThaliPart.entries.map { it.start }

/** One meal with everything in it, or null if it's empty. [counts] is in [ThaliPart] order. */
fun thali(counts: List<Int>): LoggedFood? {
    val parts = ThaliPart.entries.zip(counts).filter { it.second > 0 }
    if (parts.isEmpty()) return null
    return LoggedFood(
        "Thali (" + parts.joinToString(", ") { (part, n) -> if (n > 1) "$n× ${part.short}" else part.short } + ")",
        parts.sumOf { (part, n) -> part.food.kcal * n },
        parts.sumOf { (part, n) -> part.food.proteinG * n }
    )
}

