package com.alvarorevilla.showscout.core.ui.effect

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.component.ScoutScaffold
import com.alvarorevilla.showscout.core.designsystem.component.rememberScoutSnackbarState
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.ui.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A route's message effect becomes a snackbar with the resource's text; a newer one replaces it. */
@RunWith(AndroidJUnit4::class)
class MessageShowerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `GIVEN a route WHEN a message is shown THEN the snackbar shows its text`() {
        // Given
        val showMessage = routeWithSnackbar()

        // When
        composeRule.runOnIdle { showMessage(R.string.error_unknown) }
        composeRule.mainClock.advanceTimeBy(SNACKBAR_SHOWN_MS)

        // Then
        composeRule.onNodeWithText(context.getString(R.string.error_unknown)).assertExists()
    }

    @Test
    fun `GIVEN messages shown at once WHEN the frames run THEN only the newest is on screen`() {
        // Given
        val showMessage = routeWithSnackbar()

        // When: a link tapped twice with no app to open it
        composeRule.runOnIdle {
            showMessage(R.string.error_unknown)
            showMessage(R.string.error_network)
        }
        composeRule.mainClock.advanceTimeBy(SNACKBAR_SHOWN_MS)

        // Then
        composeRule.onNodeWithText(context.getString(R.string.error_network)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.error_unknown)).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a message on screen WHEN another is shown THEN it replaces the first`() {
        // Given
        val showMessage = routeWithSnackbar()
        composeRule.runOnIdle { showMessage(R.string.error_unknown) }
        composeRule.mainClock.advanceTimeBy(SNACKBAR_SHOWN_MS)

        // When
        composeRule.runOnIdle { showMessage(R.string.error_network) }
        composeRule.mainClock.advanceTimeBy(SNACKBAR_SHOWN_MS)

        // Then: well before the first one's 4 s timeout
        composeRule.onNodeWithText(context.getString(R.string.error_network)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.error_unknown)).assertDoesNotExist()
    }

    /** A route's message shower over a scaffold, with the clock stopped so no snackbar times out. */
    private fun routeWithSnackbar(): (Int) -> Unit {
        lateinit var showMessage: (Int) -> Unit
        composeRule.setContent {
            ScoutTheme {
                val snackbar = rememberScoutSnackbarState()
                showMessage = rememberMessageShower(snackbar)
                ScoutScaffold(snackbarState = snackbar) {}
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        return showMessage
    }

    private companion object {
        /** Enough frames for the snackbar to appear, far from its 4 s timeout. */
        const val SNACKBAR_SHOWN_MS = 500L
    }
}
