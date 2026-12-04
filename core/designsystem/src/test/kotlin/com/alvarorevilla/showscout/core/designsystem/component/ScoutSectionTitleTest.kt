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
            ScoutTheme(dynamicColor = false) { ScoutSectionTitle(text = TITLE) }
        }

        // Then
        composeRule.onNodeWithText(
            TITLE
        ).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    private companion object {
        const val TITLE = "Top rated"
    }
}
