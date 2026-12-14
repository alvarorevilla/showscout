package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Section titles are headings, so TalkBack users can jump between sections. */
@RunWith(AndroidJUnit4::class)
class ScoutSectionTitleTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a section title WHEN rendered THEN it is a heading`() {
        // When
        composeRule.setContent {
            ScoutTheme { ScoutSectionTitle(text = TITLE) }
        }

        // Then
        val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        composeRule.onNodeWithText(TITLE).assert(isHeading)
    }

    private companion object {
        const val TITLE = "Highly rated"
    }
}
