package com.alvarorevilla.showscout.e2e

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.WindowInsetsControllerCompat
import androidx.test.platform.app.InstrumentationRegistry
import com.alvarorevilla.showscout.MainActivity
import com.alvarorevilla.showscout.feature.shows.presentation.search.screens.SearchTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlin.test.assertEquals
import kotlin.test.assertSame
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The app follows the system's light or dark mode live, without recreating the activity. */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
internal class SystemThemeTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val serverRule = MockWebServerRule(startScreen = { noShows() })

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private lateinit var deviceMode: String

    /** Light to start with; every search finds nothing; the start screen's request is in. */
    @Before
    fun setUp() {
        deviceMode = shell(NIGHT_MODE).substringAfter(NIGHT_MODE_PREFIX).trim()
        shell(NIGHT_MODE_OFF)
        serverRule.answer = { noShows() }
        composeRule.waitUntil(TIMEOUT_MS) { INDEX_TARGET in serverRule.requests }
    }

    /** The device's mode as it was before the test. */
    @After
    fun tearDown() {
        shell(NIGHT_MODE + ARGUMENT_SEPARATOR + deviceMode)
    }

    private fun noShows() = MockResponse.Builder().body(EMPTY_LIST).build()

    @Test
    fun GIVEN_a_query_WHEN_the_system_turns_dark_THEN_same_activity_query_and_dark_bars() {
        // Given
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(QUERY)
        val before = composeRule.activity

        // When
        shell(NIGHT_MODE_ON)

        // Then
        composeRule.waitUntil(TIMEOUT_MS) { lightBarIcons() == DARK_MODE_BARS }
        composeRule.waitUntilExactlyOneExists(hasText(QUERY), TIMEOUT_MS)
        assertSame(before, composeRule.activity)
        assertEquals(DARK_MODE_BARS, lightBarIcons())
    }

    /** Whether the status bar, then the navigation bar, draw dark icons (for light backgrounds). */
    private fun lightBarIcons(): List<Boolean> {
        var light = emptyList<Boolean>()
        composeRule.runOnUiThread {
            val window = composeRule.activity.window
            val bars = WindowInsetsControllerCompat(window, window.decorView)
            light = listOf(bars.isAppearanceLightStatusBars, bars.isAppearanceLightNavigationBars)
        }
        return light
    }

    /** Runs [command] as the shell and waits for its output. */
    private fun shell(command: String): String {
        val output = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(output).bufferedReader().use {
            it.readText()
        }
    }

    private companion object {
        const val QUERY = "from"
        const val EMPTY_LIST = "[]"
        const val TIMEOUT_MS = 10_000L
        const val NIGHT_MODE = "cmd uimode night"
        const val NIGHT_MODE_ON = "cmd uimode night yes"
        const val NIGHT_MODE_OFF = "cmd uimode night no"
        const val NIGHT_MODE_PREFIX = "Night mode:"
        const val ARGUMENT_SEPARATOR = " "

        /** Light icons on both bars, over the dark background. */
        val DARK_MODE_BARS = listOf(false, false)
    }
}
