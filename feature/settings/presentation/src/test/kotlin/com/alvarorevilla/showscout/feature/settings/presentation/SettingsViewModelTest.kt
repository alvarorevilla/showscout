package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.feature.settings.domain.model.AppLanguage
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.testing.FakeSettingsRepository
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ToggleLanguageUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ToggleThemeUseCase
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Spec A5: the state follows the stored settings; taps go through the use cases. */
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository =
        FakeSettingsRepository(AppSettings(AppLanguage.Spanish, darkTheme = null))
    private lateinit var viewModel: SettingsViewModel

    /** After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one. */
    @Before
    fun setUp() {
        viewModel = SettingsViewModel(
            ObserveSettingsUseCase(repository),
            ToggleLanguageUseCase(repository),
            ToggleThemeUseCase(repository)
        )
    }

    private val settings get() = viewModel.state.value.settings

    private companion object {
        const val SLOW_WRITE_MS = 1_000L
    }

    private fun TestScope.subscribe() {
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun `GIVEN nobody observes WHEN created THEN not read yet`() = runTest {
        assertNull(settings)
    }

    @Test
    fun `GIVEN stored settings WHEN observed THEN they are the state`() = runTest {
        // When
        subscribe()

        // Then
        assertEquals(AppSettings(AppLanguage.Spanish, darkTheme = null), settings)
    }

    @Test
    fun `GIVEN Spanish WHEN the flag is tapped THEN English`() = runTest {
        // Given
        subscribe()

        // When
        viewModel.onEvent(SettingsEvent.ToggleLanguage(shown = AppLanguage.Spanish))
        advanceUntilIdle()

        // Then
        assertEquals(AppLanguage.English, settings?.language)
    }

    @Test
    fun `GIVEN a slow store WHEN the theme is tapped THEN dark at once, before the write ends`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()

            // When
            viewModel.onEvent(SettingsEvent.ToggleTheme(shownDark = false))
            runCurrent()

            // Then: the screen switches on the next frame, not after the disk write
            assertEquals(true, settings?.darkTheme)
            advanceUntilIdle()
            assertEquals(true, repository.settings.value.darkTheme)
        }

    @Test
    fun `GIVEN English shown, store still Spanish WHEN the flag is tapped THEN Spanish`() =
        runTest {
            // Given: what is shown wins (the store may lag behind a change made in system settings)
            subscribe()

            // When
            viewModel.onEvent(SettingsEvent.ToggleLanguage(shown = AppLanguage.English))
            advanceUntilIdle()

            // Then
            assertEquals(AppLanguage.Spanish, settings?.language)
        }

    @Test
    fun `GIVEN dark shown by the system WHEN the theme is tapped THEN light is stored`() = runTest {
        // Given
        subscribe()

        // When
        viewModel.onEvent(SettingsEvent.ToggleTheme(shownDark = true))
        advanceUntilIdle()

        // Then
        assertEquals(false, settings?.darkTheme)
    }
}
