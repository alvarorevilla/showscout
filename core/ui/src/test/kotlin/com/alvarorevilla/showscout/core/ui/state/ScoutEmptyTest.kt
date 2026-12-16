package com.alvarorevilla.showscout.core.ui.state

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The empty state is announced, like errors, without moving focus. */
@RunWith(AndroidJUnit4::class)
class ScoutEmptyTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN an empty state WHEN rendered THEN the message is a polite live region`() {
        // When
        composeRule.setContent { ScoutTheme { ScoutEmpty(message = MESSAGE) } }

        // Then
        composeRule.onNodeWithText(MESSAGE)
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
    }

    private companion object {
        const val MESSAGE = "No shows found."
    }
}
