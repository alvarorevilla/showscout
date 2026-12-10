package com.alvarorevilla.showscout.feature.shows.data

import kotlinx.serialization.json.Json

/** Same JSON configuration as the app (`:core:network`): unknown fields ignored. */
internal val testJson = Json { ignoreUnknownKeys = true }

/** Reads a JSON fixture from `src/test/resources/tvmaze`. */
internal fun fixture(name: String): String =
    checkNotNull(Thread.currentThread().contextClassLoader?.getResource("$FIXTURES_DIR$name")) {
        "$MISSING_FIXTURE$name"
    }.readText()

private const val FIXTURES_DIR = "tvmaze/"
private const val MISSING_FIXTURE = "Missing fixture: "

internal object TvMazeFixtures {
    const val SEARCH_FROM = "search_from.json"
    const val SEARCH_WITH_INVALID_ITEMS = "search_with_invalid_items.json"
    const val SHOW_54723 = "show_54723.json"
    const val SHOW_WITH_ODD_FIELDS = "show_with_odd_fields.json"

    /** Five real shows of `/shows?page=0`, one of them (Utopia) without a rating. */
    const val SHOWS_PAGE_0 = "shows_page_0.json"
}
