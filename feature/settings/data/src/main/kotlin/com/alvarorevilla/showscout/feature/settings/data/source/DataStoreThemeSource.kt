package com.alvarorevilla.showscout.feature.settings.data.source

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.alvarorevilla.showscout.core.common.log.Logger
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private const val DARK_THEME_KEY = "dark_theme"
private const val TAG = "Settings"
private const val READ_FAILED = "Theme preference unreadable; following the system"
private const val WRITE_FAILED = "Theme preference not stored; kept for this session"

/**
 * The stored theme in Preferences DataStore: `null` while nothing is stored (follow the system).
 */
internal class DataStoreThemeSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val logger: Logger
) {

    private val key = booleanPreferencesKey(DARK_THEME_KEY)

    /**
     * An unreadable file means "nothing stored": the app follows the system instead of failing.
     * Logged, not returned: the user cannot fix it (decision "Preference errors").
     */
    val darkTheme: Flow<Boolean?> = dataStore.data
        .catch { error ->
            if (error !is IOException) throw error
            logger.warn(TAG, READ_FAILED, error)
            emit(emptyPreferences())
        }
        .map { preferences -> preferences[key] }

    /** A failed write keeps the theme for this session only; logged, for the same reason. */
    suspend fun setDarkTheme(dark: Boolean) {
        try {
            dataStore.edit { preferences -> preferences[key] = dark }
        } catch (error: IOException) {
            logger.warn(TAG, WRITE_FAILED, error)
        }
    }
}
