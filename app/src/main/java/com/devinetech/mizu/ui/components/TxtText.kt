package com.devinetech.mizu.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.devinetech.mizu.data.Txt

/** This text in the app's language. */
@Composable
fun Txt.text(): String = stringResource(id, *args)

/** The same, outside of a screen. */
fun Txt.text(context: Context): String = context.getString(id, *args)
