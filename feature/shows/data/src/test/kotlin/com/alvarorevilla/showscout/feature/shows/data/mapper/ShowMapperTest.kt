package com.alvarorevilla.showscout.feature.shows.data.mapper

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.network.json.NetworkJson
import com.alvarorevilla.showscout.feature.shows.data.TvMazeFixtures
import com.alvarorevilla.showscout.feature.shows.data.fixture
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ExternalsDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ImageDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.NetworkDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ScheduleDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.SearchResultDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ShowDto
import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** One place decides what is valid and cleans the data. Robolectric: HtmlCompat. */
@RunWith(AndroidJUnit4::class)
class ShowMapperTest {

    @Test
    fun `GIVEN the real detail of show 54723 WHEN mapping THEN every field it has is mapped`() {
        // Given
        val dto = NetworkJson.decodeFromString<ShowDto>(fixture(TvMazeFixtures.SHOW_54723))

        // When
        val show = dto.toDomain()

        // Then
        assertEquals(FROM, show)
    }

    @Test
    fun `GIVEN a real result with a network and an air time WHEN mapping THEN both are mapped`() {
        // Given: From Darkness in the real "from" search: BBC One, Sundays at 21:00, ended
        val dto = NetworkJson.decodeFromString<List<SearchResultDto>>(
            fixture(TvMazeFixtures.SEARCH_FROM)
        )
            .mapNotNull(SearchResultDto::show)
            .first { it.id == FROM_DARKNESS_ID }

        // When
        val show = checkNotNull(dto.toDomain())

        // Then: the network field (not the web channel), a parsed time and the end date
        assertEquals(BBC_ONE, show.network)
        assertEquals(
            Schedule(days = listOf(DayOfWeek.SUNDAY), time = LocalTime.of(AIR_HOUR, 0)),
            show.schedule
        )
        assertEquals(FROM_DARKNESS_ENDED, show.ended)
    }

    @Test
    fun `GIVEN odd fields WHEN mapping THEN clean text, web channel, nulls and valid days only`() {
        // Given
        val dto = NetworkJson.decodeFromString<ShowDto>(
            fixture(TvMazeFixtures.SHOW_WITH_ODD_FIELDS)
        )

        // When
        val show = checkNotNull(dto.toDomain())

        // Then
        assertEquals(CLEAN_SUMMARY, show.summary)
        assertEquals(WEB_CHANNEL, show.network)
        assertEquals(Schedule(days = listOf(DayOfWeek.SUNDAY), time = null), show.schedule)
        assertNull(show.premiered)
        assertNull(show.posterSmallUrl)
        assertNull(show.posterLargeUrl)
        assertNull(show.rating)
    }

    @Test
    fun `GIVEN an impossible air time and end date WHEN mapping THEN both null, the show still maps`() {
        // Given
        val dto = ShowDto(
            id = ID,
            name = NAME,
            ended = NOT_A_DATE,
            schedule = ScheduleDto(time = NOT_A_TIME, days = listOf(MONDAY))
        )

        // When
        val show = checkNotNull(dto.toDomain())

        // Then
        assertNull(show.ended)
        assertEquals(Schedule(days = listOf(DayOfWeek.MONDAY), time = null), show.schedule)
    }

    @Test
    fun `GIVEN no id WHEN mapping THEN null`() {
        // When
        val show = ShowDto(name = NAME).toDomain()

        // Then
        assertNull(show)
    }

    @Test
    fun `GIVEN a blank name WHEN mapping THEN null`() {
        // When
        val show = ShowDto(id = ID, name = BLANK).toDomain()

        // Then
        assertNull(show)
    }

    @Test
    fun `GIVEN a show whose text fields are blank WHEN mapped THEN they are null`() {
        // Given: no empty row and no broken link may reach the detail
        val dto = ShowDto(
            id = ID,
            name = NAME,
            status = BLANK,
            language = BLANK,
            network = NetworkDto(name = BLANK),
            webChannel = NetworkDto(name = BLANK),
            officialSite = BLANK,
            externals = ExternalsDto(imdb = BLANK),
            genres = listOf(BLANK),
            premiered = BLANK,
            image = ImageDto(medium = BLANK, original = BLANK)
        )

        // When
        val show = checkNotNull(dto.toDomain())

        // Then
        assertEquals(emptyList(), show.genres)
        assertNull(show.premiered)
        assertNull(show.posterSmallUrl)
        assertNull(show.posterLargeUrl)
        assertNull(show.status)
        assertNull(show.language)
        assertNull(show.network)
        assertNull(show.officialSite)
        assertNull(show.imdbId)
    }

    @Test
    fun `GIVEN a blank network and a web channel WHEN mapped THEN the web channel names it`() {
        // Given
        val dto = ShowDto(
            id = ID,
            name = NAME,
            network = NetworkDto(name = BLANK),
            webChannel = NetworkDto(name = WEB_CHANNEL)
        )

        // When
        val show = checkNotNull(dto.toDomain())

        // Then
        assertEquals(WEB_CHANNEL, show.network)
    }

    @Test
    fun `GIVEN only id and name WHEN mapping THEN a show with empty optional data`() {
        // When
        val show = ShowDto(id = ID, name = NAME).toDomain()

        // Then
        assertEquals(
            Show(
                id = ID,
                name = NAME,
                genres = emptyList(),
                premiered = null,
                ended = null,
                status = null,
                language = null,
                runtimeMinutes = null,
                rating = null,
                network = null,
                schedule = null,
                officialSite = null,
                imdbId = null,
                posterSmallUrl = null,
                posterLargeUrl = null,
                summary = EMPTY
            ),
            show
        )
    }

    @Test
    fun `GIVEN an end date WHEN mapping THEN it is parsed`() {
        // When
        val show = ShowDto(id = ID, name = NAME, ended = ENDED_TEXT).toDomain()

        // Then
        assertEquals(ENDED_DATE, show?.ended)
    }

    @Test
    fun `GIVEN runtime and a different average runtime WHEN mapping THEN runtime wins`() {
        // When: real values of show 37989 (60 and 62)
        val show = ShowDto(
            id = ID,
            name = NAME,
            runtime = RUNTIME,
            averageRuntime = AVERAGE_RUNTIME
        )
            .toDomain()

        // Then
        assertEquals(RUNTIME, show?.runtimeMinutes)
    }

    @Test
    fun `GIVEN null entries in genres and days WHEN decoding and mapping THEN they are skipped`() {
        // Given
        val dto = NetworkJson.decodeFromString<ShowDto>(WITH_NULL_ENTRIES)

        // When
        val show = checkNotNull(dto.toDomain())

        // Then
        assertEquals(listOf(GENRE_DRAMA), show.genres)
        assertEquals(listOf(DayOfWeek.SUNDAY), show.schedule?.days)
    }

    @Test
    fun `GIVEN no runtime but an average runtime WHEN mapping THEN the average is used`() {
        // When
        val show = ShowDto(id = ID, name = NAME, averageRuntime = AVERAGE_RUNTIME).toDomain()

        // Then
        assertEquals(AVERAGE_RUNTIME, show?.runtimeMinutes)
    }

    private companion object {
        const val FROM_DARKNESS_ID = 4771
        const val BBC_ONE = "BBC One"
        const val AIR_HOUR = 21
        const val ID = 1
        const val NAME = "FROM"
        const val BLANK = "  "
        const val EMPTY = ""
        const val RUNTIME = 60
        const val AVERAGE_RUNTIME = 62
        const val ENDED_TEXT = "2020-04-27"
        const val NOT_A_DATE = "garbage"
        const val NOT_A_TIME = "25:99"
        const val MONDAY = "Monday"
        val ENDED_DATE: LocalDate = LocalDate.of(2020, 4, 27)
        val FROM_DARKNESS_ENDED: LocalDate = LocalDate.of(2015, 10, 25)
        val FROM_PREMIERED: LocalDate = LocalDate.of(2022, 2, 20)
        const val FROM_ID = 54723
        const val FROM_RUNTIME = 51
        const val FROM_RATING = 7.8
        const val WITH_NULL_ENTRIES =
            """{"id":1,"name":"FROM","genres":["Drama",null],"schedule":{"days":[null,"Sunday"]}}"""
        const val WEB_CHANNEL = "MGM+"
        const val IMAGES = "https://static.tvmaze.com/uploads/images"
        const val GENRE_DRAMA = "Drama"
        const val GENRE_HORROR = "Horror"
        const val GENRE_SCIENCE_FICTION = "Science-Fiction"
        const val STATUS_RUNNING = "Running"
        const val LANGUAGE_ENGLISH = "English"
        const val OFFICIAL_SITE = "https://www.mgmplus.com/series/from"
        const val IMDB_ID = "tt9813792"
        const val POSTER_SMALL = "$IMAGES/medium_portrait/621/1554646.jpg"
        const val POSTER_LARGE = "$IMAGES/original_untouched/621/1554646.jpg"
        const val FROM_SUMMARY = "FROM unravels the mystery of a nightmarish town that traps all " +
            "those who enter. As the unwilling residents fight to keep a sense of normalcy and " +
            "search for a way out, they must also survive the threats of the surrounding forest " +
            "\u2013 including the terrifying creatures that come out when the sun goes down. In " +
            "season two, hidden truths about the nature and terrifying origins of the town begin " +
            "to emerge, even as life for its residents is plunged into chaos by the arrival of " +
            "mysterious newcomers."
        const val CLEAN_SUMMARY = "FROM is a horror & mystery about \"a town that traps\" é"

        /**
         * Real detail: no `network`, so the web channel names it; no time, runtime from the
         * average.
         */
        val FROM = Show(
            id = FROM_ID,
            name = NAME,
            genres = listOf(GENRE_DRAMA, GENRE_HORROR, GENRE_SCIENCE_FICTION),
            premiered = FROM_PREMIERED,
            ended = null,
            status = STATUS_RUNNING,
            language = LANGUAGE_ENGLISH,
            runtimeMinutes = FROM_RUNTIME,
            rating = FROM_RATING,
            network = WEB_CHANNEL,
            schedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = null),
            officialSite = OFFICIAL_SITE,
            imdbId = IMDB_ID,
            posterSmallUrl = POSTER_SMALL,
            posterLargeUrl = POSTER_LARGE,
            summary = FROM_SUMMARY
        )
    }
}
