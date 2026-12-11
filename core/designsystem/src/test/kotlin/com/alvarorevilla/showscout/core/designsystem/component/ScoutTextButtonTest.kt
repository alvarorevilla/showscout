package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A text button reports its tap. */
@RunWith(AndroidJUnit4::class)
class ScoutTextButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a text button WHEN tapped THEN onClick`() {
        // Given
        var clicks = 0
        composeRule.setContent {
            ScoutTheme {
                ScoutTextButton(text = LABEL, onClick = { clicks++ })
            }
        }

        // When
        composeRule.onNodeWithText(LABEL).performClick()

        // Then
        assertEquals(1, clicks)
    }

    private companion object {
        const val LABEL = "Show data from TVMaze"
    }
}
