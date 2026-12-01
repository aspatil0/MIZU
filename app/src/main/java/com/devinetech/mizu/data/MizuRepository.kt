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
 * How [AppData] is written to disk. Saved data from every older version must keep loading:
 * unknown keys are ignored, and an unknown enum value or a null falls back to the field's
 * default instead of failing the whole file.
 */
object MizuJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    fun encode(data: AppData): String = json.encodeToString(AppData.serializer(), data)

    fun decodeOrNull(raw: String): AppData? =
        runCatching { json.decodeFromString(AppData.serializer(), raw) }.getOrNull()
}

/**
 * Where everything is saved first, with or without an account. The whole app state is one JSON
 * document in DataStore, so it survives app restarts.
 */
class MizuRepository(context: Context) {

    private val store = context.applicationContext.mizuStore
    private val key = stringPreferencesKey("app_data")

    val data: Flow<AppData> = store.data.map { prefs ->
        prefs[key]?.let(MizuJson::decodeOrNull) ?: AppData()
    }

    /**
     * Atomically changes the saved state and returns the new value. For an account, it also
     * notes what changed, so it gets uploaded.
     */
    suspend fun update(transform: (AppData) -> AppData): AppData =
        edit { before -> transform(before).withChangesSince(before, System.currentTimeMillis()) }

    /** Only for changes that are already in the cloud, so they aren't uploaded again. */
    internal suspend fun updateSynced(transform: (AppData) -> AppData): AppData = edit(transform)

    private suspend fun edit(transform: (AppData) -> AppData): AppData {
        var result = AppData()
        store.edit { prefs ->
            val raw = prefs[key]
            val saved = raw?.let(MizuJson::decodeOrNull)
            if (raw != null && saved == null) {
                // Never overwrite a save we can't read: keep a copy so it can be recovered.
                prefs[stringPreferencesKey("app_data_unreadable_${System.currentTimeMillis()}")] = raw
            }
            result = transform(saved ?: AppData())
            prefs[key] = MizuJson.encode(result)
        }
        return result
    }
}
