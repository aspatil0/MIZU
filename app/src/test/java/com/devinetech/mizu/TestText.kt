package com.devinetech.mizu

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.devinetech.mizu.data.Txt

/** The English text, as the app shows it. Needs Robolectric for the resources. */
fun Txt.en(): String = ApplicationProvider.getApplicationContext<Application>().getString(id, *args)
