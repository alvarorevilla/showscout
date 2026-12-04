package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.testing.FakeSettingsRepository
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A1 and A2: each tap switches to the other language or to the opposite of what is shown. */
class ToggleUseCasesTest {

    private val repository =
        FakeSettingsRepository(AppSettings(AppLanguage.Spanish, darkTheme = null))

    @Test
    fun `GIVEN Spanish WHEN the language is toggled THEN English, and back`() = runTest {
        // When
        ToggleLanguageUseCase(repository)(AppLanguage.Spanish)

        // Then
        assertEquals(AppLanguage.English, repository.settings.value.language)

        // When
        ToggleLanguageUseCase(repository)(AppLanguage.English)

        // Then
        assertEquals(AppLanguage.Spanish, repository.settings.value.language)
    }

    @Test
    fun `GIVEN light shown, following the system WHEN the theme is toggled THEN dark is stored`() =
        runTest {
            // When
            ToggleThemeUseCase(repository)(false)

            // Then
            assertEquals(true, repository.settings.value.darkTheme)
        }

    @Test
    fun `GIVEN dark shown WHEN the theme is toggled THEN light is stored`() = runTest {
        // When
        ToggleThemeUseCase(repository)(true)

        // Then
        assertEquals(false, repository.settings.value.darkTheme)
    }

    @Test
    fun `GIVEN stored settings WHEN observed THEN the repository's flow`() = runTest {
        // When
        val observed = ObserveSettingsUseCase(repository)(Unit)

        // Then
        assertEquals(repository.settings, observed)
    }
}
