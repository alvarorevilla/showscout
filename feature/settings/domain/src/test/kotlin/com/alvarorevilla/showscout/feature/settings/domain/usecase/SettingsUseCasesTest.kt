package com.alvarorevilla.showscout.feature.settings.domain.usecase

import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import com.alvarorevilla.showscout.feature.settings.testing.FakeSettingsRepository
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** The mode received is the mode stored; observing returns the repository's flow. */
class SettingsUseCasesTest {

    private val repository = FakeSettingsRepository(AppSettings(ThemeMode.System))

    @Test
    fun `GIVEN following the system WHEN Dark is set THEN Dark is stored`() = runTest {
        // When
        SetThemeModeUseCase(repository)(ThemeMode.Dark)

        // Then
        assertEquals(ThemeMode.Dark, repository.stored.themeMode)
    }

    @Test
    fun `GIVEN Dark stored WHEN Light is set THEN Light is stored`() = runTest {
        // Given
        SetThemeModeUseCase(repository)(ThemeMode.Dark)

        // When
        SetThemeModeUseCase(repository)(ThemeMode.Light)

        // Then
        assertEquals(ThemeMode.Light, repository.stored.themeMode)
    }

    @Test
    fun `GIVEN stored settings WHEN observed THEN the repository's flow`() = runTest {
        // When
        val observed = ObserveSettingsUseCase(repository)()

        // Then
        assertSame(repository.settings, observed)
    }
}
