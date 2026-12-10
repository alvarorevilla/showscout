package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.testing.FakeSettingsRepository
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A2: the theme received is the theme stored; observing returns the repository's flow. */
class SettingsUseCasesTest {

    private val repository = FakeSettingsRepository(AppSettings(darkTheme = null))

    @Test
    fun `GIVEN following the system WHEN dark is set THEN dark is stored`() = runTest {
        // When
        SetDarkThemeUseCase(repository)(true)

        // Then
        assertTrue(assertNotNull(repository.settings.value.darkTheme))
    }

    @Test
    fun `GIVEN dark stored WHEN light is set THEN light is stored`() = runTest {
        // Given
        SetDarkThemeUseCase(repository)(true)

        // When
        SetDarkThemeUseCase(repository)(false)

        // Then
        assertFalse(assertNotNull(repository.settings.value.darkTheme))
    }

    @Test
    fun `GIVEN stored settings WHEN observed THEN the repository's flow`() = runTest {
        // When
        val observed = ObserveSettingsUseCase(repository)(Unit)

        // Then
        assertEquals(repository.settings, observed)
    }
}
