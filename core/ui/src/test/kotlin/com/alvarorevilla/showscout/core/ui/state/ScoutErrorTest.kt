package com.alvarorevilla.showscout.core.ui.state

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.R
import com.alvarorevilla.showscout.core.ui.error.toErrorUi
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The action matches the recovery, and the message is announced. */
@RunWith(AndroidJUnit4::class)
class ScoutErrorTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var retries = 0
    private var backs = 0

    private fun text(@StringRes id: Int) =
        ApplicationProvider.getApplicationContext<Context>().getString(id)

    /** The note that a network error retries by itself when the connection comes back. */
    private val retryNote get() = text(R.string.error_retry_when_connection_returns)

    private fun render(error: DataError, isOffline: Boolean = false) = composeRule.setContent {
        ScoutTheme {
            ScoutError(
                error = error.toErrorUi(),
                isOffline = isOffline,
                onRetry = { retries++ },
                onBack = { backs++ }
            )
        }
    }

    /** A screen with no Back to offer: the error falls back to Retry. */
    private fun renderWithoutBack(error: DataError) = composeRule.setContent {
        ScoutTheme {
            ScoutError(error = error.toErrorUi(), isOffline = false, onRetry = { retries++ })
        }
    }

    @Test
    fun `GIVEN a network error WHEN tapping Retry THEN it retries`() {
        // Given
        render(DataError.Network)

        // When
        composeRule.onNodeWithText(text(R.string.action_retry)).performClick()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN a network error while offline WHEN rendered THEN the note says it retries itself`() {
        // When
        render(DataError.Network, isOffline = true)

        // Then
        composeRule.onNodeWithText(retryNote).assertExists()
    }

    @Test
    fun `GIVEN a network error while online WHEN rendered THEN no note about retrying itself`() {
        // When: a connection failed while the device reports online; no reconnection will come
        render(DataError.Network, isOffline = false)

        // Then: the message and Retry only
        composeRule.onNodeWithText(retryNote).assertDoesNotExist()
        composeRule.onNodeWithText(text(R.string.error_network)).assertExists()
        composeRule.onNodeWithText(text(R.string.action_retry)).assertExists()
    }

    @Test
    fun `GIVEN a network error while offline WHEN rendered THEN the offline icon`() {
        // When
        render(DataError.Network, isOffline = true)

        // Then
        composeRule.onNodeWithTag(ScoutErrorTestTags.OFFLINE_ICON).assertExists()
    }

    @Test
    fun `GIVEN a network error while online WHEN rendered THEN the generic error icon`() {
        // When: an offline icon would say the device is offline, and it is not
        render(DataError.Network, isOffline = false)

        // Then
        composeRule.onNodeWithTag(ScoutErrorTestTags.ERROR_ICON).assertExists()
    }

    @Test
    fun `GIVEN a server error while offline WHEN rendered THEN the generic error icon`() {
        // When: only a network error is drawn as offline
        render(DataError.Server(SERVER_ERROR), isOffline = true)

        // Then
        composeRule.onNodeWithTag(ScoutErrorTestTags.ERROR_ICON).assertExists()
    }

    @Test
    fun `GIVEN a network error WHEN rendered THEN no Back`() {
        // When
        render(DataError.Network)

        // Then
        composeRule.onNodeWithText(text(R.string.action_back)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a network error WHEN rendered THEN nothing says the device is offline`() {
        // When: the same error comes from a failed connection while the device is online
        render(DataError.Network)

        // Then
        listOf(OFFLINE, BACK_ONLINE).forEach { claim ->
            composeRule.onNodeWithText(claim, substring = true, ignoreCase = true)
                .assertDoesNotExist()
        }
    }

    @Test
    fun `GIVEN a window too short for the state WHEN scrolled to Retry THEN shown, it retries`() {
        // Given: landscape with a large font leaves less height than the icon, texts and button
        // need
        composeRule.setContent {
            ScoutTheme {
                Box(Modifier.height(SHORT_WINDOW)) {
                    ScoutError(
                        error = DataError.Network.toErrorUi(),
                        isOffline = true,
                        onRetry = { retries++ },
                        onBack = {}
                    )
                }
            }
        }

        // When
        composeRule.onNodeWithText(
            text(R.string.action_retry)
        ).performScrollTo().assertIsDisplayed().performClick()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN not found WHEN tapping Back THEN back`() {
        // Given
        render(DataError.NotFound)

        // When
        composeRule.onNodeWithText(text(R.string.action_back)).performClick()

        // Then
        assertEquals(1, backs)
    }

    @Test
    fun `GIVEN not found WHEN rendered THEN no Retry`() {
        // When
        render(DataError.NotFound)

        // Then
        composeRule.onNodeWithText(text(R.string.action_retry)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN not found with nowhere to go back WHEN tapping Retry THEN it retries`() {
        // Given
        renderWithoutBack(DataError.NotFound)

        // When
        composeRule.onNodeWithText(text(R.string.action_retry)).performClick()

        // Then
        assertEquals(1, retries)
    }

    @Test
    fun `GIVEN not found with nowhere to go back WHEN rendered THEN no Back`() {
        // When
        renderWithoutBack(DataError.NotFound)

        // Then
        composeRule.onNodeWithText(text(R.string.action_back)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a server error WHEN rendered THEN Retry`() {
        // When
        render(DataError.Server(SERVER_ERROR))

        // Then
        composeRule.onNodeWithText(text(R.string.action_retry)).assertExists()
    }

    @Test
    fun `GIVEN a server error while offline WHEN rendered THEN no note about retrying itself`() {
        // When: only a network error retries on a reconnection
        render(DataError.Server(SERVER_ERROR), isOffline = true)

        // Then
        composeRule.onNodeWithText(retryNote).assertDoesNotExist()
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
        val SHORT_WINDOW = 120.dp
        const val SERVER_ERROR = 500
        const val OFFLINE = "offline"
        const val BACK_ONLINE = "back online"
    }
}
