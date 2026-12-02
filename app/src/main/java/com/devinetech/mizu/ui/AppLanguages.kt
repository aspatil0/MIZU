package com.devinetech.mizu.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.devinetech.mizu.data.AppLanguage
import com.devinetech.mizu.data.appLanguageFor

/*
 * Android remembers the app's language itself: on Android 13+ in the phone's settings, and before
 * that through AppCompat's AppLocalesMetadataHolderService (see AndroidManifest.xml).
 */

fun currentAppLanguage(): AppLanguage = appLanguageFor(AppCompatDelegate.getApplicationLocales().toLanguageTags())

/** Restarts the screen in the new language. Nothing saved changes. */
fun setAppLanguage(language: AppLanguage) {
    AppCompatDelegate.setApplicationLocales(
        if (language == AppLanguage.SYSTEM) LocaleListCompat.getEmptyLocaleList()
        else LocaleListCompat.forLanguageTags(language.tag)
    )
}
