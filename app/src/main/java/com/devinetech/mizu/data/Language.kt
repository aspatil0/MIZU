package com.devinetech.mizu.data

/**
 * The app's own language, separate from the reminder voice. Android keeps the choice itself
 * (see ui/AppLanguages.kt), so it isn't in AppData. [SYSTEM] follows the phone.
 */
enum class AppLanguage(val tag: String, val nativeName: String) {
    SYSTEM("", ""),
    ENGLISH("en", "English"),
    HINDI("hi", "हिंदी"),
    // Ordinary 0 to 9 digits, like the rest of the app: Marathi would otherwise use ० to ९ in some
    // places and not others.
    MARATHI("mr-u-nu-latn", "मराठी")
}

/** The choice from Android's language tags, such as "mr" or "hi-IN". Anything else follows the phone. */
fun appLanguageFor(tags: String): AppLanguage {
    val first = tags.split(',').firstOrNull()?.trim()?.substringBefore('-')?.lowercase().orEmpty()
    return AppLanguage.entries.firstOrNull { it.tag.isNotEmpty() && it.tag.substringBefore('-') == first }
        ?: AppLanguage.SYSTEM
}
