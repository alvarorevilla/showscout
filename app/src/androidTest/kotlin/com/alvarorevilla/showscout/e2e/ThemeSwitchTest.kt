package com.alvarorevilla.showscout.e2e

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.alvarorevilla.showscout.MainActivity
import com.alvarorevilla.showscout.feature.settings.presentation.R as SettingsR
import com.alvarorevilla.showscout.feature.shows.presentation.search.SearchTestTags
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlin.test.assertSame
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Switching the theme redraws the screen in place. The activity is not recreated, so nothing
 * flickers and the typed query stays; switching back leaves it as it was.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class ThemeSwitchTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val serverRule = MockWebServerRule()

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        serverRule.server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse =
                MockResponse.Builder().body(EMPTY_LIST).build()
        }
    }

    @Test
    fun GIVEN_a_query_WHEN_the_theme_is_switched_twice_THEN_same_activity_and_query() {
        // Given: whichever theme is shown
        val lightLabel = themeLabel(shown = SettingsR.string.settings_theme_light)
        val darkLabel = themeLabel(shown = SettingsR.string.settings_theme_dark)
        composeRule.waitUntilAtLeastOneExists(
            hasContentDescription(lightLabel) or hasContentDescription(darkLabel),
            TIMEOUT_MS
        )
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(QUERY)
        val before = composeRule.activity
        val lightNodes = composeRule.onAllNodesWithContentDescription(lightLabel)
        val lightShown = lightNodes.fetchSemanticsNodes().isNotEmpty()
        val current = if (lightShown) lightLabel else darkLabel
        val other = if (lightShown) darkLabel else lightLabel

        // When: switched, then switched back
        composeRule.onNodeWithContentDescription(current).performClick()
        composeRule.waitUntilExactlyOneExists(hasContentDescription(other), TIMEOUT_MS)
        composeRule.onNodeWithContentDescription(other).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasContentDescription(current), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(QUERY), TIMEOUT_MS)
        assertSame(before, composeRule.activity)
    }

    /** The switch's label while [shown] is the theme on screen, read from the app's strings. */
    private fun themeLabel(shown: Int): String {
        val activity = composeRule.activity
        val other = if (shown == SettingsR.string.settings_theme_light) {
            SettingsR.string.settings_theme_dark
        } else {
            SettingsR.string.settings_theme_light
        }
        return activity.getString(
            SettingsR.string.settings_theme_switch,
            activity.getString(shown),
            activity.getString(other)
        )
    }

    private companion object {
        const val QUERY = "from"
        const val EMPTY_LIST = "[]"
        const val TIMEOUT_MS = 10_000L
    }
}
