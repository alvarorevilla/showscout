package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Snackbars through `ScoutSnackbarState` (features never touch Material's host) and text buttons. */
@RunWith(AndroidJUnit4::class)
class ScoutScaffoldTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a scaffold WHEN a message is shown THEN the snackbar displays it`() {
        // When
        composeRule.setContent {
            ScoutTheme(dynamicColor = false) {
                val snackbar = rememberScoutSnackbarState()
                LaunchedEffect(Unit) { snackbar.show(MESSAGE) }
                ScoutScaffold(snackbarState = snackbar) { ScoutText(BODY) }
            }
        }

        // Then
        composeRule.onNodeWithText(MESSAGE).assertExists()
        composeRule.onNodeWithText(BODY).assertExists()
    }

    @Test
    fun `GIVEN a text button WHEN tapped THEN onClick`() {
        // Given
        var clicks = 0
        composeRule.setContent {
            ScoutTheme(dynamicColor = false) {
                ScoutTextButton(text = LINK, onClick = { clicks++ })
            }
        }

        // When
        composeRule.onNodeWithText(LINK).performClick()

        // Then
        assertEquals(1, clicks)
    }

    private companion object {
        const val MESSAGE = "No app can open this link"
        const val BODY = "Body"
        const val LINK = "Show data from TVMaze"
    }
}
