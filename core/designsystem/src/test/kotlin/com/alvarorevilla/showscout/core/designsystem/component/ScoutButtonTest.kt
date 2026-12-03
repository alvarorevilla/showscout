package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec A6: 48 dp minimum target; click and disabled state. */
@RunWith(AndroidJUnit4::class)
class ScoutButtonTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a button WHEN tapped THEN onClick is called and its touch target is 48 dp`() {
        // Given
        var clicks = 0
        composeRule.setContent {
            ScoutTheme(dynamicColor = false) { ScoutButton(text = LABEL, onClick = { clicks++ }) }
        }

        // When
        composeRule.onNodeWithText(LABEL).performClick()

        // Then
        assertEquals(1, clicks)
        composeRule.onNodeWithText(
            LABEL
        ).assertTouchHeightIsAtLeast(MIN_TARGET, composeRule.density)
    }

    @Test
    fun `GIVEN a disabled button WHEN rendered THEN it is not enabled`() {
        // When
        composeRule.setContent {
            ScoutTheme(dynamicColor = false) {
                ScoutButton(text = LABEL, onClick = {}, enabled = false)
            }
        }

        // Then
        composeRule.onNodeWithText(LABEL).assertIsNotEnabled()
    }

    private companion object {
        const val LABEL = "Retry"
        val MIN_TARGET = 48.dp
    }
}

/** Touch area (what a finger can hit), which Material extends beyond the drawn size. */
private fun SemanticsNodeInteraction.assertTouchHeightIsAtLeast(min: Dp, density: Density) {
    val height = with(density) { fetchSemanticsNode().touchBoundsInRoot.height.toDp() }
    assertTrue(height >= min, "$TOUCH_TOO_SMALL$height")
}

private const val TOUCH_TOO_SMALL = "Touch target below 48 dp: "
