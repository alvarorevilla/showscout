package com.alvarorevilla.showscout.feature.settings.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.alvarorevilla.showscout.feature.settings.data.repository.SettingsRepositoryImpl
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

private const val SETTINGS_FILE = "settings"

/**
 * Bindings of the settings data layer. Implementations stay `internal`; `:app` only includes this
 * module.
 */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class SettingsDataModule {

    /**
     * Stateless (the DataStore below is process-wide by itself), so not scoped: a singleton would
     * keep an object alive for nothing.
     */
    @Binds
    abstract fun bindRepository(impl: SettingsRepositoryImpl): SettingsRepository

    companion object {
        @Provides
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            context.settingsPreferences
    }
}

/**
 * Turns a corrupt file into empty preferences (the app follows the system again) instead of failing
 * every read.
 */
internal fun settingsCorruptionHandler() = ReplaceFileCorruptionHandler { emptyPreferences() }

/**
 * One DataStore per file for the whole process, as DataStore requires: a process-wide delegate,
 * not a Hilt singleton, because the E2E tests build a new Hilt graph for each test in one process.
 */
private val Context.settingsPreferences: DataStore<Preferences> by preferencesDataStore(
    name = SETTINGS_FILE,
    corruptionHandler = settingsCorruptionHandler()
)
