package com.alvarorevilla.showscout.feature.shows.presentation.search

import android.content.Context
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.height
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.designsystem.R as DesignSystemR
import com.alvarorevilla.showscout.core.designsystem.testing.FailingUriHandler
import com.alvarorevilla.showscout.core.designsystem.testing.RecordingUriHandler
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.ui.R as CoreUiR
import com.alvarorevilla.showscout.feature.shows.domain.model.SearchQuery
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetHighlyRatedShowsUseCase
import com.alvarorevilla.showscout.feature.shows.domain.usecase.SearchShowsUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every user action becomes the right event; accessibility of rows and loading; effects never wait
 * for the snackbar; a row's click action is labeled.
 */
@RunWith(AndroidJUnit4::class)
class SearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** The note that a network error retries by itself when the connection comes back. */
    private val retryNote get() =
        context.getString(CoreUiR.string.error_retry_when_connection_returns)
    private val events = mutableListOf<SearchEvent>()
    private val record: (SearchEvent) -> Unit = { events += it }

    private var field = TextFieldState()

    /** Renders [state] under a field that shows its query, as on screen, unless a test set one. */
    private fun render(state: SearchState, uriHandler: UriHandler = RecordingUriHandler()) {
        if (field.text.isEmpty()) field = TextFieldState(state.query)
        renderAsIs(state, uriHandler)
    }

    private fun renderAsIs(state: SearchState, uriHandler: UriHandler = RecordingUriHandler()) =
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                ScoutTheme {
                    SearchScreen(searchField = field, state = state, onEvent = record)
                }
            }
        }

    @Test
    fun `GIVEN results of a query WHEN the field already shows another text THEN none of them`() {
        // Given: the route of a real ViewModel showing the rows of a restored query
        val repository = FakeShowRepository().apply {
            defaultSearchResult = Outcome.Success(listOf(aShow(id = ROW.id, name = ROW.name)))
        }
        val viewModel = SearchViewModel(
            SavedStateHandle(mapOf(KEY_QUERY to QUERY)),
            SearchShowsUseCase(repository),
            GetHighlyRatedShowsUseCase(repository),
            TestNetworkMonitor(),
            FakeImagePreloader()
        )
        composeRule.setContent {
            ScoutTheme { SearchRoute(onShowClick = { _, _ -> }, viewModel = viewModel) }
        }
        composeRule.onNodeWithText(ROW.name).assertExists()
        composeRule.mainClock.autoAdvance = false

        // When: another text, and one frame
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(NEWER_TEXT)
        composeRule.mainClock.advanceTimeByFrame()

        // Then: the frame that shows the new text shows what a new search shows, never the
        // previous text's rows
        composeRule.onNodeWithTag(SearchTestTags.FIELD).assert(hasText(NEWER_TEXT))
        composeRule.onNodeWithText(ROW.name).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(context.getString(R.string.search_loading))
            .assertExists()
    }

    @Test
    fun `GIVEN rows of a query WHEN the field shows another text THEN the skeleton, no row`() {
        // Given: the state not yet following the field (it does at the snapshot apply)
        field = TextFieldState(NEWER_TEXT)

        // When
        renderAsIs(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then: what a new search of the field's text shows while it waits
        composeRule.onNodeWithText(ROW.name).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(context.getString(R.string.search_loading))
            .assertExists()
    }

    @Test
    fun `GIVEN rows of a query WHEN the field shows one character THEN the hint, no row`() {
        // Given
        field = TextFieldState(LETTER)

        // When
        renderAsIs(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then
        composeRule.onNodeWithText(ROW.name).assertDoesNotExist()
        composeRule.onNodeWithText(TOO_SHORT_EN).assertExists()
    }

    @Test
    fun `GIVEN rows of a query WHEN the field shows it with other spaces THEN the rows`() {
        // Given: the same search, so nothing is withheld
        field = TextFieldState(SPACED_QUERY)

        // When
        renderAsIs(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then
        composeRule.onNodeWithText(ROW.name).assertExists()
    }

    @Test
    fun `GIVEN the field WHEN typing THEN the query state holds the text, no event`() {
        // Given
        render(SearchState())

        // When
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextInput(QUERY)

        // Then
        assertEquals(QUERY, field.text.toString())
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the field WHEN 101 characters are typed THEN 100 kept`() {
        // Given
        render(SearchState())

        // When
        val tooLong = LETTER.repeat(MAX_LENGTH + 1)
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextInput(tooLong)

        // Then
        assertEquals(LETTER.repeat(MAX_LENGTH), field.text.toString())
    }

    @Test
    fun `GIVEN text WHEN pasting in the middle beyond the limit THEN only the paste is cut`() {
        // Given: 90 letters and a tail (95 characters, room for 5), the cursor at 10
        field = TextFieldState(LETTER.repeat(LETTERS) + TAIL, TextRange(CURSOR))
        render(SearchState())

        // When: ten characters pasted at the cursor, five more than fit
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextInput(PASTE.repeat(PASTED))

        // Then: the tail is kept, the paste is cut to the room left, the cursor stays after it
        val room = MAX_LENGTH - LETTERS - TAIL.length
        assertEquals(
            LETTER.repeat(CURSOR) + PASTE.repeat(room) + LETTER.repeat(LETTERS - CURSOR) + TAIL,
            field.text.toString()
        )
        assertEquals(TextRange(CURSOR + room), field.selection)
    }

    @Test
    fun `GIVEN the field WHEN an emoji crosses the limit THEN it is dropped whole`() {
        // Given: 99 letters plus a two-char emoji is 101 characters
        render(SearchState())

        // When
        composeRule.onNodeWithTag(SearchTestTags.FIELD)
            .performTextInput(LETTER.repeat(MAX_LENGTH - 1) + EMOJI)

        // Then
        assertEquals(LETTER.repeat(MAX_LENGTH - 1), field.text.toString())
    }

    @Test
    fun `GIVEN a query WHEN keyboard Search THEN Submitted`() {
        // Given
        render(SearchState(query = QUERY, content = SearchContent.Loading))

        // When
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performImeAction()

        // Then
        assertEquals(listOf<SearchEvent>(SearchEvent.Submitted), events)
    }

    @Test
    fun `GIVEN results WHEN a row is tapped THEN ShowClicked with its id and name`() {
        // Given
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // When
        composeRule.onNodeWithText(ROW.name).performClick()

        // Then
        assertEquals(listOf<SearchEvent>(SearchEvent.ShowClicked(ROW.id, ROW.name)), events)
    }

    @Test
    fun `GIVEN a row WHEN read by TalkBack THEN the rating has a label`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then
        composeRule.onNodeWithContentDescription(
            context.getString(DesignSystemR.string.scout_rating, RATING_EN)
        )
            .assertExists()
    }

    @Test
    fun `GIVEN a row WHEN read by TalkBack THEN its click action says open details`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then
        composeRule.onNodeWithText(ROW.name).assert(
            SemanticsMatcher(CLICK_LABEL) { node ->
                node.config.getOrNull(SemanticsActions.OnClick)?.label ==
                    context.getString(R.string.search_open_details)
            }
        )
    }

    @Test
    fun `GIVEN a message effect then a navigation effect WHEN delivered THEN navigation at once`() {
        // Given: the route of a real ViewModel; the clock stops, so the snackbar never times out
        val repository = FakeShowRepository()
        val viewModel = SearchViewModel(
            SavedStateHandle(),
            SearchShowsUseCase(repository),
            GetHighlyRatedShowsUseCase(repository),
            TestNetworkMonitor(),
            FakeImagePreloader()
        )
        val opened = mutableListOf<Int>()
        composeRule.setContent {
            ScoutTheme {
                SearchRoute(onShowClick = { id, _ -> opened += id }, viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        // When
        composeRule.runOnIdle {
            viewModel.onEvent(SearchEvent.LinkFailed)
            viewModel.onEvent(SearchEvent.ShowClicked(ROW.id, ROW.name))
        }
        composeRule.waitForIdle()
        val openedBeforeAnyFrame = opened.toList()
        composeRule.mainClock.advanceTimeBy(SNACKBAR_SHOWN_MS)

        // Then
        assertEquals(listOf(ROW.id), openedBeforeAnyFrame)
        composeRule.onNodeWithText(context.getString(R.string.error_no_app_for_link))
            .assertExists()
    }

    @Test
    fun `GIVEN a row WHEN shown THEN year and genres, unknown ones as sent`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then
        composeRule.onNodeWithText(SUBTITLE_SPOKEN, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `GIVEN a row with year and genres WHEN read by TalkBack THEN no visual separator`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then: name and subtitle in the one merged row node, "·" not read
        val row = composeRule.onNodeWithText(NAME).fetchSemanticsNode()
        val texts = row.config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf(NAME, SUBTITLE_SPOKEN), texts)
    }

    @Test
    @Config(fontScale = LARGE_FONT)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `GIVEN 200 percent font WHEN a row is shown THEN its subtitle wraps, not cut`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then
        assertTrue(subtitleToNameHeight() > 1)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `GIVEN normal font WHEN a row is shown THEN its subtitle on one line`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW))))

        // Then
        assertTrue(subtitleToNameHeight() < 1)
    }

    @Test
    fun `GIVEN a network error while offline WHEN rendered THEN it says it retries by itself`() {
        // When
        render(
            SearchState(
                query = QUERY,
                content = SearchContent.Error(DataError.Network),
                isOffline = true
            )
        )

        // Then
        composeRule.onNodeWithText(retryNote)
            .assertExists()
    }

    @Test
    fun `GIVEN a network error while online WHEN rendered THEN no promise to retry by itself`() {
        // When: no reconnection is coming, so nothing would retry
        render(
            SearchState(
                query = QUERY,
                content = SearchContent.Error(DataError.Network),
                isOffline = false
            )
        )

        // Then
        composeRule.onNodeWithText(retryNote)
            .assertDoesNotExist()
    }

    @Test
    fun `GIVEN an error WHEN Retry THEN Retry event`() {
        // Given
        render(
            SearchState(query = QUERY, content = SearchContent.Error(DataError.Network))
        )

        // When
        composeRule.onNodeWithText(context.getString(CoreUiR.string.action_retry)).performClick()

        // Then
        assertEquals(listOf<SearchEvent>(SearchEvent.RetryClicked), events)
    }

    @Test
    fun `GIVEN loading WHEN read by TalkBack THEN one Loading results node`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Loading))

        // Then
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.search_loading)
        ).assertExists()
    }

    @Test
    fun `GIVEN loading WHEN read by TalkBack THEN Loading results is a polite live region`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Loading))

        // Then: it replaces the content as the user types, so TalkBack says it without moving focus
        composeRule.onNodeWithContentDescription(context.getString(R.string.search_loading))
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
    }

    @Test
    fun `GIVEN results WHEN shown THEN a polite live region says how many`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Success(listOf(ROW, OTHER_ROW))))

        // Then
        composeRule.onNodeWithContentDescription(TWO_SHOWS_EN)
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
    }

    @Test
    fun `GIVEN the highly rated list WHEN shown THEN a polite live region says how many`() {
        // When
        render(HIGHLY_RATED)

        // Then: one show, in the singular
        composeRule.onNodeWithContentDescription(ONE_SHOW_EN)
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
    }

    @Test
    fun `GIVEN the highly rated list WHEN rendered THEN heading, rows and the credit`() {
        // When
        render(HIGHLY_RATED)

        // Then
        composeRule.onNodeWithTag(SearchTestTags.HIGHLY_RATED_HEADING).assertTextEquals(HEADING_EN)
        composeRule.onNodeWithText(ROW.name).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.search_credit)).assertExists()
    }

    @Test
    fun `GIVEN the highly rated list WHEN a row is tapped THEN ShowClicked with its id and name`() {
        // Given
        render(HIGHLY_RATED)

        // When
        composeRule.onNodeWithText(ROW.name).performClick()

        // Then
        assertEquals(listOf<SearchEvent>(SearchEvent.ShowClicked(ROW.id, ROW.name)), events)
    }

    @Test
    fun `GIVEN no rated shows WHEN rendered THEN the hint and the credit, no heading`() {
        // When
        render(SearchState(content = SearchContent.HighlyRated(emptyList())))

        // Then
        composeRule.onNodeWithText(
            context.getString(R.string.search_no_rated_shows_hint)
        ).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.search_credit)).assertExists()
        composeRule.onNodeWithTag(SearchTestTags.HIGHLY_RATED_HEADING).assertDoesNotExist()
    }

    @Test
    fun `GIVEN the highly rated list WHEN the credit is tapped THEN TVMaze opens`() {
        // Given
        val uriHandler = RecordingUriHandler()
        render(HIGHLY_RATED, uriHandler)

        // When
        composeRule.onNodeWithText(context.getString(R.string.search_credit)).performClick()

        // Then
        assertEquals(listOf(TVMAZE_URL), uriHandler.opened)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN no app for links WHEN the credit is tapped THEN LinkFailed, no crash`() {
        // Given
        render(HIGHLY_RATED, uriHandler = FailingUriHandler)

        // When
        composeRule.onNodeWithText(context.getString(R.string.search_credit)).performClick()

        // Then
        assertEquals(listOf<SearchEvent>(SearchEvent.LinkFailed), events)
    }

    @Test
    fun `GIVEN an empty result WHEN typing more THEN the message names the searched query`() {
        // When
        render(SearchState(query = QUERY + MORE_TEXT, content = SearchContent.Empty(QUERY)))

        // Then
        composeRule.onNodeWithText(context.getString(R.string.search_empty, QUERY)).assertExists()
    }

    @Test
    fun `GIVEN no results WHEN read by TalkBack THEN the message is a polite live region`() {
        // When
        render(SearchState(query = QUERY, content = SearchContent.Empty(QUERY)))

        // Then: it replaces the content, so TalkBack says it as it does an error
        composeRule.onNodeWithText(context.getString(R.string.search_empty, QUERY))
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
    }

    @Test
    fun `GIVEN one character WHEN read by TalkBack THEN the hint is a polite live region`() {
        // When
        render(SearchState(query = LETTER, content = SearchContent.TooShort))

        // Then
        composeRule.onNodeWithText(
            context.resources.getQuantityString(
                R.plurals.search_too_short,
                SearchQuery.MIN_LENGTH,
                SearchQuery.MIN_LENGTH
            )
        ).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        )
    }

    @Test
    @Config(qualifiers = ARABIC)
    fun `GIVEN the phone in Arabic WHEN one character is typed THEN the hint in English digits`() {
        // When
        render(SearchState(query = LETTER, content = SearchContent.TooShort))

        // Then
        composeRule.onNodeWithText(TOO_SHORT_EN).assertExists()
    }

    /**
     * The row's subtitle height over its one-line name's: the subtitle's line is shorter than the
     * name's, so above 1 only when it wraps.
     */
    private fun subtitleToNameHeight(): Float {
        fun height(text: String) = composeRule.onNodeWithText(text, useUnmergedTree = true)
            .getUnclippedBoundsInRoot().height.value
        return height(SUBTITLE_SPOKEN) / height(NAME)
    }

    private companion object {
        /** The 100-character cap the test names state, pinned: changing it must fail them. */
        const val MAX_LENGTH = 100
        const val LETTER = "a"
        const val CLICK_LABEL = "click label"

        /** Enough frames for the snackbar to appear, far from its 4 s timeout. */
        const val SNACKBAR_SHOWN_MS = 500L
        const val EMOJI = "\uD83D\uDE00"
        const val TAIL = "ZZZZZ"
        const val PASTE = "X"
        const val PASTED = 10
        const val CURSOR = 10
        const val LETTERS = 90
        const val QUERY = "from"
        const val NEWER_TEXT = "lost"
        const val SPACED_QUERY = " from "
        const val MORE_TEXT = " and"
        const val ARABIC = "ar"
        const val LARGE_FONT = 2.0f
        const val TOO_SHORT_EN = "Type at least 2 characters."
        const val HEADING_EN = "Highly rated"
        const val RATING_EN = "7.8"
        const val TVMAZE_URL = "https://www.tvmaze.com/"
        const val NAME = "FROM"
        const val YEAR = 2022
        const val DRAMA = "Drama"
        const val HORROR = "Horror"
        const val UNKNOWN_GENRE = "Telenovela"
        const val SUBTITLE_SPOKEN = "2022, Drama, Horror, Telenovela"
        const val RATING = 7.8
        const val ONE_SHOW_EN = "1 show"
        const val TWO_SHOWS_EN = "2 shows"
        const val OTHER_ID = 4771
        const val OTHER_NAME = "From Darkness"
        val OTHER_ROW = ShowUiModel(
            id = OTHER_ID,
            name = OTHER_NAME,
            year = null,
            genres = emptyList(),
            rating = null,
            posterUrl = null
        )
        val ROW =
            ShowUiModel(
                id = 54723,
                name = NAME,
                year = YEAR,
                genres = listOf(DRAMA, HORROR, UNKNOWN_GENRE),
                rating = RATING,
                posterUrl = null
            )
        val HIGHLY_RATED = SearchState(content = SearchContent.HighlyRated(listOf(ROW)))
    }
}
