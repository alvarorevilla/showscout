package com.alvarorevilla.showscout.feature.settings.data.source

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.ConfigurationCompat
import androidx.core.os.LocaleListCompat
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart

private const val LOW_MEMORY_DEPRECATED = "Required by ComponentCallbacks; nothing to free here."

/**
 * The app language through Android's per-app language (`AppCompatDelegate`): the system stores it
 * (AppCompat does it before Android 13) and Android 13+ also shows it in system settings. [language]
 * is read again on every configuration change, so a change made outside the switch (system
 * settings, the phone's language) is never missed.
 */
@Singleton
internal class AppCompatLanguageSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /** Before Android 13 AppCompat switches without a configuration change of the application. */
    private val switched = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val language: Flow<AppLanguage> = merge(configurationChanges(), switched)
        .onStart { emit(Unit) }
        .map { current() }
        .distinctUntilChanged()

    /** Called on the main thread (the ViewModel's scope), as AppCompat requires. */
    fun setLanguage(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        switched.tryEmit(Unit)
    }

    /**
     * The app's own choice, else the language of the app's configuration: while the app follows the
     * phone, that is the phone's.
     */
    private fun current(): AppLanguage = AppLanguage.resolve(
        appTags = AppCompatDelegate.getApplicationLocales().toLanguageTags(),
        phoneLanguage = ConfigurationCompat.getLocales(
            context.resources.configuration
        )[0]?.language.orEmpty()
    )

    private fun configurationChanges(): Flow<Unit> = callbackFlow {
        val callbacks = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                trySend(Unit)
            }

            @Deprecated(LOW_MEMORY_DEPRECATED)
            override fun onLowMemory() = Unit
        }
        context.registerComponentCallbacks(callbacks)
        awaitClose { context.unregisterComponentCallbacks(callbacks) }
    }
}
