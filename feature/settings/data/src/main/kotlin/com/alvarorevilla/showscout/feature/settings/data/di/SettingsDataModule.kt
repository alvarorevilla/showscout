package com.alvarorevilla.showscout.feature.settings.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.alvarorevilla.showscout.feature.settings.data.repository.SettingsRepositoryImpl
import com.alvarorevilla.showscout.feature.settings.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val SETTINGS_FILE = "settings"

/** Bindings of the settings data layer. Implementations stay `internal`; `:app` only includes this module. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class SettingsDataModule {

    @Binds
    @Singleton
    abstract fun bindRepository(impl: SettingsRepositoryImpl): SettingsRepository

    companion object {
        /** One DataStore per file for the whole process, as DataStore requires. */
        @Provides
        @Singleton
        fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(produceFile = {
                context.preferencesDataStoreFile(SETTINGS_FILE)
            })
    }
}
