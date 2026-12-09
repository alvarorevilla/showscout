package com.alvarorevilla.showscout

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Smoke test for the app shell (spec A2, issue #1): the real `MainActivity`, with the real Hilt
 * application, starts on the JVM through Robolectric and renders the placeholder screen.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `GIVEN the app is installed WHEN MainActivity starts THEN the app name is displayed`() {
        // Given
        val appName = composeRule.activity.getString(R.string.app_name)

        // When: the activity was launched by the rule; it draws once the settings are read (DataStore)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText(appName).fetchSemanticsNodes().isNotEmpty()
        }

        // Then
        composeRule.onNodeWithText(appName).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
