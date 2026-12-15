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

/** A route's message effect becomes a snackbar with the resource's text, without waiting for it. */
@RunWith(AndroidJUnit4::class)
class MessageShowerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `GIVEN a route WHEN a message is shown THEN the snackbar shows its text`() {
        // Given
        lateinit var showMessage: (Int) -> Unit
        composeRule.setContent {
            ScoutTheme {
                val snackbar = rememberScoutSnackbarState()
                showMessage = rememberMessageShower(snackbar)
                ScoutScaffold(snackbarState = snackbar) {}
            }
        }
        composeRule.waitForIdle()
        // The clock stops, so the snackbar never times out before the check.
        composeRule.mainClock.autoAdvance = false

        // When
        composeRule.runOnIdle { showMessage(R.string.error_unknown) }
        composeRule.mainClock.advanceTimeBy(SNACKBAR_SHOWN_MS)

        // Then
        composeRule.onNodeWithText(context.getString(R.string.error_unknown)).assertExists()
    }

    private companion object {
        /** Enough frames for the snackbar to appear, far from its 4 s timeout. */
        const val SNACKBAR_SHOWN_MS = 500L
    }
}
