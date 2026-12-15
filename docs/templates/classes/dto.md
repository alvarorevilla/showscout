# Class — DTO

`:feature:shows:data` · pkg `data.remote.dto` · no base type (`@Serializable` data class)

## Purpose
Mirrors the JSON returned by the TVMaze API, field by field, so kotlinx.serialization can decode it.
A DTO is a transport shape only: it carries no logic and never leaves `:feature:shows:data`.

## Why it is designed this way
- **Every field is nullable with a `null` default.** TVMaze is a public API outside our control; any field can be
  missing or `null` (no image, no rating, no network for web-only shows). A non-null field would turn one bad item
  into a `SerializationException` that fails the whole response. Validation is deferred to the
  [mapper](mapper.md), which can drop a single invalid item instead.
  *Rejected:* non-null fields with defaults such as `""` or `0` — they hide missing data behind fake values that the
  domain cannot distinguish from real ones.
- **No logic, no computed properties.** Parsing, HTML stripping and fallbacks (`network ?: webChannel`) live in the
  mapper, so the wire format and the business meaning can change independently.
- **Mirrors the wire structure** (nested `RatingDto`, `ImageDto`, `ExternalsDto`, the `SearchResultDto` wrapper)
  instead of flattening it; flattening is a mapping concern.
- **Confined to the data module.** The domain and the UI only see `Show`; a change in the API contract stops at
  the mapper.
- Unknown JSON keys are ignored by the shared `Json` configuration in `:core:network`, so the DTO declares only the
  fields the app uses.

## Rules
- One `@Serializable data class` per JSON object; name it `<Thing>Dto`.
- Every property is `T? = null`, including lists and nested objects.
- Property names match JSON keys; use `@SerialName` only when the key is not a valid Kotlin identifier.
- Declare only the fields the mapper reads. No methods, no `init` blocks, no default business values.
- Never expose a DTO from a public signature outside `data.remote`.

## Template
```kotlin
/**
 * Wire model of a TVMaze show (`GET shows/{id}`, each element of `GET shows?page=0` and the `show`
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
 * One element of `GET search/shows?q=`; [show] may be absent and is filtered out. The relevance
 * `score` is not read: unknown fields are ignored by the `Json` configuration.
 */
@Serializable
internal data class SearchResultDto(val show: ShowDto? = null)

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
```

## How to test it
DTOs are not tested directly. They are exercised through the mapper and the remote data source with JSON fixtures,
and end to end with MockWebServer responses ([test-e2e](../tests/test-e2e.md)).

## Common mistakes it prevents
- A single show with a missing field crashing the decoding of an entire search response.
- Placeholder values (`""`, `0`) leaking into the domain as if they were real data.
- API field names and nesting spreading into the domain or Compose code.
- Business logic hidden in transport classes where it is not covered by mapper tests.
