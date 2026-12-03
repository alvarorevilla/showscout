package com.alvarorevilla.showscout.core.designsystem.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Spec A3–A5: the field caps its input, searches from the keyboard and clears itself. */
@RunWith(AndroidJUnit4::class)
class ScoutSearchFieldTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val clearDescription =
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getString(R.string.scout_cd_clear_search)

    private var query by mutableStateOf(EMPTY)
    private var searches = 0

    private fun setField() = composeRule.setContent {
        ScoutTheme(dynamicColor = false) {
            var text by remember { mutableStateOf(EMPTY) }
            ScoutSearchField(
                query = text,
                onQueryChange = {
                    text = it
                    query = it
                },
                onSearch = { searches++ },
                placeholder = PLACEHOLDER,
                modifier = Modifier.testTag(FIELD)
            )
        }
    }

    @Test
    fun `GIVEN 101 characters typed WHEN the field updates THEN it holds 100`() {
        // Given
        setField()

        // When
        composeRule.onNodeWithTag(FIELD).performTextInput(LETTER.repeat(LIMIT + 1))

        // Then
        assertEquals(LETTER.repeat(LIMIT), query)
        assertEquals(LIMIT, ScoutSearchFieldDefaults.MAX_LENGTH)
    }

    @Test
    fun `GIVEN an emoji across the limit WHEN typed THEN it is dropped whole, never cut in half`() {
        // Given
        setField()

        // When: 99 letters + an emoji of two chars = 101 chars
        composeRule.onNodeWithTag(FIELD).performTextInput(LETTER.repeat(LIMIT - 1) + EMOJI)

        // Then
        assertEquals(LETTER.repeat(LIMIT - 1), query)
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
    fun `GIVEN an empty field THEN there is no clear button`() {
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
        assertEquals(EMPTY, query)
        composeRule.onNodeWithContentDescription(clearDescription).assertDoesNotExist()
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

    private companion object {
        const val FIELD = "field"
        const val EMPTY = ""
        const val QUERY = "girls"
        const val LETTER = "a"
        const val EMOJI = "📺"
        const val LIMIT = 100
        const val PLACEHOLDER = "Search for a show"
    }
}
