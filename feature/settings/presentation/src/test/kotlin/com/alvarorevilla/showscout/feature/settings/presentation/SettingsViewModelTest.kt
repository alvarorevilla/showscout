package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.core.testing.collectStates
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

/** The state follows the stored settings; taps go through the use cases. */
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeSettingsRepository(AppSettings(ThemeMode.System))
    private lateinit var viewModel: SettingsViewModel

    /**
     * After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel = SettingsViewModel(
            ObserveSettingsUseCase(repository),
            SetThemeModeUseCase(repository)
        )
    }

    private val settings get() = viewModel.state.value.settings

    private fun TestScope.subscribe() {
        collectStates(viewModel.state)
        advanceUntilIdle()
    }

    @Test
    fun `GIVEN nobody observes WHEN time passes THEN the store is not read until observed`() =
        runTest {
            // Given: a store that takes time to read, so a read started on observation is pending
            repository.readDelayMs = SLOW_READ_MS

            // When: created in setUp, time passes with nobody observing, then the app observes
            advanceUntilIdle()
            collectStates(viewModel.state)

            // Then: an earlier read would be the state already
            assertNull(settings)
        }

    @Test
    fun `GIVEN stored settings WHEN observed THEN they are the state`() = runTest {
        // When
        subscribe()

        // Then
        assertEquals(AppSettings(ThemeMode.System), settings)
    }

    @Test
    fun `GIVEN a slow store WHEN the theme is tapped THEN dark at once, before the write ends`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()

            // When
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            runCurrent()

            // Then: the screen switches on the next frame, not after the disk write
            assertEquals(ThemeMode.Dark, settings?.themeMode)
        }

    @Test
    fun `GIVEN a slow store WHEN the theme is tapped THEN dark is stored once the write ends`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()

            // When
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            advanceUntilIdle()

            // Then
            assertEquals(ThemeMode.Dark, repository.stored.themeMode)
        }

    @Test
    fun `GIVEN a slow store WHEN the theme is tapped twice THEN the first write never shows`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()
            val shown = recordShownTheme()
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            advanceTimeBy(SECOND_TAP_MS)

            // When
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Light))
            runCurrent()
            val secondTap = shown.size - 1
            advanceTimeBy(SLOW_WRITE_MS)
            advanceUntilIdle()

            // Then: light from the second tap on, while the first write (dark) lands in between
            assertEquals(listOf(ThemeMode.Light), shown.drop(secondTap).distinct())
            assertEquals(ThemeMode.Light, repository.stored.themeMode)
        }

    @Test
    fun `GIVEN a slow store WHEN dark, light, dark are tapped THEN only dark after the last tap`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()
            val shown = recordShownTheme()
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            advanceTimeBy(TAP_GAP_MS)
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Light))
            advanceTimeBy(TAP_GAP_MS)

            // When
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            runCurrent()
            val lastTap = shown.size - 1
            advanceUntilIdle()

            // Then: the three writes land one after the other; none shows over the last choice
            assertEquals(listOf(ThemeMode.Dark), shown.drop(lastTap).distinct())
            assertEquals(ThemeMode.Dark, repository.stored.themeMode)
        }

    @Test
    fun `GIVEN a failing store WHEN the theme is tapped THEN the choice stays for the session`() =
        runTest {
            // Given
            repository.writesFail = true
            subscribe()

            // When
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            advanceUntilIdle()

            // Then: nothing stored, the screen keeps the choice for the session
            assertEquals(ThemeMode.System, repository.stored.themeMode)
            assertEquals(ThemeMode.Dark, settings?.themeMode)
        }

    @Test
    fun `GIVEN a confirmed choice WHEN the store changes from outside THEN the screen follows it`() =
        runTest {
            // Given: Dark tapped, written and read back
            subscribe()
            viewModel.onEvent(SettingsEvent.SetThemeMode(ThemeMode.Dark))
            advanceUntilIdle()

            // When: another writer stores Light
            repository.setThemeMode(ThemeMode.Light)
            advanceUntilIdle()

            // Then: the confirmed choice no longer covers the store
            assertEquals(ThemeMode.Light, settings?.themeMode)
        }

    /** Every theme the screen shows from now on, in order. */
    private fun TestScope.recordShownTheme(): List<ThemeMode?> {
        val shown = mutableListOf<ThemeMode?>()
        backgroundScope.launch { viewModel.state.collect { shown += it.settings?.themeMode } }
        return shown
    }

    private companion object {
        const val SLOW_WRITE_MS = 1_000L
        const val SLOW_READ_MS = 1_000L
        const val SECOND_TAP_MS = 500L
        const val TAP_GAP_MS = 300L
    }
}
