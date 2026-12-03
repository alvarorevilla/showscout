package com.alvarorevilla.showscout.core.ui.state

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.R
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec A2: the action matches the recovery, and the message is announced. */
@RunWith(AndroidJUnit4::class)
class ScoutErrorTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var retries = 0
    private var backs = 0

    private fun text(@StringRes id: Int) =
        ApplicationProvider.getApplicationContext<Context>().getString(id)

    private fun render(error: DataError) = composeRule.setContent {
        ScoutTheme(dynamicColor = false) {
            ScoutError(error = error.toErrorUi(), onRetry = { retries++ }, onBack = { backs++ })
        }
    }

    @Test
    fun `GIVEN a network error WHEN tapping Retry THEN retry, and the user is told it retries online`() {
        // Given
        render(DataError.Network)

        // When
        composeRule.onNodeWithText(text(R.string.action_retry)).performClick()

        // Then
        assertEquals(1, retries)
        composeRule.onNodeWithText(text(R.string.error_retry_when_online)).assertExists()
        composeRule.onNodeWithText(text(R.string.action_back)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN not found WHEN tapping Back THEN back, and there is no Retry`() {
        // Given
        render(DataError.NotFound)

        // When
        composeRule.onNodeWithText(text(R.string.action_back)).performClick()

        // Then
        assertEquals(1, backs)
        composeRule.onNodeWithText(text(R.string.action_retry)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN not found on a screen with nowhere to go back WHEN rendered THEN Retry instead`() {
        // When
        composeRule.setContent {
            ScoutTheme(dynamicColor = false) {
                ScoutError(error = DataError.NotFound.toErrorUi(), onRetry = { retries++ })
            }
        }
        composeRule.onNodeWithText(text(R.string.action_retry)).performClick()

        // Then
        assertEquals(1, retries)
        composeRule.onNodeWithText(text(R.string.action_back)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a server error WHEN rendered THEN Retry without the online note`() {
        // When
        render(DataError.Server(SERVER_ERROR))

        // Then
        composeRule.onNodeWithText(text(R.string.action_retry))
            .assertTouchHeightIsAtLeast(MIN_TARGET, composeRule.density)
        composeRule.onNodeWithText(text(R.string.error_retry_when_online)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN an error WHEN rendered THEN the message is a polite live region`() {
        // When
        render(DataError.Unknown)

        // Then
        composeRule.onNodeWithText(text(R.string.error_unknown))
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
    }

    private companion object {
        const val SERVER_ERROR = 500
        val MIN_TARGET = 48.dp
    }
}

/** Touch area (what a finger can hit), which Material extends beyond the drawn size. */
private fun SemanticsNodeInteraction.assertTouchHeightIsAtLeast(min: Dp, density: Density) {
    val height = with(density) { fetchSemanticsNode().touchBoundsInRoot.height.toDp() }
    assertTrue(height >= min, "$TOUCH_TOO_SMALL$height")
}

private const val TOUCH_TOO_SMALL = "Touch target below 48 dp: "
