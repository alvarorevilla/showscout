package com.alvarorevilla.showscout.feature.shows.presentation.search.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.designsystem.R as DesignSystemR
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.search.BLANK_QUERY
import com.alvarorevilla.showscout.feature.shows.presentation.search.KEY_QUERY
import com.alvarorevilla.showscout.feature.shows.presentation.search.searchViewModel
import com.alvarorevilla.showscout.feature.shows.testing.FROM_QUERY
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Whatever writes the field, the first frame of a new text never shows another text's rows. */
@RunWith(AndroidJUnit4::class)
class SearchFieldWritesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = FakeShowRepository().apply {
        searchResultsByQuery = mapOf(
            FROM_QUERY to Outcome.Success(listOf(aShow(id = FIRST_ID, name = QUERY_ROW))),
            LONGER_QUERY to Outcome.Success(listOf(aShow(id = SECOND_ID, name = LONGER_ROW))),
            NEWER_QUERY to Outcome.Success(listOf(aShow(id = THIRD_ID, name = NEWER_ROW)))
        )
        indexResult = Outcome.Success(listOf(aShow(id = TOP_ID, name = TOP_ROW)))
    }
    private val handle = SavedStateHandle(mapOf(KEY_QUERY to FROM_QUERY))
    private val viewModel = searchViewModel(repository, handle)
    private val field get() = composeRule.onNodeWithTag(SearchTestTags.FIELD)

    /** The route on the restored query's rows; from here on, frames advance only on request. */
    private fun startOnRows() {
        composeRule.setContent {
            ScoutTheme { SearchRoute(onShowClick = { _, _ -> }, viewModel = viewModel) }
        }
        composeRule.onNodeWithText(QUERY_ROW).assertExists()
        composeRule.mainClock.autoAdvance = false
    }

    /** The route on the rows of "from x", typed after the restored "from". */
    private fun startOnLongerRows() {
        startOnRows()
        field.performClick()
        field.performTextInputSelection(TextRange(FROM_QUERY.length))
        field.performTextInput(MORE_TEXT)
        composeRule.settle()
        composeRule.onNodeWithText(LONGER_ROW).assertExists()
    }

    /** The next frame shows [text] in the field and none of [staleRows]. */
    private fun assertNextFrameShows(text: String, vararg staleRows: String) {
        composeRule.nextDeviceFrame()
        field.assert(hasText(text))
        staleRows.forEach { row -> composeRule.onNodeWithText(row).assertDoesNotExist() }
    }

    @Test
    fun `GIVEN rows WHEN the clear button is tapped THEN the next frame shows none of them`() {
        // Given
        startOnRows()

        // When
        composeRule.onNodeWithContentDescription(
            context.getString(DesignSystemR.string.scout_clear_search)
        ).performClick()

        // Then: the field is blank and the rows are gone in the same frame
        assertNextFrameShows(BLANK_QUERY, QUERY_ROW)
    }

    @Test
    fun `GIVEN rows WHEN the clear button is tapped THEN the highly rated list, requested once`() {
        // Given
        startOnRows()

        // When
        composeRule.onNodeWithContentDescription(
            context.getString(DesignSystemR.string.scout_clear_search)
        ).performClick()
        composeRule.settle()

        // Then: state and saved copy follow the field, the start list shows, loaded once
        assertEquals(BLANK_QUERY, viewModel.state.value.query)
        assertEquals(BLANK_QUERY, handle[KEY_QUERY])
        composeRule.onNodeWithText(TOP_ROW).assertExists()
        assertEquals(1, repository.indexRequestCount)
    }

    @Test
    fun `GIVEN rows WHEN the text is replaced by an edit THEN the next frame shows none of them`() {
        // Given
        startOnRows()

        // When
        field.performTextReplacement(NEWER_QUERY)

        // Then
        assertNextFrameShows(NEWER_QUERY, QUERY_ROW)
    }

    @Test
    fun `GIVEN rows WHEN a text is pasted over them THEN the next frame shows none of them`() {
        // Given
        startOnRows()
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(CLIP_LABEL, NEWER_QUERY))

        // When: the whole text selected, then the field's paste action
        field.performTextInputSelection(TextRange(0, FROM_QUERY.length))
        field.performSemanticsAction(SemanticsActions.PasteText)

        // Then
        assertNextFrameShows(NEWER_QUERY, QUERY_ROW)
    }

    @Test
    fun `GIVEN rows WHEN the text is written by code THEN the next frame shows none of them`() {
        // Given
        startOnRows()

        // When: a programmatic write, which no edit hook sees, announced by the next frame
        composeRule.runOnIdle { viewModel.searchField.setTextAndPlaceCursorAtEnd(NEWER_QUERY) }

        // Then
        assertNextFrameShows(NEWER_QUERY, QUERY_ROW)
    }

    @Test
    fun `GIVEN rows of a longer text WHEN undo restores the shorter one THEN none of them`() {
        // Given: "from" then " x" typed, searched and shown
        startOnLongerRows()

        // When: undo (what Ctrl+Z runs), which no edit hook sees, announced by the next frame
        composeRule.runOnIdle { viewModel.searchField.undoState.undo() }

        // Then: the frame that shows the restored text shows none of the longer text's rows
        assertNextFrameShows(FROM_QUERY, LONGER_ROW)
    }

    @Test
    fun `GIVEN rows of a longer text WHEN undo restores the shorter one THEN its rows, settled`() {
        // Given
        startOnLongerRows()

        // When
        composeRule.runOnIdle { viewModel.searchField.undoState.undo() }
        composeRule.settle()

        // Then
        composeRule.onNodeWithText(QUERY_ROW).assertExists()
    }

    @Test
    fun `GIVEN rows WHEN cleared and searched before the next frame THEN the highly rated list`() {
        // Given
        startOnRows()

        // When: blank, then keyboard Search, both before the field's change is applied
        field.performTextReplacement(BLANK_QUERY)
        field.performImeAction()
        composeRule.settle()

        // Then: never left on the skeleton
        assertEquals(BLANK_QUERY, viewModel.state.value.query)
        composeRule.onNodeWithText(TOP_ROW).assertExists()
        composeRule.onNodeWithContentDescription(context.getString(R.string.search_loading))
            .assertDoesNotExist()
    }

    private companion object {
        const val MORE_TEXT = " x"
        const val LONGER_QUERY = "from x"
        const val NEWER_QUERY = "lost"
        const val QUERY_ROW = "FROM"
        const val LONGER_ROW = "FROM X"
        const val NEWER_ROW = "LOST"
        const val TOP_ROW = "TOPSHOW"
        const val CLIP_LABEL = "query"
        const val FIRST_ID = 1
        const val SECOND_ID = 2
        const val THIRD_ID = 3
        const val TOP_ID = 4
    }
}
