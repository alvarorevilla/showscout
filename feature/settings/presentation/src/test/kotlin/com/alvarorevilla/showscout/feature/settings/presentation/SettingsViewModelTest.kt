package com.alvarorevilla.showscout.feature.settings.presentation

import com.alvarorevilla.showscout.core.testing.MainDispatcherRule
import com.alvarorevilla.showscout.feature.settings.domain.model.AppSettings
import com.alvarorevilla.showscout.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.alvarorevilla.showscout.feature.settings.domain.usecase.SetDarkThemeUseCase
import com.alvarorevilla.showscout.feature.settings.testing.FakeSettingsRepository
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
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

    private val repository = FakeSettingsRepository(AppSettings(darkTheme = null))
    private lateinit var viewModel: SettingsViewModel

    /**
     * After MainDispatcherRule has replaced Dispatchers.Main, so viewModelScope uses the test one.
     */
    @Before
    fun setUp() {
        viewModel = SettingsViewModel(
            ObserveSettingsUseCase(repository),
            SetDarkThemeUseCase(repository)
        )
    }

    private val settings get() = viewModel.state.value.settings

    private fun TestScope.subscribe() {
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun `GIVEN nobody observes WHEN created THEN not read yet`() = runTest {
        // When: created in setUp, never collected

        // Then
        assertNull(settings)
    }

    @Test
    fun `GIVEN stored settings WHEN observed THEN they are the state`() = runTest {
        // When
        subscribe()

        // Then
        assertEquals(AppSettings(darkTheme = null), settings)
    }

    @Test
    fun `GIVEN a slow store WHEN the theme is tapped THEN dark at once, before the write ends`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()

            // When
            viewModel.onEvent(SettingsEvent.SetDarkTheme(dark = true))
            runCurrent()

            // Then: the screen switches on the next frame, not after the disk write
            assertTrue(assertNotNull(settings?.darkTheme))
            advanceUntilIdle()
            assertTrue(assertNotNull(repository.stored.darkTheme))
        }

    @Test
    fun `GIVEN a slow store WHEN the theme is tapped twice THEN the first write never shows`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()
            val shown = recordShownTheme()
            viewModel.onEvent(SettingsEvent.SetDarkTheme(dark = true))
            advanceTimeBy(SECOND_TAP_MS)

            // When
            viewModel.onEvent(SettingsEvent.SetDarkTheme(dark = false))
            runCurrent()
            val secondTap = shown.size - 1
            advanceTimeBy(SLOW_WRITE_MS)
            advanceUntilIdle()

            // Then: light from the second tap on, while the first write (dark) lands in between
            assertEquals(listOf(false), shown.drop(secondTap).distinct())
            assertEquals(false, repository.stored.darkTheme)
        }

    @Test
    fun `GIVEN a slow store WHEN dark, light, dark are tapped THEN only dark after the last tap`() =
        runTest {
            // Given
            repository.writeDelayMs = SLOW_WRITE_MS
            subscribe()
            val shown = recordShownTheme()
            viewModel.onEvent(SettingsEvent.SetDarkTheme(dark = true))
            advanceTimeBy(TAP_GAP_MS)
            viewModel.onEvent(SettingsEvent.SetDarkTheme(dark = false))
            advanceTimeBy(TAP_GAP_MS)

            // When
            viewModel.onEvent(SettingsEvent.SetDarkTheme(dark = true))
            runCurrent()
            val lastTap = shown.size - 1
            advanceUntilIdle()

            // Then: the three writes land one after the other; none shows over the last choice
            assertEquals(listOf(true), shown.drop(lastTap).distinct())
            assertEquals(true, repository.stored.darkTheme)
        }

    @Test
    fun `GIVEN a store that fails WHEN the theme is tapped THEN the choice stays for the session`() =
        runTest {
            // Given
            repository.failWrites = true
            subscribe()

            // When
            viewModel.onEvent(SettingsEvent.SetDarkTheme(dark = true))
            advanceUntilIdle()

            // Then: nothing stored, the screen keeps the choice (decision "Preference errors")
            assertNull(repository.stored.darkTheme)
            assertEquals(true, settings?.darkTheme)
        }

    /** Every theme the screen shows from now on, in order. */
    private fun TestScope.recordShownTheme(): List<Boolean?> {
        val shown = mutableListOf<Boolean?>()
        backgroundScope.launch { viewModel.state.collect { shown += it.settings?.darkTheme } }
        return shown
    }

    private companion object {
        const val SLOW_WRITE_MS = 1_000L
        const val SECOND_TAP_MS = 500L
        const val TAP_GAP_MS = 300L
    }
}
