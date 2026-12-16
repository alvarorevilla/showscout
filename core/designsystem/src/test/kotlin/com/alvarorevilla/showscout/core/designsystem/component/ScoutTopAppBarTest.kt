package com.alvarorevilla.showscout.core.designsystem.component

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.testing.assertTouchTargetIsAtLeast
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutDarkColorScheme
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * Light/dark change in one frame (transparent bar), back navigation, heading semantics and touch
 * targets.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real pixels for the light/dark change
class ScoutTopAppBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val backDescription =
        ApplicationProvider.getApplicationContext<Context>().getString(R.string.scout_back)

    @Test
    fun `GIVEN light WHEN switched to dark THEN the bar is dark on the next frame, not fading`() {
        // Given: on the screen's background, as in ScoutScaffold
        var dark by mutableStateOf(false)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            ScoutTheme(darkTheme = dark) {
                Box(Modifier.background(ScoutTheme.colors.background)) {
                    ScoutTopAppBar(title = TITLE, modifier = Modifier.testTag(BAR))
                }
            }
        }

        // When
        dark = true
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeByFrame()

        // Then: no color animation, which would leave the bar a frame behind (Material's does)
        val corner = composeRule.onNodeWithTag(BAR).captureToImage().toPixelMap()[CORNER, CORNER]
        assertEquals(ScoutDarkColorScheme.background, corner)
    }

    @Test
    fun `GIVEN a top bar with back WHEN tapping back THEN onBack is called`() {
        // Given
        var backs = 0
        composeRule.setContent {
            ScoutTheme { ScoutTopAppBar(title = TITLE, onBack = { backs++ }) }
        }

        // When
        composeRule.onNodeWithContentDescription(backDescription).performClick()

        // Then
        assertEquals(1, backs)
    }

    @Test
    fun `GIVEN a top bar with back WHEN rendered THEN back has a 48 dp touch target`() {
        // When
        composeRule.setContent {
            ScoutTheme { ScoutTopAppBar(title = TITLE, onBack = {}) }
        }

        // Then: touch target, not drawn size: Material draws the icon button at 40 dp and extends
        // its touch area to the 48 dp accessibility minimum
        composeRule.onNodeWithContentDescription(backDescription)
            .assertTouchTargetIsAtLeast(composeRule.density)
    }

    @Test
    fun `GIVEN a top bar without back WHEN rendered THEN no back button`() {
        // When
        composeRule.setContent {
            ScoutTheme { ScoutTopAppBar(title = TITLE) }
        }

        // Then
        composeRule.onNodeWithContentDescription(backDescription).assertDoesNotExist()
    }

    @Test
    fun `GIVEN a top bar WHEN read by TalkBack THEN the title is a heading`() {
        // When
        composeRule.setContent {
            ScoutTheme { ScoutTopAppBar(title = TITLE) }
        }

        // Then
        composeRule.onNodeWithText(TITLE)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    private companion object {
        const val BAR = "bar"
        const val CORNER = 2
        const val TITLE = "ShowScout"
    }
}
