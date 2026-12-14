package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.testing.assertTouchTargetIsAtLeast
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 48 dp minimum target; click. */
@RunWith(AndroidJUnit4::class)
class ScoutButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a button WHEN tapped THEN onClick`() {
        // Given
        var clicks = 0
        composeRule.setContent {
            ScoutTheme { ScoutButton(text = LABEL, onClick = { clicks++ }) }
        }

        // When
        composeRule.onNodeWithText(LABEL).performClick()

        // Then
        assertEquals(1, clicks)
    }

    @Test
    fun `GIVEN a button WHEN measured THEN its touch target is at least 48 dp`() {
        // When
        composeRule.setContent { ScoutTheme { ScoutButton(text = LABEL, onClick = {}) } }

        // Then
        composeRule.onNodeWithText(LABEL).assertTouchTargetIsAtLeast(composeRule.density)
    }

    private companion object {
        const val LABEL = "Retry"
    }
}
