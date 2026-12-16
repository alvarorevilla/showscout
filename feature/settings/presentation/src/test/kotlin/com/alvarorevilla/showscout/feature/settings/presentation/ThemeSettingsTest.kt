package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.model.ThemeMode
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.SetThemeModeUseCase
import com.alvarorevilla.showscout.feature.settings.testing.FakeSettingsRepository
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * What `:app` reads through the entry point: `null` until the store is read (the splash stays),
 * then the stored settings, with a pending choice on top.
 */
class ThemeSettingsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeSettingsRepository(AppSettings(ThemeMode.Light))
    private lateinit var viewModel: SettingsViewModel
    private lateinit var themeSettings: ThemeSettings

    /**
     * After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel =
            SettingsViewModel(ObserveSettingsUseCase(repository), SetThemeModeUseCase(repository))
        themeSettings = ThemeSettings(viewModel)
    }

    /** Collects [ThemeSettings.settings], as `MainActivity` does; collecting starts the read. */
    private fun TestScope.observe() {
        backgroundScope.launch { themeSettings.settings.collect {} }
    }

    @Test
    fun `GIVEN a slow store WHEN observed before the read ends THEN null`() = runTest {
        // Given
        repository.readDelayMs = SLOW_READ_MS

        // When
        observe()
        advanceTimeBy(SLOW_READ_MS - 1)
        runCurrent()

        // Then
        assertNull(themeSettings.settings.value)
    }

    @Test
    fun `GIVEN stored settings WHEN observed THEN the stored settings`() = runTest {
        // When
        observe()
        advanceUntilIdle()

        // Then
        assertEquals(AppSettings(ThemeMode.Light), themeSettings.settings.value)
    }

    @Test
    fun `GIVEN a slow write WHEN a theme mode is set THEN the choice is shown before it ends`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            observe()
            advanceUntilIdle()

            // When
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            runCurrent()

            // Then: the store still holds light; the app shows the choice on top of it
            assertEquals(ThemeMode.Light, repository.stored.themeMode)
            assertEquals(AppSettings(ThemeMode.Dark), themeSettings.settings.value)
        }

    private companion object {
        const val SLOW_READ_MS = 1_000L
        const val SLOW_WRITE_MS = 1_000L
    }
}
