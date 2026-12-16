package com.alvarorevilla.showscout.core.designsystem.component

import android.content.Context
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.designsystem.R
import com.alvarorevilla.showscout.core.designsystem.testing.assertTouchTargetIsAtLeast
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The field searches from the keyboard and clears itself with a 48 dp button. */
@RunWith(AndroidJUnit4::class)
class ScoutSearchFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val clearDescription =
        ApplicationProvider.getApplicationContext<Context>()
            .getString(R.string.scout_clear_search)

    private val field = TextFieldState()
    private var searches = 0

    private fun setField() = composeRule.setContent {
        ScoutTheme {
            ScoutSearchField(
                state = field,
                onSearch = { searches++ },
                placeholder = PLACEHOLDER,
                modifier = Modifier.testTag(FIELD)
            )
        }
    }

    @Test
    fun `GIVEN text WHEN pressing the keyboard Search action THEN onSearch is called`() {
        // Given
        setField()
        composeRule.onNodeWithTag(FIELD).performTextInput(QUERY)

        // When
        composeRule.onNodeWithTag(FIELD).performImeAction()

        // Then
        assertEquals(1, searches)
    }

    @Test
    fun `GIVEN an empty field WHEN shown THEN there is no clear button`() {
        // When
        setField()

        // Then
        composeRule.onNodeWithContentDescription(clearDescription).assertDoesNotExist()
    }

    @Test
    fun `GIVEN text WHEN tapping clear THEN the field is empty`() {
        // Given
        setField()
        composeRule.onNodeWithTag(FIELD).performTextInput(QUERY)

        // When
        composeRule.onNodeWithContentDescription(clearDescription).performClick()

        // Then
        assertEquals(CLEARED_TEXT, field.text.toString())
        composeRule.onNodeWithContentDescription(clearDescription).assertDoesNotExist()
    }

    @Test
    fun `GIVEN text WHEN the clear button is measured THEN its touch target is at least 48 dp`() {
        // Given
        setField()

        // When
        composeRule.onNodeWithTag(FIELD).performTextInput(QUERY)

        // Then
        composeRule.onNodeWithContentDescription(clearDescription)
            .assertTouchTargetIsAtLeast(composeRule.density)
    }

    @Test
    fun `GIVEN typed text WHEN rendered THEN the field shows it`() {
        // Given
        setField()

        // When
        composeRule.onNodeWithTag(FIELD).performTextInput(QUERY)

        // Then
        composeRule.onNodeWithTag(FIELD).assertTextEquals(QUERY, includeEditableText = true)
    }

    @Test
    fun `GIVEN text in the field WHEN read by TalkBack THEN it keeps its name and its text`() {
        // Given
        setField()

        // When
        composeRule.onNodeWithTag(FIELD).performTextInput(QUERY)

        // Then: the placeholder is gone from the screen, but still names the field as its hint
        composeRule.onNodeWithTag(FIELD)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.HintText, PLACEHOLDER))
            .assertTextEquals(QUERY, includeEditableText = true)
    }

    @Test
    fun `GIVEN text WHEN tapping clear THEN the field has the focus`() {
        // Given: text the field did not receive by typing, so it is not focused yet
        field.setTextAndPlaceCursorAtEnd(QUERY)
        setField()

        // When
        composeRule.onNodeWithContentDescription(clearDescription).performClick()

        // Then: the clear button is gone; the focus goes to the field, not lost
        composeRule.onNodeWithContentDescription(clearDescription).assertDoesNotExist()
        composeRule.onNodeWithTag(FIELD).assertIsFocused()
    }

    private companion object {
        const val FIELD = "field"
        const val CLEARED_TEXT = ""
        const val QUERY = "from"
        const val PLACEHOLDER = "Search for a show"
    }
}
