package com.alvarorevilla.showscout.feature.settings.data.source

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DARK_THEME_KEY = "dark_theme"

/** The stored theme in Preferences DataStore: `null` while nothing is stored (follow the system). */
internal class DataStoreThemeSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    private val key = booleanPreferencesKey(DARK_THEME_KEY)

    /** An unreadable file means "nothing stored": the app follows the system instead of failing. */
    val darkTheme: Flow<Boolean?> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences -> preferences[key] }

    /** A failed write keeps the theme for this session only; nothing else can be done about it. */
    suspend fun setDarkTheme(dark: Boolean) {
        try {
            dataStore.edit { preferences -> preferences[key] = dark }
        } catch (_: IOException) {
            // Not stored: the next start follows the previous value or the system.
        }
    }
}
