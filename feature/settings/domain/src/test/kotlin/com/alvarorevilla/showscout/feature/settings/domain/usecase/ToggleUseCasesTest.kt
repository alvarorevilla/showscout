package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.testing.FakeSettingsRepository
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A2: each tap stores the opposite of the theme shown. */
class ToggleUseCasesTest {

    private val repository =
        FakeSettingsRepository(AppSettings(darkTheme = null))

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
