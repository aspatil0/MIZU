package com.devinetech.mizu.ui.theme

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.devinetech.mizu.data.latinDigits

/**
 * Gives screens resources that format numbers with 0 to 9 when the phone itself is set to
 * Marathi. Only the resources change: the context still leads to the activity.
 */
@Composable
fun LatinDigits(content: @Composable () -> Unit) {
    val config = LocalConfiguration.current
    val locale = latinDigits(config.locales[0])
    if (locale == null) {
        content()
        return
    }
    val context = LocalContext.current
    val wrapped = remember(context, config, locale) {
        val fixed = Configuration(config).apply { setLocale(locale) }
        val res = context.createConfigurationContext(fixed).resources
        object : ContextWrapper(context) {
            override fun getResources(): Resources = res
        }
    }
    CompositionLocalProvider(
        LocalContext provides wrapped,
        LocalConfiguration provides wrapped.resources.configuration,
        content = content
    )
}
