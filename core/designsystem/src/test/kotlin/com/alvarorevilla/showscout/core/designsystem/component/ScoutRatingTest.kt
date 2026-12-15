package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * One decimal, read as "Rating 8.0 out of 10" rather than a bare number, in English whatever the
 * phone's language.
 */
@RunWith(AndroidJUnit4::class)
class ScoutRatingTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun render() = composeRule.setContent {
        ScoutTheme { ScoutRating(RATING) }
    }

    @Test
    fun `GIVEN a rating WHEN shown THEN decimal point and a label out of 10`() {
        // When
        render()

        // Then
        composeRule.onNodeWithText(ENGLISH, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription(LABEL).assertExists()
    }

    @Test
    @Config(qualifiers = SPANISH)
    fun `GIVEN the phone in Spanish WHEN a rating is shown THEN decimal point`() {
        // When
        render()

        // Then
        composeRule.onNodeWithText(ENGLISH, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription(LABEL).assertExists()
    }

    private companion object {
        const val RATING = 8.5
        const val ENGLISH = "8.5"
        const val LABEL = "Rating 8.5 out of 10"
        const val SPANISH = "es"
    }
}
