package com.alvarorevilla.showscout.feature.shows.domain.model

import java.time.LocalDate

/**
 * A TV show as understood by the app.
 *
 * [id] and [name] are guaranteed valid by the data-layer mapper. Nullable fields mean the source
 * did not provide the information, and the UI hides them. Dates are typed (`java.time`), so an
 * invalid value never reaches the UI and presentation formats them in English.
 */
data class Show(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val premiered: LocalDate?,
    val ended: LocalDate?,
    val status: ShowStatus?,
    val language: String?,
    val runtimeMinutes: Int?,
    /** Average rating 0–10, `null` when the show has no ratings (distinct from 0). */
    val rating: Double?,
    /** Broadcast network or, for streaming-only shows, the web channel. */
    val network: String?,
    val schedule: Schedule?,
    val officialSite: String?,
    /**
     * The show's IMDb page, built by the data mapper from an id it validated (`tt` and digits).
     * *Rejected:* the bare id, which would leave the URL to presentation, away from the check
     * that makes it safe to open.
     */
    val imdbUrl: String?,
    val posterSmallUrl: String?,
    val posterLargeUrl: String?,
    /** Plain text; HTML was stripped by the mapper. Empty when absent. */
    val summary: String
) {
    /**
     * Whether new episodes are still airing: the detail shows "Since 2022" only then. Decided from
     * the type, so no layer compares TVMaze's spelling.
     */
    val isRunning: Boolean get() = status == ShowStatus.Running
}
