package com.alvarorevilla.showscout.feature.shows.presentation.search

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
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
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetTopRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.Duration
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/**
 * Every way the field's text changes, through the real field and a real ViewModel, frame by frame:
 * the first frame that shows a new text never shows another text's rows. Typing and paste pass
 * through the field's edit path; the clear button, undo and a programmatic write do not, so the
 * screen must hold for all of them, not only for an edit hook.
 */
@RunWith(AndroidJUnit4::class)
class SearchFieldWritesTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = FakeShowRepository().apply {
        searchResults = mapOf(
            QUERY to Outcome.Success(listOf(aShow(id = FIRST_ID, name = QUERY_ROW))),
            LONGER_QUERY to Outcome.Success(listOf(aShow(id = SECOND_ID, name = LONGER_ROW))),
            NEWER_QUERY to Outcome.Success(listOf(aShow(id = THIRD_ID, name = NEWER_ROW)))
        )
        indexResult = Outcome.Success(listOf(aShow(id = TOP_ID, name = TOP_ROW)))
    }
    private val handle = SavedStateHandle(mapOf(KEY_QUERY to QUERY))
    private val viewModel = SearchViewModel(
        handle,
        SearchShowsUseCase(repository),
        GetTopRatedShowsUseCase(repository),
        TestNetworkMonitor(),
        FakeImagePreloader()
    )
    private val field get() = composeRule.onNodeWithTag(SearchTestTags.FIELD)

    /** The route on the restored query's rows; from here on, frames advance only on request. */
    private fun startOnRows() {
        composeRule.setContent {
            ScoutTheme { SearchRoute(onShowClick = { _, _ -> }, viewModel = viewModel) }
        }
        composeRule.onNodeWithText(QUERY_ROW).assertExists()
        composeRule.mainClock.autoAdvance = false
    }

    /** The next frame shows [text] in the field and none of [staleRows]. */
    private fun assertNextFrameShows(text: String, vararg staleRows: String) {
        composeRule.mainClock.advanceTimeByFrame()
        field.assert(hasText(text))
        staleRows.forEach { row -> composeRule.onNodeWithText(row).assertDoesNotExist() }
    }

    /**
     * Lets the ViewModel settle: its delays (debounce, loading delay) run on the main looper, whose
     * clock the compose clock does not move, so both are advanced.
     */
    private fun settle() = repeat(SETTLE_ROUNDS) {
        composeRule.mainClock.advanceTimeBy(SETTLE_MS)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(SETTLE_MS))
    }

    @Test
    fun `GIVEN rows WHEN the clear button is tapped THEN the next frame shows none of them`() {
        // Given
        startOnRows()

        // When
        composeRule.onNodeWithContentDescription(
            context.getString(DesignSystemR.string.scout_cd_clear_search)
        ).performClick()

        // Then: the field is blank and the rows are gone in the same frame
        assertNextFrameShows(EMPTY_QUERY, QUERY_ROW)
    }

    @Test
    fun `GIVEN rows WHEN the clear button is tapped THEN the top-rated list, requested once`() {
        // Given
        startOnRows()

        // When
        composeRule.onNodeWithContentDescription(
            context.getString(DesignSystemR.string.scout_cd_clear_search)
        ).performClick()
        settle()

        // Then: state and saved copy follow the field, the start list shows, loaded once
        assertEquals(EMPTY_QUERY, viewModel.state.value.query)
        assertEquals(EMPTY_QUERY, handle[KEY_QUERY])
        composeRule.onNodeWithText(TOP_ROW).assertExists()
        assertEquals(1, repository.indexRequests)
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
        field.performTextInputSelection(TextRange(0, QUERY.length))
        field.performSemanticsAction(SemanticsActions.PasteText)

        // Then
        assertNextFrameShows(NEWER_QUERY, QUERY_ROW)
    }

    @Test
    fun `GIVEN rows WHEN the text is written by code THEN the next frame shows none of them`() {
        // Given
        startOnRows()

        // When: a programmatic write, which no edit hook sees, announced as Compose does
        composeRule.runOnIdle {
            viewModel.query.setTextAndPlaceCursorAtEnd(NEWER_QUERY)
            Snapshot.sendApplyNotifications()
        }

        // Then
        assertNextFrameShows(NEWER_QUERY, QUERY_ROW)
    }

    @Test
    fun `GIVEN rows of a longer text WHEN undo restores the shorter one THEN none of them`() {
        // Given: "from" then " x" typed, searched and shown
        startOnRows()
        field.performClick()
        field.performTextInputSelection(TextRange(QUERY.length))
        field.performTextInput(MORE_TEXT)
        settle()
        composeRule.onNodeWithText(LONGER_ROW).assertExists()

        // When: undo (what Ctrl+Z runs), which restores the text without any edit hook
        composeRule.runOnIdle {
            viewModel.query.undoState.undo()
            Snapshot.sendApplyNotifications()
        }

        // Then: the frame that shows the restored text shows none of the longer text's rows
        assertNextFrameShows(QUERY, LONGER_ROW)
        settle()
        composeRule.onNodeWithText(QUERY_ROW).assertExists()
    }

    @Test
    fun `GIVEN rows WHEN cleared and searched before the next frame THEN the top-rated list`() {
        // Given
        startOnRows()

        // When: blank, then keyboard Search, both before the field's change is applied
        field.performTextReplacement(EMPTY_QUERY)
        field.performImeAction()
        settle()

        // Then: never left on the skeleton
        assertEquals(EMPTY_QUERY, viewModel.state.value.query)
        composeRule.onNodeWithText(TOP_ROW).assertExists()
        composeRule.onNodeWithContentDescription(context.getString(R.string.search_loading))
            .assertDoesNotExist()
    }

    private companion object {
        const val EMPTY_QUERY = ""
        const val QUERY = "from"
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

        /** Past the debounce, the request and the loading delay. */
        const val SETTLE_MS = 2_000L

        /** Frames, then the ViewModel's delays, then the frames that draw their result. */
        const val SETTLE_ROUNDS = 3
    }
}
