package com.alvarorevilla.showscout.core.designsystem.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.test.assertFailsWith
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The touch-target helper every component test relies on: it passes at 48 dp, fails below. */
@RunWith(AndroidJUnit4::class)
class ScoutTouchTargetsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a 48 dp node WHEN its touch target is checked THEN it passes`() {
        // Given
        composeRule.setContent { Box(Modifier.size(48.dp).testTag(TAG)) }

        // When / Then
        composeRule.onNodeWithTag(TAG).assertTouchTargetIsAtLeast(composeRule.density)
    }

    @Test
    fun `GIVEN a 47 dp node WHEN its touch target is checked THEN it fails`() {
        // Given
        composeRule.setContent { Box(Modifier.size(47.dp).testTag(TAG)) }

        // When / Then
        assertFailsWith<AssertionError> {
            composeRule.onNodeWithTag(TAG).assertTouchTargetIsAtLeast(composeRule.density)
        }
    }

    private companion object {
        const val TAG = "target"
    }
}
