package com.alvarorevilla.showscout.feature.settings.data.source

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.LocaleManagerCompat
import androidx.core.os.LocaleListCompat
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The app language through Android's per-app language (`AppCompatDelegate`): the system stores it
 * (AppCompat does it before Android 13), recreates the screen in the new language, and Android 13+
 * also shows it in system settings. Singleton, so every reader sees the same [language].
 */
@Singleton
internal class AppCompatLanguageSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val state = MutableStateFlow(current())

    val language: StateFlow<AppLanguage> = state.asStateFlow()

    /** Called on the main thread (the ViewModel's scope), as AppCompat requires. */
    fun setLanguage(language: AppLanguage) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        state.value = language
    }

    private fun current(): AppLanguage = AppLanguage.resolve(
        appTags = AppCompatDelegate.getApplicationLocales().toLanguageTags(),
        phoneLanguage = LocaleManagerCompat.getSystemLocales(context)[0]?.language.orEmpty()
    )
}
