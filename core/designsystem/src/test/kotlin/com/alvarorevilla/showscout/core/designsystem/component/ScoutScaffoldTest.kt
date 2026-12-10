package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Snackbars through `ScoutSnackbarState` (features never touch Material's host), text buttons, and
 * the edge-to-edge split of the scaffold's padding (#86 R4).
 */
@RunWith(AndroidJUnit4::class)
class ScoutScaffoldTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a scaffold WHEN a message is shown THEN the snackbar displays it`() {
        // When
        composeRule.setContent {
            ScoutTheme {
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
            ScoutTheme {
                ScoutTextButton(text = LINK, onClick = { clicks++ })
            }
        }

        // When
        composeRule.onNodeWithText(LINK).performClick()

        // Then
        assertEquals(1, clicks)
    }

    @Test
    fun `GIVEN the scaffold padding WHEN the bottom is left to the scrolling content THEN only top and sides remain`() {
        // Given: physical sides, as the system-bar insets are (left is the end in right-to-left)
        val padding =
            PaddingValues.Absolute(
                left = START.dp,
                top = TOP.dp,
                right = END.dp,
                bottom = BOTTOM.dp
            )
        lateinit var frame: PaddingValues

        // When
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                frame = padding.withoutBottom()
            }
        }

        // Then: each side keeps its padding in a right-to-left layout (start is the right side)
        composeRule.runOnIdle {
            assertEquals(END.dp, frame.calculateStartPadding(LayoutDirection.Rtl))
            assertEquals(TOP.dp, frame.calculateTopPadding())
            assertEquals(START.dp, frame.calculateEndPadding(LayoutDirection.Rtl))
            assertEquals(0.dp, frame.calculateBottomPadding())
        }
    }

    private companion object {
        const val START = 1
        const val TOP = 2
        const val END = 3
        const val BOTTOM = 4
        const val MESSAGE = "No app can open this link"
        const val BODY = "Body"
        const val LINK = "Show data from TVMaze"
    }
}
