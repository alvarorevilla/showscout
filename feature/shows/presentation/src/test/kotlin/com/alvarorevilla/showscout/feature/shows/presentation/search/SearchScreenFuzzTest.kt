package com.alvarorevilla.showscout.feature.shows.presentation.search

import android.content.Context
import android.os.Looper
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.designsystem.R as DesignSystemR
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetTopRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.Duration
import kotlin.random.Random
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/**
 * The search pipeline under random use through the real field and a real ViewModel, frame by
 * frame, for a fixed list of seeds: edits and typing (the field's edit path), the clear button,
 * undo and programmatic writes (no edit path), keyboard Search and random waits, with random answer
 * delays. The ViewModel fuzz (`SearchFuzzTest`) covers many more seeds without a screen; this one
 * checks what is drawn.
 *
 * Oracles, after every frame: every row drawn is the field's text's answer, and the top-rated list
 * shows only under a blank field. Once settled: the field's own content.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
class SearchScreenFuzzTest(private val seed: Int) {

    @get:Rule
    val composeRule = createComposeRule()

    private val random = Random(seed)
    private val repository = FakeShowRepository().apply {
        searchResults = QUERIES.associateWith { query ->
            Outcome.Success(listOf(aShow(name = RESULT_PREFIX + query)))
        }
        searchDelayMs = QUERIES.associateWith { random.nextLong(0, MAX_ANSWER_MS) }
        indexResult = Outcome.Success(listOf(aShow(name = TOP_RATED_NAME)))
        indexDelayMs = random.nextLong(0, MAX_ANSWER_MS)
    }
    private val viewModel = SearchViewModel(
        SavedStateHandle(),
        SearchShowsUseCase(repository),
        GetTopRatedShowsUseCase(repository),
        TestNetworkMonitor(),
        FakeImagePreloader()
    )
    private val field get() = composeRule.onNodeWithTag(SearchTestTags.FIELD)
    private val fieldQuery get() = SearchQuery.normalize(viewModel.query.text.toString())
    private val clearLabel = ApplicationProvider.getApplicationContext<Context>()
        .getString(DesignSystemR.string.scout_cd_clear_search)

    @Test
    fun `GIVEN random writes, Search and waits WHEN each frame is drawn THEN the field's content`() {
        // Given
        composeRule.setContent {
            ScoutTheme { SearchRoute(onShowClick = { _, _ -> }, viewModel = viewModel) }
        }
        composeRule.waitForIdle()
        val violations = mutableListOf<String>()

        // When
        repeat(OPERATIONS) { step ->
            val operation = runOperation()
            composeRule.mainClock.advanceTimeByFrame()
            violations +=
                frameViolations().map { listOf(step, operation, it).joinToString(SEPARATOR) }
        }
        settle()

        // Then
        assertEquals(emptyList(), violations.take(SHOWN_FAILURES))
        assertEquals(expectedSettledRows(), drawnRows() + drawnTopRated())
    }

    /** One random operation; returns its name for the failure message. */
    private fun runOperation(): String = when (random.nextInt(OPERATION_KINDS)) {
        EDIT -> randomText().also { text -> field.performTextReplacement(text) }
        TYPING -> TYPED.random(random).also { text -> field.performTextInput(text) }
        CLEAR -> CLEAR_NAME.also { clear() }
        PROGRAMMATIC -> randomText().also(::writeByCode)
        UNDO -> UNDO_NAME.also { undo() }
        SEARCH -> SEARCH_NAME.also { field.performImeAction() }
        else -> random.nextLong(0, MAX_WAIT_MS).also(::advance).toString()
    }

    /** The clear button, shown only while the field holds text. */
    private fun clear() {
        if (viewModel.query.text.isEmpty()) return
        composeRule.onNodeWithContentDescription(clearLabel).performClick()
    }

    /** A programmatic write, announced as Compose does. */
    private fun writeByCode(text: String) = composeRule.runOnIdle {
        viewModel.query.setTextAndPlaceCursorAtEnd(text)
        Snapshot.sendApplyNotifications()
    }

    /** What Ctrl+Z runs: the field's undo, which no edit hook sees. */
    private fun undo() = composeRule.runOnIdle {
        if (viewModel.query.undoState.canUndo) viewModel.query.undoState.undo()
        Snapshot.sendApplyNotifications()
    }

    private fun randomText() = TEXTS.random(random)

    /** Moves both clocks: the frames' and the main looper's, where the ViewModel's delays run. */
    private fun advance(ms: Long) {
        composeRule.mainClock.advanceTimeBy(ms)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
    }

    private fun settle() = repeat(SETTLE_ROUNDS) { advance(SETTLE_MS) }

    /**
     * The text the field drew in this frame: its last text layout. The field's semantics read the
     * state live, ahead of the frame, so they cannot tell what was drawn.
     */
    private fun drawnFieldText(): String {
        val layouts = mutableListOf<TextLayoutResult>()
        val laidOut = field.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
            .action?.invoke(layouts) == true
        return if (laidOut) layouts.first().layoutInput.text.text else EMPTY_TEXT
    }

    /** What this frame draws that is not the field's: rows of another text, or the start list. */
    private fun frameViolations(): List<String> {
        val query = SearchQuery.normalize(drawnFieldText())
        val wrongRows = drawnRows().filter { row -> row != RESULT_PREFIX + query }
        val wrongTopRated = drawnTopRated().takeIf { query.isNotEmpty() }.orEmpty()
        return (wrongRows + wrongTopRated).map { listOf(it, query).joinToString(SEPARATOR) }
    }

    private fun drawnRows(): List<String> = namesOf(RESULT_PREFIX)

    private fun drawnTopRated(): List<String> = namesOf(TOP_RATED_NAME)

    private fun namesOf(prefix: String): List<String> = composeRule
        .onAllNodes(hasText(prefix, substring = true))
        .fetchSemanticsNodes()
        .mapNotNull { node -> node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull() }
        .map { it.text }
        .filter { it.startsWith(prefix) }

    /** Once settled: the field's own answer, the start list for a blank field, else no row. */
    private fun expectedSettledRows(): List<String> {
        val query = fieldQuery
        return when {
            query.isEmpty() -> listOf(TOP_RATED_NAME)
            query in QUERIES -> listOf(RESULT_PREFIX + query)
            else -> emptyList()
        }
    }

    companion object {
        /** 16 fixed seeds: deterministic, each a few seconds of virtual time on Robolectric. */
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = SEED_PARAMETER)
        fun seeds(): List<Int> = (0 until SEEDS).toList()

        private const val SEED_PARAMETER = "seed {0}"
        private const val SEEDS = 16
        private const val OPERATIONS = 30
        private const val OPERATION_KINDS = 7
        private const val EDIT = 0
        private const val TYPING = 1
        private const val CLEAR = 2
        private const val PROGRAMMATIC = 3
        private const val UNDO = 4
        private const val SEARCH = 5
        private const val MAX_ANSWER_MS = 900L
        private const val MAX_WAIT_MS = 700L
        private const val SETTLE_MS = 2_000L
        private const val SETTLE_ROUNDS = 3
        private const val SHOWN_FAILURES = 5
        private const val SEPARATOR = " | "
        private const val RESULT_PREFIX = "R:"
        private const val TOP_RATED_NAME = "TOP"
        private const val CLEAR_NAME = "clear"
        private const val UNDO_NAME = "undo"
        private const val SEARCH_NAME = "search"
        private const val EMPTY_TEXT = ""
        private const val SPACE = " "
        private const val ONE_CHARACTER = "f"
        private const val TWO_CHARACTERS = "fr"
        private const val QUERY = "from"
        private const val QUERY_SPACE = "from "
        private const val NEWER_QUERY = "lost"
        private const val TWO_WORDS = "lo st"
        private const val TWO_WORDS_TWO_SPACES = "lo  st"
        private const val TYPED_LETTER = "m"

        /** The searches that have an answer; any other text answers "no results". */
        private val QUERIES = listOf(TWO_CHARACTERS, QUERY, NEWER_QUERY, TWO_WORDS)

        private val TEXTS = listOf(
            EMPTY_TEXT,
            SPACE,
            ONE_CHARACTER,
            TWO_CHARACTERS,
            QUERY,
            QUERY_SPACE,
            NEWER_QUERY,
            TWO_WORDS,
            TWO_WORDS_TWO_SPACES
        )
        private val TYPED = listOf(TYPED_LETTER, SPACE)
    }
}
