package com.alvarorevilla.showscout.feature.shows.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import com.alvarorevilla.showscout.feature.shows.presentation.R

// "Science-Fiction" is the only genre rewritten. See decision "TVMaze values in the UI".
private const val GENRE_SCIENCE_FICTION = "Science-Fiction"

private val genreNames = mapOf(GENRE_SCIENCE_FICTION to R.string.genre_science_fiction)

/** "2022 · Drama", "Sunday · 22:00". */
internal const val PART_SEPARATOR = " · "

/** The mark between two separate texts: "★ 7.8 · MGM+". */
internal const val PART_MARK = "·"

/** From this font scale a fixed layout no longer fits its words. See decision "Large text". */
internal const val LARGE_FONT_SCALE = 1.5f

internal const val LIST_SEPARATOR = ", "

/** TalkBack reads "2022, Drama" instead of the visual "2022 · Drama". */
internal fun Modifier.readAsParts(parts: List<String>): Modifier =
    clearAndSetSemantics { text = AnnotatedString(parts.joinToString(LIST_SEPARATOR)) }

/** "Drama, Science fiction"; `null` hides the element. */
@Composable
internal fun genresText(genres: List<String>): String? = genres
    .map { genre -> genreNames[genre]?.let { stringResource(it) } ?: genre }
    .takeIf { it.isNotEmpty() }
    ?.joinToString(LIST_SEPARATOR)
