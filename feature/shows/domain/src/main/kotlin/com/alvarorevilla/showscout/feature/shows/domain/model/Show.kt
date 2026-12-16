package com.alvarorevilla.showscout.feature.shows.domain.model

import java.time.LocalDate

/** A TV show; a `null` field is one TVMaze did not provide, and the UI hides it. */
data class Show(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val premiered: LocalDate?,
    val ended: LocalDate?,
    val status: ShowStatus?,
    val language: String?,
    val runtimeMinutes: Int?,
    /** 0–10; `null` when the show has no ratings (distinct from 0). */
    val rating: Double?,
    /** Broadcast network or, for streaming-only shows, the web channel. */
    val network: String?,
    val schedule: Schedule?,
    val officialSite: String?,
    /** Built by the mapper from a validated id. See decision "Link validation". */
    val imdbUrl: String?,
    val posterSmallUrl: String?,
    val posterLargeUrl: String?,
    /** Plain text, HTML stripped; empty when absent. */
    val summary: String
) {
    val isRunning: Boolean get() = status == ShowStatus.Running
}
