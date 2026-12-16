package com.alvarorevilla.showscout.feature.shows.presentation

import com.alvarorevilla.showscout.feature.shows.domain.model.ShowStatus
import com.alvarorevilla.showscout.feature.shows.presentation.detail.ShowDetailUiModel
import com.alvarorevilla.showscout.feature.shows.presentation.detail.toDetailUiModel
import com.alvarorevilla.showscout.feature.shows.presentation.search.ShowUiModel
import com.alvarorevilla.showscout.feature.shows.testing.aShow
import java.time.LocalDate

private const val POSTER_DIR = "posters/"
private const val JPG = ".jpg"
private const val LARGE = "_large"

private const val DRAMA = "Drama"
private const val CRIME = "Crime"
private const val THRILLER = "Thriller"
private const val ADVENTURE = "Adventure"
private const val SCIENCE_FICTION = "Science-Fiction"
private const val FANTASY = "Fantasy"
private const val ACTION = "Action"
private const val ANIME = "Anime"
private const val MYSTERY = "Mystery"
private const val SUPERNATURAL = "Supernatural"

private const val BREAKING_BAD = "Breaking Bad"
private const val FIREFLY = "Firefly"
private const val GAME_OF_THRONES = "Game of Thrones"
private const val THE_WIRE = "The Wire"
private const val PERSON_OF_INTEREST = "Person of Interest"
private const val DEATH_NOTE = "Death Note"
private const val STARGATE_SG_1 = "Stargate SG·1"
private const val DARK_MATTER = "Dark Matter"
private const val DARK_WINDS = "Dark Winds"
private const val DARK_ANGEL = "Dark Angel"
private const val THE_DARK = "The Dark"
private const val DARK_HEART = "Dark Heart"

private const val DARK_ID = 17861
private const val DARK_LANGUAGE = "German"
private const val DARK_RUNTIME = 56
private const val DARK_NETWORK = "Netflix"
private const val DARK_SITE = "https://www.netflix.com/title/80100172"
private const val DARK_IMDB = "https://www.imdb.com/title/tt5753856/"
private const val DARK_SUMMARY =
    "A family saga with a supernatural twist, Dark is set in a German town in present day where " +
        "the disappearance of two young children exposes the double lives and fractured " +
        "relationships among four families."

/**
 * Real TVMaze data and posters for the screenshot tests: the shows the README's demo GIF shows
 * (start screen, a search for "dark" and the detail of Dark), so the references and the README look
 * like the app on the phone. Posters are test resources (`src/test/resources/posters`), never
 * downloaded; their paths are the image URLs, which `captureScout` seeds into Coil's memory cache.
 */
internal object ScreenshotShows {
    const val DARK = "Dark"
    const val DARK_QUERY = "dark"

    private fun poster(id: Int) = POSTER_DIR + id + JPG

    private fun row(id: Int, name: String, year: Int, genres: List<String>, rating: Double) =
        ShowUiModel(id, name, year, genres, rating, poster(id))

    /** The start screen: the first rows of TVMaze's index, highest rating first. */
    val HIGHLY_RATED = listOf(
        row(169, BREAKING_BAD, 2008, listOf(DRAMA, CRIME, THRILLER), 9.2),
        row(180, FIREFLY, 2002, listOf(DRAMA, ADVENTURE, SCIENCE_FICTION), 9.0),
        row(82, GAME_OF_THRONES, 2011, listOf(DRAMA, ADVENTURE, FANTASY), 8.9),
        row(179, THE_WIRE, 2002, listOf(DRAMA, CRIME), 8.9),
        row(2, PERSON_OF_INTEREST, 2011, listOf(ACTION, CRIME, SCIENCE_FICTION), 8.8),
        row(40, DEATH_NOTE, 2006, listOf(ANIME, FANTASY, THRILLER), 8.8),
        row(204, STARGATE_SG_1, 1997, listOf(ACTION, ADVENTURE, SCIENCE_FICTION), 8.8)
    )

    /** A search for "dark", in TVMaze's order. */
    val DARK_RESULTS = listOf(
        row(DARK_ID, DARK, 2017, listOf(DRAMA, SCIENCE_FICTION, SUPERNATURAL), 8.2),
        row(61315, DARK_MATTER, 2024, listOf(SCIENCE_FICTION, THRILLER, MYSTERY), 7.5),
        row(56325, DARK_WINDS, 2022, listOf(CRIME, THRILLER, MYSTERY), 7.5),
        row(1819, DARK_MATTER, 2015, listOf(ACTION, ADVENTURE, SCIENCE_FICTION), 8.2),
        row(554, DARK_ANGEL, 2000, listOf(ACTION, SCIENCE_FICTION), 8.6),
        row(85706, THE_DARK, 2026, listOf(CRIME, THRILLER), 6.7),
        row(33751, DARK_HEART, 2018, listOf(DRAMA, CRIME), 6.7)
    )

    /** The detail of Dark, with the larger poster the detail uses. */
    val DARK_DETAIL: ShowDetailUiModel = aShow(
        id = DARK_ID,
        name = DARK,
        genres = listOf(DRAMA, SCIENCE_FICTION, SUPERNATURAL),
        premiered = LocalDate.of(2017, 12, 1),
        ended = LocalDate.of(2020, 6, 27),
        rating = 8.2,
        schedule = null,
        posterLargeUrl = POSTER_DIR + DARK_ID + LARGE + JPG,
        status = ShowStatus.Ended,
        language = DARK_LANGUAGE,
        runtimeMinutes = DARK_RUNTIME,
        network = DARK_NETWORK,
        officialSite = DARK_SITE,
        imdbUrl = DARK_IMDB,
        summary = DARK_SUMMARY
    ).toDetailUiModel()

    /** Every poster above, for `captureScout(posters = …)`. */
    val POSTERS: List<String> =
        (HIGHLY_RATED + DARK_RESULTS).mapNotNull(ShowUiModel::posterUrl) +
            listOfNotNull(DARK_DETAIL.posterUrl)
}
