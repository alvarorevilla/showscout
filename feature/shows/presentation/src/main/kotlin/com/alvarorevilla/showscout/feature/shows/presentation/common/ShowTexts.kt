package com.alvarorevilla.showscout.feature.shows.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import com.alvarorevilla.showscout.feature.shows.presentation.R

/*
 * TVMaze sends genres, statuses and languages in English, and the app is English, so they are shown
 * as received. The only exceptions are the few values whose TVMaze spelling reads oddly next to the
 * app's sentence-case text ("Science-Fiction", "To Be Determined"); a full table of every value was
 * rejected, since all the others would map to themselves. A value TVMaze adds later is shown as
 * received, never hidden.
 */

private const val GENRE_SCIENCE_FICTION = "Science-Fiction"
private const val STATUS_TO_BE_DETERMINED = "To Be Determined"
private const val STATUS_IN_DEVELOPMENT = "In Development"

private val genreNames = mapOf(GENRE_SCIENCE_FICTION to R.string.genre_science_fiction)

private val statusNames = mapOf(
    STATUS_TO_BE_DETERMINED to R.string.status_to_be_determined,
    STATUS_IN_DEVELOPMENT to R.string.status_in_development
)

/** Between the parts of a line: "2022 · Drama", "Sunday · 22:00". */
internal const val PART_SEPARATOR = " · "

/** The same mark on its own, between two separate texts ("★ 7.8 · MGM+"). */
internal const val PART_MARK = "·"

/** Between the items of a list: "Drama, Comedy". */
internal const val LIST_SEPARATOR = ", "

/**
 * For a text showing [parts] joined by [PART_SEPARATOR]: TalkBack reads them joined by
 * [LIST_SEPARATOR] instead ("2022, Drama"), because the mark is visual only and would be read
 * aloud. The drawn text does not change.
 */
internal fun Modifier.readAsParts(parts: List<String>): Modifier =
    clearAndSetSemantics { text = AnnotatedString(parts.joinToString(LIST_SEPARATOR)) }

/** "Drama, Science fiction"; `null` when there are no genres (the element is hidden). */
@Composable
internal fun genresText(genres: List<String>): String? = genres
    .map { genre -> genreNames[genre]?.let { stringResource(it) } ?: genre }
    .takeIf { it.isNotEmpty() }
    ?.joinToString(LIST_SEPARATOR)

/** "To be determined" for "To Be Determined"; any other status as received. */
@Composable
internal fun statusText(status: String): String =
    statusNames[status]?.let { stringResource(it) } ?: status
