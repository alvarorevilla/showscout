package com.alvarorevilla.showscout.feature.shows.data.remote.dto

import kotlinx.serialization.Serializable

/** A TVMaze show, all nullable: whether a partial record is usable is the mapper's call. */
@Serializable
internal data class ShowDto(
    val id: Int? = null,
    val name: String? = null,
    // Items nullable too: one `null` entry must not fail the whole response.
    val genres: List<String?>? = null,
    val premiered: String? = null,
    val ended: String? = null,
    val status: String? = null,
    val language: String? = null,
    val runtime: Int? = null,
    val averageRuntime: Int? = null,
    val rating: RatingDto? = null,
    val network: NetworkDto? = null,
    val webChannel: NetworkDto? = null,
    val schedule: ScheduleDto? = null,
    val officialSite: String? = null,
    val externals: ExternalsDto? = null,
    val image: ImageDto? = null,
    val summary: String? = null
)

@Serializable
internal data class SearchResultDto(val show: ShowDto? = null)

@Serializable
internal data class RatingDto(val average: Double? = null)

@Serializable
internal data class NetworkDto(val name: String? = null)

@Serializable
internal data class ScheduleDto(val time: String? = null, val days: List<String?>? = null)

@Serializable
internal data class ExternalsDto(val imdb: String? = null)

@Serializable
internal data class ImageDto(val medium: String? = null, val original: String? = null)
