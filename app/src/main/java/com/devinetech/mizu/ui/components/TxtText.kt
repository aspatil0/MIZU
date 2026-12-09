package com.devinetech.mizu.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.devinetech.mizu.data.Txt

/**
 * This text in the app's language. Text without values isn't formatted, so a plain "%" in it,
 * as in "100% water", is just a percent sign. A value that is itself a [Txt] (such as a tree's
 * name) is translated too.
 */
@Composable
fun Txt.text(): String {
    if (args.isEmpty()) return stringResource(id)
    val context = LocalContext.current
    return stringResource(id, *resolved(context))
}

/** The same, outside of a screen. */
fun Txt.text(context: Context): String = if (args.isEmpty()) context.getString(id) else context.getString(id, *resolved(context))

private fun Txt.resolved(context: Context): Array<Any> = Array(args.size) { i ->
    when (val v = args[i]) {
        is Txt -> v.text(context)
        else -> v
    }
}
