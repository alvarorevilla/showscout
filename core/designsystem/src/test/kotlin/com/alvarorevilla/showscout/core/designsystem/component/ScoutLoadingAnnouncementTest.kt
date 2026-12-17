package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A loading skeleton is one node for TalkBack: its description, said politely, nothing inside. */
@RunWith(AndroidJUnit4::class)
class ScoutLoadingAnnouncementTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN a skeleton WHEN announced THEN one polite node with the description only`() {
        // When
        composeRule.setContent {
            ScoutTheme {
                Column(Modifier.testTag(SKELETON).scoutLoadingAnnouncement(DESCRIPTION)) {
                    ScoutText(INNER_TEXT)
                }
            }
        }

        // Then
        composeRule.onNodeWithTag(SKELETON)
            .assertContentDescriptionEquals(DESCRIPTION)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, POLITE))
        composeRule.onNodeWithText(INNER_TEXT).assertDoesNotExist()
    }

    private companion object {
        const val SKELETON = "skeleton"
        const val DESCRIPTION = "Loading results"
        const val INNER_TEXT = "Placeholder"
        val POLITE = LiveRegionMode.Polite
    }
}
