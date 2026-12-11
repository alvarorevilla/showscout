package com.alvarorevilla.showscout.feature.shows.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * Wire model of a TVMaze show (`GET shows/{id}`, each element of `GET shows?page=` and the `show`
 * field of a search result).
 *
 * All fields are nullable on purpose: the API is external and partial records are common.
 * Deciding whether a record is usable is the job of the mapper, not of the decoder.
 */
@Serializable
internal data class ShowDto(
    val id: Int? = null,
    val name: String? = null,
    /** Items nullable too: one `null` entry must not fail the whole response. */
    val genres: List<String?>? = null,
    /** ISO date `yyyy-MM-dd`; parsed (and validated) by the mapper. */
    val premiered: String? = null,
    val ended: String? = null,
    val status: String? = null,
    val language: String? = null,
    val runtime: Int? = null,
    /** Used when [runtime] is missing (common for streaming shows). */
    val averageRuntime: Int? = null,
    val rating: RatingDto? = null,
    /** Broadcast network; `null` for streaming-only shows, which use [webChannel] instead. */
    val network: NetworkDto? = null,
    val webChannel: NetworkDto? = null,
    val schedule: ScheduleDto? = null,
    val officialSite: String? = null,
    val externals: ExternalsDto? = null,
    val image: ImageDto? = null,
    /** Contains HTML markup; stripped by the mapper, never rendered as-is. */
    val summary: String? = null
)

/**
 * One element of `GET search/shows?q=`. The relevance [score] is not used by the app but is
 * declared to document the wire shape; [show] may be absent and is filtered out.
 */
@Serializable
internal data class SearchResultDto(val score: Double? = null, val show: ShowDto? = null)

@Serializable
internal data class RatingDto(val average: Double? = null)

@Serializable
internal data class NetworkDto(val name: String? = null)

/** `time` may be an empty string; `days` are English names ("Sunday"). */
@Serializable
internal data class ScheduleDto(val time: String? = null, val days: List<String?>? = null)

@Serializable
internal data class ExternalsDto(val imdb: String? = null)

/** `medium` for lists, `original` for the detail. */
@Serializable
internal data class ImageDto(val medium: String? = null, val original: String? = null)
