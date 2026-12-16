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
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlin.test.assertFalse
import kotlin.test.assertSame
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The app follows the system's light or dark mode, live: a change redraws the screen in place. The
 * activity is not recreated, so nothing flickers and the typed query stays, and the system bars
 * follow too. The device's own mode is changed with `cmd uimode` and put back afterwards.
 */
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
        shell(NIGHT_MODE + SPACE + deviceMode)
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
        composeRule.waitUntil(TIMEOUT_MS) { !lightStatusBarIcons() }
        composeRule.waitUntilExactlyOneExists(hasText(QUERY), TIMEOUT_MS)
        assertSame(before, composeRule.activity)
        assertFalse(lightStatusBarIcons())
    }

    /** Whether the status bar draws dark icons, as on a light background. */
    private fun lightStatusBarIcons(): Boolean {
        var light = true
        composeRule.runOnUiThread {
            val window = composeRule.activity.window
            light = WindowInsetsControllerCompat(window, window.decorView)
                .isAppearanceLightStatusBars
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
        const val SPACE = " "
    }
}
