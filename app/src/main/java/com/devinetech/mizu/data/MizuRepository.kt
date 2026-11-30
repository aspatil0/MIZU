package com.devinetech.mizu.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.mizuStore by preferencesDataStore(name = "mizu")

/**
 * Local-only storage. The whole app state is one JSON document in DataStore,
 * so it survives app restarts. Swap this class for a server/Room later.
 */
class MizuRepository(private val context: Context) {

    private val key = stringPreferencesKey("app_data")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val data: Flow<AppData> = context.mizuStore.data.map { prefs ->
        prefs[key]?.let { raw ->
            runCatching { json.decodeFromString(AppData.serializer(), raw) }.getOrNull()
        } ?: AppData()
    }

    suspend fun update(transform: (AppData) -> AppData) {
        context.mizuStore.edit { prefs ->
            val current = prefs[key]?.let { raw ->
                runCatching { json.decodeFromString(AppData.serializer(), raw) }.getOrNull()
            } ?: AppData()
            prefs[key] = json.encodeToString(AppData.serializer(), transform(current))
        }
    }
}
