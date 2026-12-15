package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Snackbars through `ScoutSnackbarState` (features never touch Material's host) and the
 * edge-to-edge split of the scaffold's padding.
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
    fun `GIVEN the scaffold padding WHEN the bottom goes to the content THEN top and sides stay`() {
        // Given: physical sides, as the system-bar insets are (the app is always left to right)
        val padding = PaddingValues.Absolute(START.dp, TOP.dp, END.dp, BOTTOM.dp)
        lateinit var frame: PaddingValues

        // When
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                frame = padding.withoutBottom()
            }
        }

        // Then: each side keeps its padding
        composeRule.runOnIdle {
            assertEquals(START.dp, frame.calculateStartPadding(LayoutDirection.Ltr))
            assertEquals(TOP.dp, frame.calculateTopPadding())
            assertEquals(END.dp, frame.calculateEndPadding(LayoutDirection.Ltr))
            assertEquals(0.dp, frame.calculateBottomPadding())
        }
    }

    private companion object {
        const val START = 1
        const val TOP = 2
        const val END = 3
        const val BOTTOM = 4
        const val MESSAGE = "No app can open this link."
        const val BODY = "Body"
    }
}
