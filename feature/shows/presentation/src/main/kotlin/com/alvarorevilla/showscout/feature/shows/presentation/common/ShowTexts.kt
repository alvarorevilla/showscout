package com.alvarorevilla.showscout.feature.shows.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import com.alvarorevilla.showscout.feature.shows.presentation.R

/*
 * TVMaze sends genres and languages in English, and the app is English, so they are shown as
 * received. The only genre exception is "Science-Fiction", whose spelling reads oddly next to the
 * app's sentence-case text; a full table of every genre was rejected, since all the others would
 * map to themselves.
 */

private const val GENRE_SCIENCE_FICTION = "Science-Fiction"

private val genreNames = mapOf(GENRE_SCIENCE_FICTION to R.string.genre_science_fiction)

/** Between the parts of a line: "2022 · Drama", "Sunday · 22:00". */
internal const val PART_SEPARATOR = " · "

/** The same mark on its own, between two separate texts ("★ 7.8 · MGM+"). */
internal const val PART_MARK = "·"

/**
 * From this font scale a fixed layout no longer fits its words: the detail's label column moves
 * above its value and a row's subtitle wraps instead of being cut.
 */
internal const val LARGE_FONT_SCALE = 1.5f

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
