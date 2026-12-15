package com.alvarorevilla.showscout.feature.settings.data.source

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.alvarorevilla.showscout.core.common.log.Logger
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DARK_THEME_KEY = "dark_theme"
private const val TAG = "DataStoreThemeSource"
private const val READ_FAILED = "Theme preference unreadable; following the system"
private const val WRITE_FAILED = "Theme preference not stored; kept for this session"

/**
 * The stored theme mode in Preferences DataStore, under its boolean key, the format already on
 * users' devices: absent is [ThemeMode.System], `true` [ThemeMode.Dark], `false`
 * [ThemeMode.Light]. The three modes map one to one onto it, so an update keeps the user's choice
 * with no migration and a downgrade still reads what this version wrote. *Rejected:* a new string
 * key with a migration, which adds a second key to keep in sync and a one-off code path for no new
 * state.
 */
internal class DataStoreThemeSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val logger: Logger
) {

    private val key = booleanPreferencesKey(DARK_THEME_KEY)

    /**
     * An unreadable file means "nothing stored": the app follows the system instead of failing.
     * Logged, not returned: the user cannot fix it.
     */
    val themeMode: Flow<ThemeMode> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            logger.warn(TAG, READ_FAILED, error)
            emit(emptyPreferences())
        }
        .map { preferences -> preferences[key].toThemeMode() }

    /**
     * System removes the key, as before any choice. A failed write keeps the theme for this
     * session only; logged, for the same reason.
     */
    suspend fun setThemeMode(mode: ThemeMode) {
        try {
            dataStore.edit { preferences ->
                when (mode) {
                    ThemeMode.System -> preferences.remove(key)
                    ThemeMode.Light -> preferences[key] = false
                    ThemeMode.Dark -> preferences[key] = true
                }
            }
        } catch (error: IOException) {
            logger.warn(TAG, WRITE_FAILED, error)
        }
    }
}

private fun Boolean?.toThemeMode(): ThemeMode = when (this) {
    null -> ThemeMode.System
    true -> ThemeMode.Dark
    false -> ThemeMode.Light
}
