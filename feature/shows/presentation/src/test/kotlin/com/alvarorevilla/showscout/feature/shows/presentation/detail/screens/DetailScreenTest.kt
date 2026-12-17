package com.alvarorevilla.showscout.feature.shows.presentation.detail.screens

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.designsystem.R as DesignSystemR
import com.alvarorevilla.showscout.core.designsystem.testing.FailingUriHandler
import com.alvarorevilla.showscout.core.designsystem.testing.RecordingUriHandler
import com.alvarorevilla.showscout.core.designsystem.testing.assertTouchTargetIsAtLeast
import com.alvarorevilla.showscout.core.designsystem.theme.ScoutTheme
import com.alvarorevilla.showscout.core.testing.TestNetworkMonitor
import com.alvarorevilla.showscout.core.ui.R as CoreUiR
import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.ShowStatus
import com.alvarorevilla.showscout.feature.shows.domain.usecase.GetShowUseCase
import com.alvarorevilla.showscout.feature.shows.presentation.FakeImagePreloader
import com.alvarorevilla.showscout.feature.shows.presentation.R
import com.alvarorevilla.showscout.feature.shows.presentation.detail.DetailContent
import com.alvarorevilla.showscout.feature.shows.presentation.detail.DetailEvent
import com.alvarorevilla.showscout.feature.shows.presentation.detail.DetailState
import com.alvarorevilla.showscout.feature.shows.presentation.detail.DetailViewModel
import com.alvarorevilla.showscout.feature.shows.presentation.detail.models.toDetailUiModel
import com.alvarorevilla.showscout.feature.shows.testing.FROM_ID
import com.alvarorevilla.showscout.feature.shows.testing.FROM_NAME
import com.alvarorevilla.showscout.feature.shows.testing.FakeShowRepository
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Actions become events, links open or fail gracefully, and text is English on any phone. */
@RunWith(AndroidJUnit4::class)
class DetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** The note that a network error retries by itself when the connection comes back. */
    private val retryNote get() =
        context.getString(CoreUiR.string.error_retry_when_connection_returns)
    private val events = mutableListOf<DetailEvent>()
    private val record: (DetailEvent) -> Unit = { events += it }
    private val show = aShow(
        name = FROM_NAME,
        premiered = PREMIERED,
        ended = null,
        rating = RATING,
        schedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = null),
        officialSite = OFFICIAL_SITE,
        imdbUrl = IMDB_URL,
        genres = listOf(FIRST_GENRE, SECOND_GENRE),
        status = ShowStatus.Running,
        language = ENGLISH_LANGUAGE
    ).toDetailUiModel()

    private fun render(state: DetailState, uriHandler: UriHandler = RecordingUriHandler()) =
        composeRule.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                ScoutTheme {
                    DetailScreen(knownName = KNOWN_NAME, state = state, onEvent = record)
                }
            }
        }

    private fun success() = DetailState(DetailContent.Success(show))

    /** A test may set the phone's 12/24 h setting; the next one starts from the default again. */
    @After
    fun tearDown() {
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, null)
    }

    /** From Darkness, real data: ended, and aired Sundays at 21:00. */
    private val endedShow = aShow(
        name = ENDED_NAME,
        premiered = LocalDate.of(2015, 10, 4),
        ended = LocalDate.of(2015, 10, 25),
        schedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = LocalTime.of(AIR_HOUR, 0))
    ).toDetailUiModel()

    @Test
    fun `GIVEN the detail just opened WHEN rendered THEN the known name is in the top bar`() {
        // When: Starting, the first 150 ms before any skeleton
        render(DetailState(DetailContent.Starting))

        // Then
        composeRule.onNodeWithText(KNOWN_NAME).assertIsDisplayed()
    }

    @Test
    fun `GIVEN the detail still loading WHEN rendered THEN the known name is in the top bar`() {
        // When
        render(DetailState(DetailContent.Loading))

        // Then: the name from the tapped row, before the data arrives
        composeRule.onNodeWithText(KNOWN_NAME).assertIsDisplayed()
    }

    @Test
    fun `GIVEN an error WHEN rendered THEN the known name is still in the top bar`() {
        // When
        render(DetailState(DetailContent.Error(DataError.Network)))

        // Then
        composeRule.onNodeWithText(KNOWN_NAME).assertIsDisplayed()
    }

    @Test
    fun `GIVEN a network error while offline WHEN rendered THEN it says it retries by itself`() {
        // When
        render(DetailState(DetailContent.Error(DataError.Network), isOffline = true))

        // Then
        composeRule.onNodeWithText(retryNote)
            .assertExists()
    }

    @Test
    fun `GIVEN a network error while online WHEN rendered THEN no promise to retry by itself`() {
        // When: no reconnection is coming, so nothing would retry
        render(DetailState(DetailContent.Error(DataError.Network), isOffline = false))

        // Then
        composeRule.onNodeWithText(retryNote)
            .assertDoesNotExist()
    }

    @Test
    fun `GIVEN the detail loaded WHEN rendered THEN the known name is gone`() {
        // When
        render(success())

        // Then
        composeRule.onNodeWithText(KNOWN_NAME).assertDoesNotExist()
    }

    @Test
    fun `GIVEN the detail loaded WHEN rendered THEN the bar and the header say the loaded name`() {
        // When
        render(success())

        // Then
        assertEquals(2, composeRule.onAllNodesWithText(FROM_NAME).fetchSemanticsNodes().size)
    }

    /** Sends a link failure, then Back, with the clock stopped; returns backs before any frame. */
    private fun sendMessageThenBack(): Int {
        val viewModel = DetailViewModel(
            FROM_ID,
            GetShowUseCase(FakeShowRepository()),
            TestNetworkMonitor(),
            FakeImagePreloader()
        )
        var backs = 0
        composeRule.setContent {
            ScoutTheme {
                DetailRoute(
                    showId = FROM_ID,
                    knownName = KNOWN_NAME,
                    onBack = { backs++ },
                    viewModel = viewModel
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnIdle {
            viewModel.onEvent(DetailEvent.LinkFailed)
            viewModel.onEvent(DetailEvent.BackClicked)
        }
        composeRule.waitForIdle()
        return backs
    }

    @Test
    fun `GIVEN a message effect then a navigation effect WHEN delivered THEN navigation at once`() {
        // When
        val backsBeforeAnyFrame = sendMessageThenBack()

        // Then
        assertEquals(1, backsBeforeAnyFrame)
    }

    @Test
    fun `GIVEN a message effect then a navigation effect WHEN delivered THEN the message shows`() {
        // Given
        sendMessageThenBack()

        // When
        composeRule.mainClock.advanceTimeBy(SNACKBAR_SHOWN_MS)

        // Then
        composeRule.onNodeWithText(context.getString(R.string.error_no_app_for_link))
            .assertExists()
    }

    @Test
    fun `GIVEN the detail WHEN back is tapped THEN BackClicked`() {
        // Given
        render(success())

        // When
        composeRule.onNodeWithContentDescription(
            context.getString(DesignSystemR.string.scout_back)
        ).performClick()

        // Then
        assertEquals(listOf<DetailEvent>(DetailEvent.BackClicked), events)
    }

    @Test
    fun `GIVEN the detail WHEN read by TalkBack THEN the name is a heading once`() {
        // When
        render(success())

        // Then
        val headings = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading) and hasText(FROM_NAME)
        ).fetchSemanticsNodes()
        assertEquals(1, headings.size)
    }

    @Test
    fun `GIVEN the detail WHEN read by TalkBack THEN the header name is not a heading`() {
        // When
        render(success())

        // Then: the top bar's title is the heading, so TalkBack's heading list has the name once
        composeRule.onNodeWithTag(DetailTestTags.NAME)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Heading))
    }

    @Test
    fun `GIVEN a show with links WHEN rendered THEN they are in the header, under the genres`() {
        // When
        render(success())

        // Then: below the genres, starting where they start, and above the summary
        val genres = composeRule.onNodeWithText(GENRES_EN, useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val summary = composeRule.onNodeWithText(context.getString(R.string.detail_summary))
            .getUnclippedBoundsInRoot()
        listOf(R.string.detail_official_site, R.string.detail_imdb).forEach { label ->
            val link = composeRule.onNodeWithText(context.getString(label))
                .getUnclippedBoundsInRoot()
            assertTrue(link.top >= genres.bottom, LINK_NOT_UNDER_GENRES)
            assertTrue(link.bottom <= summary.top, LINK_NOT_IN_HEADER)
        }
        val firstLink = composeRule
            .onNodeWithText(context.getString(R.string.detail_official_site))
            .getUnclippedBoundsInRoot()
        assertEquals(genres.left, firstLink.left)
    }

    @Test
    fun `GIVEN a show with links WHEN rendered THEN each has a 48 dp touch target`() {
        // When
        render(success())

        // Then
        listOf(R.string.detail_official_site, R.string.detail_imdb).forEach { label ->
            composeRule.onNodeWithText(context.getString(label))
                .assertTouchTargetIsAtLeast(composeRule.density)
        }
    }

    @Test
    fun `GIVEN the detail WHEN read by TalkBack THEN the section titles are headings`() {
        // When
        render(success())

        // Then
        listOf(R.string.detail_summary, R.string.detail_details).forEach { title ->
            composeRule.onNodeWithText(context.getString(title))
                .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        }
    }

    @Test
    fun `GIVEN a running show WHEN shown THEN since its premiere year`() {
        // When
        render(success())

        // Then
        composeRule.onNodeWithText(YEARS, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `GIVEN the header WHEN read by TalkBack THEN one item without the visual separator`() {
        // When
        render(success())

        // Then: years, rating, network and genres are one merged node, and "·" is not read
        val header = composeRule.onNodeWithText(YEARS).fetchSemanticsNode()
        val texts = header.config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf(YEARS, NETWORK, GENRES_EN), texts)
    }

    @Test
    fun `GIVEN a schedule with days and time WHEN read by TalkBack THEN without the separator`() {
        // Given: a 24 h phone, so the spoken time has no day period
        Settings.System.putString(
            context.contentResolver,
            Settings.System.TIME_12_24,
            TIME_FORMAT_24_HOUR
        )

        // When
        render(DetailState(DetailContent.Success(endedShow)))

        // Then: label and value are one item, and "·" is not read between the day and the time
        val label = context.getString(R.string.detail_schedule)
        val row = composeRule.onNodeWithText(label).performScrollTo().fetchSemanticsNode()
        val texts = row.config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf(label, SCHEDULE_SPOKEN), texts)
    }

    @Test
    fun `GIVEN an error WHEN Retry THEN Retry event`() {
        // Given
        render(DetailState(DetailContent.Error(DataError.Network)))

        // When
        composeRule.onNodeWithText(context.getString(CoreUiR.string.action_retry)).performClick()

        // Then
        assertEquals(listOf<DetailEvent>(DetailEvent.RetryClicked), events)
    }

    @Test
    fun `GIVEN the show no longer exists WHEN Back of the error THEN BackClicked`() {
        // Given
        render(DetailState(DetailContent.Error(DataError.NotFound)))

        // When
        composeRule.onNodeWithText(context.getString(CoreUiR.string.action_back)).performClick()

        // Then
        assertEquals(listOf<DetailEvent>(DetailEvent.BackClicked), events)
    }

    private fun tapBothLinks() {
        listOf(R.string.detail_official_site, R.string.detail_imdb).forEach { label ->
            composeRule.onNodeWithText(context.getString(label)).performScrollTo().performClick()
        }
    }

    @Test
    fun `GIVEN the links WHEN tapped THEN the official site and IMDb open`() {
        // Given
        val uriHandler = RecordingUriHandler()
        render(success(), uriHandler)

        // When
        tapBothLinks()

        // Then
        assertEquals(listOf(OFFICIAL_SITE, IMDB_URL), uriHandler.opened)
    }

    @Test
    fun `GIVEN the links WHEN they open THEN no event is sent`() {
        // Given
        render(success())

        // When
        tapBothLinks()

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a show without official site or IMDb WHEN shown THEN no link buttons`() {
        // Given
        val withoutLinks = aShow(officialSite = null, imdbUrl = null).toDetailUiModel()

        // When
        render(DetailState(DetailContent.Success(withoutLinks)))

        // Then
        listOf(R.string.detail_official_site, R.string.detail_imdb).forEach { label ->
            composeRule.onNodeWithText(context.getString(label)).assertDoesNotExist()
        }
    }

    @Test
    fun `GIVEN no app for links WHEN a link is tapped THEN LinkFailed, no crash`() {
        // Given
        render(success(), FailingUriHandler)

        // When
        composeRule.onNodeWithText(
            context.getString(R.string.detail_imdb)
        ).performScrollTo().performClick()

        // Then
        assertEquals(listOf<DetailEvent>(DetailEvent.LinkFailed), events)
    }

    @Test
    fun `GIVEN loading WHEN read by TalkBack THEN one Loading show node`() {
        // When
        render(DetailState(DetailContent.Loading))

        // Then
        composeRule.onNodeWithContentDescription(
            context.getString(R.string.detail_loading)
        ).assertExists()
    }

    @Test
    fun `GIVEN loading WHEN read by TalkBack THEN Loading show is a polite live region`() {
        // When
        render(DetailState(DetailContent.Loading))

        // Then: it replaces the content without moving focus, so TalkBack says it on its own
        composeRule.onNodeWithContentDescription(context.getString(R.string.detail_loading))
            .assert(
                SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
            )
    }

    @Test
    fun `GIVEN an ended show WHEN shown THEN its end date`() {
        // When
        render(DetailState(DetailContent.Success(endedShow)))

        // Then
        composeRule.onNodeWithText(ENDED_EN).performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN a show with an air time WHEN shown THEN the time`() {
        // When
        render(DetailState(DetailContent.Success(endedShow)))

        // Then
        composeRule.onNodeWithText(TIME_EN, substring = true).performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN a show WHEN shown THEN the premiere date formatted`() {
        // When
        render(success())

        // Then
        composeRule.onNodeWithText(PREMIERED_EN).performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN a show WHEN shown THEN the genres joined`() {
        // When
        render(success())

        // Then
        composeRule.onNodeWithText(GENRES_EN, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `GIVEN a show WHEN shown THEN the schedule's days`() {
        // When
        render(success())

        // Then
        composeRule.onNodeWithText(SCHEDULE_EN, substring = true).performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN a show WHEN shown THEN the rating formatted`() {
        // When
        render(success())

        // Then
        composeRule.onNodeWithContentDescription(
            context.getString(DesignSystemR.string.scout_rating, RATING_EN)
        ).assertExists()
    }

    /** Genres with a title-case spelling and an unknown one, status TBD, an unusual language. */
    private val tbdShow = aShow(
        genres = listOf(SCIENCE_FICTION, UNKNOWN_GENRE),
        status = ShowStatus.ToBeDetermined,
        language = UNKNOWN_LANGUAGE
    ).toDetailUiModel()

    @Test
    fun `GIVEN TVMaze genres WHEN shown THEN title-case spellings in sentence case`() {
        // When
        render(DetailState(DetailContent.Success(tbdShow)))

        // Then
        composeRule.onNodeWithText(GENRES_SENTENCE_CASE, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `GIVEN a show to be determined WHEN shown THEN the status in sentence case`() {
        // When
        render(DetailState(DetailContent.Success(tbdShow)))

        // Then
        composeRule.onNodeWithText(TBD_SENTENCE_CASE, useUnmergedTree = true)
            .performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN a language the app does not know WHEN shown THEN as received`() {
        // When
        render(DetailState(DetailContent.Success(tbdShow)))

        // Then
        composeRule.onNodeWithText(UNKNOWN_LANGUAGE, useUnmergedTree = true)
            .performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN a show in development WHEN shown THEN the status in sentence case`() {
        // Given
        val planned = aShow(status = ShowStatus.InDevelopment).toDetailUiModel()

        // When
        render(DetailState(DetailContent.Success(planned)))

        // Then
        composeRule.onNodeWithText(IN_DEVELOPMENT_SENTENCE_CASE, useUnmergedTree = true)
            .performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN an ended show WHEN shown THEN the status as TVMaze writes it`() {
        // Given
        val ended = aShow(status = ShowStatus.Ended).toDetailUiModel()

        // When
        render(DetailState(DetailContent.Success(ended)))

        // Then
        composeRule.onNodeWithText(ENDED_STATUS, useUnmergedTree = true)
            .performScrollTo().assertExists()
    }

    @Test
    fun `GIVEN a status the app does not know WHEN shown THEN as received`() {
        // Given
        val unknown = aShow(status = ShowStatus.Other(UNKNOWN_STATUS)).toDetailUiModel()

        // When
        render(DetailState(DetailContent.Success(unknown)))

        // Then
        composeRule.onNodeWithText(UNKNOWN_STATUS, useUnmergedTree = true)
            .performScrollTo().assertExists()
    }

    @Test
    @Config(qualifiers = SPANISH)
    fun `GIVEN a phone in Spanish WHEN the detail is shown THEN English labels, dates, numbers`() {
        // When
        render(success())

        // Then
        composeRule.onNodeWithText(PREMIERED_LABEL_EN).performScrollTo().assertExists()
        composeRule.onNodeWithText(PREMIERED_EN).performScrollTo().assertExists()
        composeRule.onNodeWithText(GENRES_EN, useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText(RUNNING_STATUS, useUnmergedTree = true)
            .performScrollTo().assertExists()
        composeRule.onNodeWithText(ENGLISH_LANGUAGE, useUnmergedTree = true)
            .performScrollTo().assertExists()
        composeRule.onNodeWithText(SCHEDULE_EN, substring = true).performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription(RATING_LABEL_EN).assertExists()
    }

    @Test
    @Config(qualifiers = SPANISH)
    fun `GIVEN the phone in Spanish WHEN an ended show is shown THEN the end date in English`() {
        // When
        render(DetailState(DetailContent.Success(endedShow)))

        // Then
        composeRule.onNodeWithText(ENDED_EN).performScrollTo().assertExists()
    }

    @Test
    @Config(qualifiers = RUSSIAN)
    fun `GIVEN the phone in Russian WHEN a runtime is shown THEN English plural and digits`() {
        // Given
        val show = aShow(runtimeMinutes = RUNTIME_MINUTES).toDetailUiModel()

        // When
        render(DetailState(DetailContent.Success(show)))

        // Then
        composeRule.onNodeWithText(RUNTIME_EN, useUnmergedTree = true)
            .performScrollTo().assertExists()
    }

    @Test
    @Config(qualifiers = ARABIC)
    fun `GIVEN the phone in Arabic WHEN an ended show is shown THEN years in Latin digits`() {
        // Given
        val show = aShow(premiered = PREMIERED_2008, ended = ENDED_2013).toDetailUiModel()

        // When
        render(DetailState(DetailContent.Success(show)))

        // Then
        composeRule.onNodeWithText(YEARS_2008_2013, useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = ARABIC)
    fun `GIVEN the phone in Arabic WHEN a running show is shown THEN since in Latin digits`() {
        // When: the running show from 2022
        render(success())

        // Then
        composeRule.onNodeWithText(YEARS, useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = ARABIC)
    fun `GIVEN the phone in Arabic WHEN a show ended the year it started THEN Latin digits`() {
        // When: From Darkness, 2015 only
        render(DetailState(DetailContent.Success(endedShow)))

        // Then
        composeRule.onNodeWithText(YEAR_2015, useUnmergedTree = true).assertExists()
    }

    private companion object {
        const val LINK_NOT_UNDER_GENRES = "The link is not under the genres"
        const val LINK_NOT_IN_HEADER = "The link is not above the summary"

        /** Enough frames for the snackbar to appear, far from its 4 s timeout. */
        const val SNACKBAR_SHOWN_MS = 500L
        const val KNOWN_NAME = "FROM (from the list)"
        const val YEARS = "Since 2022"
        const val NETWORK = "MGM+"
        const val FIRST_GENRE = "Drama"
        const val SECOND_GENRE = "Horror"
        const val RUNNING_STATUS = "Running"
        const val ENDED_STATUS = "Ended"
        const val UNKNOWN_STATUS = "Pilot ordered"
        const val ENGLISH_LANGUAGE = "English"
        const val GENRES_EN = "Drama, Horror"
        const val SCIENCE_FICTION = "Science-Fiction"
        const val UNKNOWN_GENRE = "Telenovela"
        const val GENRES_SENTENCE_CASE = "Science fiction, Telenovela"
        const val TBD_SENTENCE_CASE = "To be determined"
        const val IN_DEVELOPMENT_SENTENCE_CASE = "In development"
        const val UNKNOWN_LANGUAGE = "Scottish Gaelic"
        const val RATING = 7.8
        const val RATING_EN = "7.8"
        const val RATING_LABEL_EN = "Rating 7.8 out of 10"
        const val OFFICIAL_SITE = "https://www.mgmplus.com/series/from"
        const val IMDB_URL = "https://www.imdb.com/title/tt9813792/"
        const val PREMIERED_EN = "Feb 20, 2022"
        const val PREMIERED_LABEL_EN = "Premiered"
        const val SCHEDULE_EN = "Sunday"
        const val SCHEDULE_SPOKEN = "Sunday, 21:00"
        const val TIME_FORMAT_24_HOUR = "24"
        const val ENDED_NAME = "From Darkness"
        const val ENDED_EN = "Oct 25, 2015"
        const val AIR_HOUR = 21

        /** Only the digits: the English time ends in a narrow no-break space and "PM". */
        const val TIME_EN = "9:00"
        const val SPANISH = "es"
        const val RUSSIAN = "ru"
        const val ARABIC = "ar"
        const val RUNTIME_MINUTES = 51
        const val RUNTIME_EN = "51 minutes"
        const val YEARS_2008_2013 = "2008–2013"
        const val YEAR_2015 = "2015"
        val PREMIERED_2008: LocalDate = LocalDate.of(2008, 1, 20)
        val ENDED_2013: LocalDate = LocalDate.of(2013, 9, 29)
        val PREMIERED: LocalDate = LocalDate.of(2022, 2, 20)
    }
}
