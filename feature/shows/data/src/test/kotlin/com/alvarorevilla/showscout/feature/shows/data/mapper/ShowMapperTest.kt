package com.alvarorevilla.showscout.feature.shows.data.mapper

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.core.network.json.NetworkJson
import com.alvarorevilla.showscout.feature.shows.data.TvMazeFixtures
import com.alvarorevilla.showscout.feature.shows.data.fixture
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ExternalsDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ImageDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.NetworkDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.RatingDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ScheduleDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.SearchResultDto
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ShowDto
import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import com.alvarorevilla.showscout.feature.shows.domain.model.ShowStatus
import com.alvarorevilla.showscout.feature.shows.testing.FROM_ID
import com.alvarorevilla.showscout.feature.shows.testing.FROM_NAME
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
    fun `GIVEN an impossible air time and end date WHEN mapping THEN both null, the show maps`() {
        // Given
        val dto = ShowDto(
            id = ID,
            name = FROM_NAME,
            ended = NOT_A_DATE,
            schedule = ScheduleDto(time = NOT_A_TIME, days = listOf(AIR_DAY))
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
        val show = ShowDto(name = FROM_NAME).toDomain()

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
            name = FROM_NAME,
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
        assertNull(show.imdbUrl)
    }

    @Test
    fun `GIVEN an official site that is not a web address WHEN mapped THEN no official site`() {
        // Given: the link opens whatever app claims the scheme, so only http(s) may reach it
        val sites = listOf(SCRIPT_SITE, FILE_SITE, INTENT_SITE, NO_SCHEME_SITE)

        // When
        val mapped = sites.map { site ->
            checkNotNull(
                ShowDto(id = ID, name = FROM_NAME, officialSite = site).toDomain()
            ).officialSite
        }

        // Then
        assertEquals(listOf(null, null, null, null), mapped)
    }

    @Test
    fun `GIVEN an http or https official site in any case WHEN mapped THEN it is kept`() {
        // Given
        val sites = listOf(HTTP_SITE, UPPER_CASE_HTTPS_SITE, OFFICIAL_SITE)

        // When
        val mapped = sites.map { site ->
            checkNotNull(
                ShowDto(id = ID, name = FROM_NAME, officialSite = site).toDomain()
            ).officialSite
        }

        // Then
        assertEquals(sites, mapped)
    }

    @Test
    fun `GIVEN an IMDb id that is not tt and digits WHEN mapped THEN no IMDb link`() {
        // Given: the id becomes part of a URL, so only the shape IMDb gives titles is accepted
        val ids =
            listOf(PERSON_ID, PREFIX_ONLY_ID, LETTERS_AFTER_DIGITS_ID, DIGITS_ONLY_ID, PATH_ID)

        // When
        val mapped = ids.map { imdb ->
            checkNotNull(
                ShowDto(id = ID, name = FROM_NAME, externals = ExternalsDto(imdb = imdb)).toDomain()
            ).imdbUrl
        }

        // Then
        assertEquals(listOf(null, null, null, null, null), mapped)
    }

    @Test
    fun `GIVEN a valid IMDb id WHEN mapped THEN the link to its title page`() {
        // When: the link is built where the id is validated, so no other layer touches the id
        val show = ShowDto(
            id = ID,
            name = FROM_NAME,
            externals = ExternalsDto(imdb = IMDB_ID)
        ).toDomain()

        // Then
        assertEquals(IMDB_URL, checkNotNull(show).imdbUrl)
    }

    @Test
    fun `GIVEN each TVMaze status WHEN mapped THEN its ShowStatus`() {
        // Given: TVMaze's exact spellings; any other value, even in another case, is kept as sent
        val statuses = listOf(
            STATUS_RUNNING,
            STATUS_ENDED,
            STATUS_TO_BE_DETERMINED,
            STATUS_IN_DEVELOPMENT,
            STATUS_UNKNOWN,
            STATUS_RUNNING_LOWERCASE
        )

        // When
        val mapped = statuses.map { status ->
            checkNotNull(ShowDto(id = ID, name = FROM_NAME, status = status).toDomain()).status
        }

        // Then
        assertEquals(
            listOf(
                ShowStatus.Running,
                ShowStatus.Ended,
                ShowStatus.ToBeDetermined,
                ShowStatus.InDevelopment,
                ShowStatus.Other(STATUS_UNKNOWN),
                ShowStatus.Other(STATUS_RUNNING_LOWERCASE)
            ),
            mapped
        )
    }

    @Test
    fun `GIVEN a blank network and a web channel WHEN mapped THEN the web channel names it`() {
        // Given
        val dto = ShowDto(
            id = ID,
            name = FROM_NAME,
            network = NetworkDto(name = BLANK),
            webChannel = NetworkDto(name = WEB_CHANNEL)
        )

        // When
        val show = checkNotNull(dto.toDomain())

        // Then
        assertEquals(WEB_CHANNEL, show.network)
    }

    @Test
    fun `GIVEN both a network and a web channel WHEN mapped THEN the network names it`() {
        // Given
        val dto = ShowDto(
            id = ID,
            name = FROM_NAME,
            network = NetworkDto(name = BBC_ONE),
            webChannel = NetworkDto(name = WEB_CHANNEL)
        )

        // When
        val show = checkNotNull(dto.toDomain())

        // Then
        assertEquals(BBC_ONE, show.network)
    }

    @Test
    fun `GIVEN only id and name WHEN mapping THEN a show with empty optional data`() {
        // When
        val show = ShowDto(id = ID, name = FROM_NAME).toDomain()

        // Then
        assertEquals(
            Show(
                id = ID,
                name = FROM_NAME,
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
                imdbUrl = null,
                posterSmallUrl = null,
                posterLargeUrl = null,
                summary = BLANK_SUMMARY
            ),
            show
        )
    }

    @Test
    fun `GIVEN an end date WHEN mapping THEN it is parsed`() {
        // When
        val show = ShowDto(id = ID, name = FROM_NAME, ended = ENDED_TEXT).toDomain()

        // Then
        assertEquals(ENDED_DATE, show?.ended)
    }

    @Test
    fun `GIVEN runtime and a different average runtime WHEN mapping THEN runtime wins`() {
        // When: real values of show 37989 (60 and 62)
        val show = ShowDto(
            id = ID,
            name = FROM_NAME,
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
    fun `GIVEN a negative rating WHEN mapping THEN no rating`() {
        // When
        val show = ShowDto(
            id = ID,
            name = FROM_NAME,
            rating = RatingDto(NEGATIVE_RATING)
        ).toDomain()

        // Then
        assertNull(show?.rating)
    }

    @Test
    fun `GIVEN a rating above 10 WHEN mapping THEN no rating`() {
        // When
        val show = ShowDto(
            id = ID,
            name = FROM_NAME,
            rating = RatingDto(RATING_ABOVE_MAX)
        ).toDomain()

        // Then
        assertNull(show?.rating)
    }

    @Test
    fun `GIVEN a NaN rating WHEN mapping THEN no rating`() {
        // When: NetworkJson rejects NaN, but a RatingDto built in code can hold it
        val show = ShowDto(id = ID, name = FROM_NAME, rating = RatingDto(Double.NaN)).toDomain()

        // Then
        assertNull(show?.rating)
    }

    @Test
    fun `GIVEN a rating of 0 or 10 WHEN mapping THEN it is kept`() {
        // When
        val ratings = listOf(MIN_RATING, MAX_RATING).map { rating ->
            ShowDto(id = ID, name = FROM_NAME, rating = RatingDto(rating)).toDomain()?.rating
        }

        // Then
        assertEquals(listOf(MIN_RATING, MAX_RATING), ratings)
    }

    @Test
    fun `GIVEN no runtime but an average runtime WHEN mapping THEN the average is used`() {
        // When
        val show = ShowDto(id = ID, name = FROM_NAME, averageRuntime = AVERAGE_RUNTIME).toDomain()

        // Then
        assertEquals(AVERAGE_RUNTIME, show?.runtimeMinutes)
    }

    private companion object {
        const val FROM_DARKNESS_ID = 4771
        const val BBC_ONE = "BBC One"
        const val AIR_HOUR = 21
        const val ID = 1
        const val BLANK = "  "
        const val BLANK_SUMMARY = ""
        const val RUNTIME = 60
        const val AVERAGE_RUNTIME = 62
        const val ENDED_TEXT = "2020-04-27"
        const val NOT_A_DATE = "garbage"
        const val NOT_A_TIME = "25:99"
        const val AIR_DAY = "Monday"
        val ENDED_DATE: LocalDate = LocalDate.of(2020, 4, 27)
        val FROM_DARKNESS_ENDED: LocalDate = LocalDate.of(2015, 10, 25)
        val FROM_PREMIERED: LocalDate = LocalDate.of(2022, 2, 20)
        const val FROM_RUNTIME = 51
        const val FROM_RATING = 7.8
        const val NEGATIVE_RATING = -1.0
        const val RATING_ABOVE_MAX = 10.5
        const val MIN_RATING = 0.0
        const val MAX_RATING = 10.0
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
        const val IMDB_URL = "https://www.imdb.com/title/tt9813792/"
        const val STATUS_ENDED = "Ended"
        const val STATUS_TO_BE_DETERMINED = "To Be Determined"
        const val STATUS_IN_DEVELOPMENT = "In Development"
        const val STATUS_UNKNOWN = "Pilot ordered"
        const val STATUS_RUNNING_LOWERCASE = "running"
        const val SCRIPT_SITE = "javascript:alert(1)"
        const val FILE_SITE = "file:///sdcard/show.html"
        const val INTENT_SITE = "intent://show#Intent;end"
        const val NO_SCHEME_SITE = "www.mgmplus.com/series/from"
        const val HTTP_SITE = "http://www.mgmplus.com/series/from"
        const val UPPER_CASE_HTTPS_SITE = "HTTPS://WWW.MGMPLUS.COM/SERIES/FROM"
        const val PERSON_ID = "nm0000123"
        const val PREFIX_ONLY_ID = "tt"
        const val LETTERS_AFTER_DIGITS_ID = "tt9813792x"
        const val DIGITS_ONLY_ID = "9813792"
        const val PATH_ID = "tt9813792/../../evil"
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

        /** Real detail: the web channel as network, no time, runtime from the average. */
        val FROM = Show(
            id = FROM_ID,
            name = FROM_NAME,
            genres = listOf(GENRE_DRAMA, GENRE_HORROR, GENRE_SCIENCE_FICTION),
            premiered = FROM_PREMIERED,
            ended = null,
            status = ShowStatus.Running,
            language = LANGUAGE_ENGLISH,
            runtimeMinutes = FROM_RUNTIME,
            rating = FROM_RATING,
            network = WEB_CHANNEL,
            schedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = null),
            officialSite = OFFICIAL_SITE,
            imdbUrl = IMDB_URL,
            posterSmallUrl = POSTER_SMALL,
            posterLargeUrl = POSTER_LARGE,
            summary = FROM_SUMMARY
        )
    }
}
