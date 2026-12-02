package com.devinetech.mizu.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.devinetech.mizu.data.Txt

/**
 * This text in the app's language. Text without values isn't formatted, so a plain "%" in it,
 * as in "100% water", is just a percent sign.
 */
@Composable
fun Txt.text(): String = if (args.isEmpty()) stringResource(id) else stringResource(id, *args)

/** The same, outside of a screen. */
fun Txt.text(context: Context): String = if (args.isEmpty()) context.getString(id) else context.getString(id, *args)
