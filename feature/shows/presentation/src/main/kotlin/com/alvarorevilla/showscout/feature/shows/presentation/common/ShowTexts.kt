package com.alvarorevilla.showscout.feature.shows.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.alvarorevilla.showscout.feature.shows.presentation.R
import java.util.Locale

/*
 * TVMaze sends genres, statuses and languages in English. They are closed sets of values, not
 * content, so they are shown in the user's language (otherwise a Spanish screen reads half
 * translated: "Estado: Ended"); names and summaries stay as received. A value TVMaze adds later
 * and we do not know is shown as received, never hidden.
 */

private const val GENRE_ACTION = "Action"
private const val GENRE_ADULT = "Adult"
private const val GENRE_ADVENTURE = "Adventure"
private const val GENRE_ANIME = "Anime"
private const val GENRE_CHILDREN = "Children"
private const val GENRE_COMEDY = "Comedy"
private const val GENRE_CRIME = "Crime"
private const val GENRE_DIY = "DIY"
private const val GENRE_DRAMA = "Drama"
private const val GENRE_ESPIONAGE = "Espionage"
private const val GENRE_FAMILY = "Family"
private const val GENRE_FANTASY = "Fantasy"
private const val GENRE_FOOD = "Food"
private const val GENRE_HISTORY = "History"
private const val GENRE_HORROR = "Horror"
private const val GENRE_LEGAL = "Legal"
private const val GENRE_MEDICAL = "Medical"
private const val GENRE_MUSIC = "Music"
private const val GENRE_MYSTERY = "Mystery"
private const val GENRE_NATURE = "Nature"
private const val GENRE_ROMANCE = "Romance"
private const val GENRE_SCIENCE_FICTION = "Science-Fiction"
private const val GENRE_SPORTS = "Sports"
private const val GENRE_SUPERNATURAL = "Supernatural"
private const val GENRE_THRILLER = "Thriller"
private const val GENRE_TRAVEL = "Travel"
private const val GENRE_WAR = "War"
private const val GENRE_WESTERN = "Western"
private const val STATUS_RUNNING = "Running"
private const val STATUS_ENDED = "Ended"
private const val STATUS_TO_BE_DETERMINED = "To Be Determined"
private const val STATUS_IN_DEVELOPMENT = "In Development"

private val genreNames = mapOf(
    GENRE_ACTION to R.string.genre_action,
    GENRE_ADULT to R.string.genre_adult,
    GENRE_ADVENTURE to R.string.genre_adventure,
    GENRE_ANIME to R.string.genre_anime,
    GENRE_CHILDREN to R.string.genre_children,
    GENRE_COMEDY to R.string.genre_comedy,
    GENRE_CRIME to R.string.genre_crime,
    GENRE_DIY to R.string.genre_diy,
    GENRE_DRAMA to R.string.genre_drama,
    GENRE_ESPIONAGE to R.string.genre_espionage,
    GENRE_FAMILY to R.string.genre_family,
    GENRE_FANTASY to R.string.genre_fantasy,
    GENRE_FOOD to R.string.genre_food,
    GENRE_HISTORY to R.string.genre_history,
    GENRE_HORROR to R.string.genre_horror,
    GENRE_LEGAL to R.string.genre_legal,
    GENRE_MEDICAL to R.string.genre_medical,
    GENRE_MUSIC to R.string.genre_music,
    GENRE_MYSTERY to R.string.genre_mystery,
    GENRE_NATURE to R.string.genre_nature,
    GENRE_ROMANCE to R.string.genre_romance,
    GENRE_SCIENCE_FICTION to R.string.genre_science_fiction,
    GENRE_SPORTS to R.string.genre_sports,
    GENRE_SUPERNATURAL to R.string.genre_supernatural,
    GENRE_THRILLER to R.string.genre_thriller,
    GENRE_TRAVEL to R.string.genre_travel,
    GENRE_WAR to R.string.genre_war,
    GENRE_WESTERN to R.string.genre_western
)

private val statusNames = mapOf(
    STATUS_RUNNING to R.string.status_running,
    STATUS_ENDED to R.string.status_ended,
    STATUS_TO_BE_DETERMINED to R.string.status_to_be_determined,
    STATUS_IN_DEVELOPMENT to R.string.status_in_development
)

/** Between the parts of a line: "2022 · Drama", "Sunday · 22:00". */
internal const val PART_SEPARATOR = " · "

/** The same mark on its own, between two separate texts ("★ 7.8 · MGM+"). */
internal const val PART_MARK = "·"

/** Between the items of a list: "Drama, Comedy". */
internal const val LIST_SEPARATOR = ", "

/** "Drama, Comedia" in Spanish; `null` when there are no genres (the element is hidden). */
@Composable
internal fun localizedGenres(genres: List<String>): String? = genres
    .map { genre -> genreNames[genre]?.let { stringResource(it) } ?: genre }
    .takeIf { it.isNotEmpty() }
    ?.joinToString(LIST_SEPARATOR)

/** "Finalizada" for "Ended" in Spanish. */
@Composable
internal fun localizedStatus(status: String): String =
    statusNames[status]?.let { stringResource(it) } ?: status

/**
 * "Inglés" for "English" in Spanish, using the platform's language names: no strings to maintain.
 * Capitalized because it stands alone as a value.
 */
internal fun localizedLanguage(english: String, locale: Locale): String =
    Locale.getAvailableLocales()
        .firstOrNull { it.getDisplayLanguage(Locale.ENGLISH).equals(english, ignoreCase = true) }
        ?.getDisplayLanguage(locale)
        ?.replaceFirstChar { it.titlecase(locale) }
        ?: english
