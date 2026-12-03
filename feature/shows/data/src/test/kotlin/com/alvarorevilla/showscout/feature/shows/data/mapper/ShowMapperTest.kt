package com.alvarorevilla.showscout.feature.shows.data.mapper

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.alvarorevilla.showscout.feature.shows.data.TvMazeFixtures
import com.alvarorevilla.showscout.feature.shows.data.fixture
import com.alvarorevilla.showscout.feature.shows.data.remote.dto.ShowDto
import com.alvarorevilla.showscout.feature.shows.data.testJson
import com.alvarorevilla.showscout.feature.shows.domain.model.Schedule
import com.alvarorevilla.showscout.feature.shows.domain.model.Show
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Spec R3/A7: one place decides what is valid and cleans the data. Robolectric: HtmlCompat. */
@RunWith(AndroidJUnit4::class)
class ShowMapperTest {

    @Test
    fun `GIVEN the real detail of show 139 WHEN mapping THEN every field is filled`() {
        // Given
        val dto = testJson.decodeFromString<ShowDto>(fixture(TvMazeFixtures.SHOW_139))

        // When
        val show = dto.toDomain()

        // Then
        assertEquals(GIRLS, show)
    }

    @Test
    fun `GIVEN odd fields WHEN mapping THEN clean text, web channel, nulls and valid days only`() {
        // Given
        val dto = testJson.decodeFromString<ShowDto>(fixture(TvMazeFixtures.SHOW_WITH_ODD_FIELDS))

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
    fun `GIVEN no id WHEN mapping THEN null`() {
        assertNull(ShowDto(name = NAME).toDomain())
    }

    @Test
    fun `GIVEN a blank name WHEN mapping THEN null`() {
        assertNull(ShowDto(id = ID, name = BLANK).toDomain())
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
        // When: real values of show 1308 (60 and 61)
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
        val dto = testJson.decodeFromString<ShowDto>(WITH_NULL_ENTRIES)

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
        const val ID = 1
        const val NAME = "Girls"
        const val BLANK = "  "
        const val EMPTY = ""
        const val RUNTIME = 60
        const val AVERAGE_RUNTIME = 61
        const val ENDED_TEXT = "2017-04-16"
        val ENDED_DATE: LocalDate = LocalDate.of(2017, 4, 16)
        const val WITH_NULL_ENTRIES =
            """{"id":1,"name":"Girls","genres":["Drama",null],"schedule":{"days":[null,"Sunday"]}}"""
        const val WEB_CHANNEL = "HBO Max"
        const val IMAGES = "https://static.tvmaze.com/uploads/images"
        const val GENRE_DRAMA = "Drama"
        const val GENRE_ROMANCE = "Romance"
        const val STATUS_RUNNING = "Running"
        const val LANGUAGE_ENGLISH = "English"
        const val NETWORK_HBO = "HBO"
        const val OFFICIAL_SITE = "http://www.hbo.com/girls"
        const val IMDB_ID = "tt1723816"
        const val POSTER_SMALL = "$IMAGES/medium_portrait/31/78286.jpg"
        const val POSTER_LARGE = "$IMAGES/original_untouched/31/78286.jpg"
        const val GIRLS_SUMMARY = "This Emmy winning series is a comic look at the assorted " +
            "humiliations and rare triumphs of a group of girls in their 20s."
        const val CLEAN_SUMMARY = "Girls is a comedy & drama about \"growing up\" é"

        val GIRLS = Show(
            id = 139,
            name = NAME,
            genres = listOf(GENRE_DRAMA, GENRE_ROMANCE),
            premiered = LocalDate.of(2012, 4, 15),
            ended = null,
            status = STATUS_RUNNING,
            language = LANGUAGE_ENGLISH,
            runtimeMinutes = 30,
            rating = 6.4,
            network = NETWORK_HBO,
            schedule = Schedule(days = listOf(DayOfWeek.SUNDAY), time = LocalTime.of(22, 0)),
            officialSite = OFFICIAL_SITE,
            imdbId = IMDB_ID,
            posterSmallUrl = POSTER_SMALL,
            posterLargeUrl = POSTER_LARGE,
            summary = GIRLS_SUMMARY
        )
    }
}
