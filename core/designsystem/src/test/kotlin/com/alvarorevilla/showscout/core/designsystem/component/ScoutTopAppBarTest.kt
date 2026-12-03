package com.alvarorevilla.showscout.core.designsystem.component

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec A6: back navigation, heading semantics and touch targets. */
@RunWith(AndroidJUnit4::class)
class ScoutTopAppBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val backDescription =
        ApplicationProvider.getApplicationContext<Context>().getString(R.string.scout_cd_back)

    @Test
    fun `GIVEN a top bar with back WHEN tapping back THEN onBack is called`() {
        // Given
        var backs = 0
        composeRule.setContent {
            ScoutTheme(dynamicColor = false) { ScoutTopAppBar(title = TITLE, onBack = { backs++ }) }
        }

        // When
        composeRule.onNodeWithContentDescription(backDescription).performClick()

        // Then
        assertEquals(1, backs)
        // Touch target, not drawn size: Material draws the icon button at 40 dp and extends
        // its touch area to the 48 dp accessibility minimum.
        composeRule.onNodeWithContentDescription(
            backDescription
        ).assertTouchHeightIsEqualTo(MIN_TARGET)
    }

    @Test
    fun `GIVEN a top bar without back WHEN rendered THEN no back button and the title is a heading`() {
        // When
        composeRule.setContent {
            ScoutTheme(dynamicColor = false) { ScoutTopAppBar(title = TITLE) }
        }

        // Then
        composeRule.onNodeWithContentDescription(backDescription).assertDoesNotExist()
        composeRule.onNodeWithText(
            TITLE
        ).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    private companion object {
        const val TITLE = "ShowScout"
        val MIN_TARGET = 48.dp
    }
}
