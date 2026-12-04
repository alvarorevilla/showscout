package com.alvarorevilla.showscout.feature.settings.data.source

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val DARK_THEME_KEY = "dark_theme"

/** The stored theme in Preferences DataStore: `null` while nothing is stored (follow the system). */
internal class DataStoreThemeSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    private val key = booleanPreferencesKey(DARK_THEME_KEY)

    val darkTheme: Flow<Boolean?> = dataStore.data.map { preferences -> preferences[key] }

    suspend fun setDarkTheme(dark: Boolean) {
        dataStore.edit { preferences -> preferences[key] = dark }
    }
}
