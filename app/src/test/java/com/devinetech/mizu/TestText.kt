package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.Txt

/** The English text, as the app shows it. Needs Robolectric for the resources. */
fun Txt.en(): String = ApplicationProvider.getApplicationContext<Application>()
    .let { if (args.isEmpty()) it.getString(id) else it.getString(id, *args.map { a -> if (a is Txt) a.en() else a }.toTypedArray()) }
