# Class — entity

`:feature:shows:domain` · pkg `domain.model` · immutable `data class` (no base type)

## Purpose
`Show` is the domain representation of a TV show: what the app knows about it, independent of how TVMaze encodes
it and of how the UI displays it. Repositories, use cases and caches all speak in `Show`.

## Why it is designed this way
- **Essential fields are non-null; optional facts are nullable.** `id` (navigation, cache key, list key) and `name`
  (display) are guaranteed by the [mapper](mapper.md), which drops records without them. Everything else is
  genuinely optional in TVMaze, and `null` expresses "unknown" honestly. *Rejected:* making every field non-null
  with placeholders (`""`, `0.0`) — the UI could not tell a missing rating from a zero rating.
- **Collections are non-null** (`genres` is empty when absent) and `summary` is plain text, never `null`; consumers
  do not need a second level of null checks.
- **Immutable `data class` with `val`s only.** Instances are shared between the app-scoped cache, use cases and
  ViewModels across coroutines; immutability makes that safe without copying and gives structural equality for
  tests and `distinctUntilChanged`.
- **Domain naming, not wire naming:** `runtimeMinutes`, `imdbId`, `posterSmallUrl` / `posterLargeUrl` describe
  meaning; the API's nesting (`image.medium`, `externals.imdb`) stays in the data layer.
- **No Android or serialization annotations.** The domain module depends only on `:core:architecture:domain` and
  `javax.inject` (for `@Inject` constructors), so the entity is pure Kotlin and reusable in any test.
- **Typed values, not formatted text.** Dates are `java.time` types (`LocalDate`, `DayOfWeek`, `LocalTime`), validated
  once by the mapper, and the rating a `Double`; formatting (in English, `AppLocale`) is the [UI model](ui-model.md)'s job.

## Rules
- `data class` in `domain.model`, only `val` properties, no behavior beyond trivial derived properties.
- Non-null only for fields the app cannot work without; validate them in the mapper.
- Use `List<T>` (empty when absent) instead of `List<T>?`.
- No `@Serializable`, `@Parcelize`, `@StringRes` or Compose types.

## Template
```kotlin
/**
 * When a show airs. Typed so presentation renders the days and time in English with the phone's
 * 12/24 h setting ("Sunday · 10:00 PM") instead of re-parsing English text from the API.
 *
 * @param days empty when the source gives no days.
 * @param time `null` when the source gives no time.
 */
data class Schedule(val days: List<DayOfWeek>, val time: LocalTime?)

/**
 * A TV show as understood by the app.
 *
 * [id] and [name] are guaranteed valid by the data-layer mapper. Nullable fields mean the source did
 * not provide the information, and the UI hides them. Dates are typed (`java.time`), so an invalid
 * value never reaches the UI and presentation formats them in English.
 */
data class Show(
    val id: Int,
    val name: String,
    val genres: List<String>,
    val premiered: LocalDate?,
    val ended: LocalDate?,
    val status: String?,
    val language: String?,
    val runtimeMinutes: Int?,
    /** Average rating 0–10, `null` when the show has no ratings (distinct from 0). */
    val rating: Double?,
    /** Broadcast network or, for streaming-only shows, the web channel. */
    val network: String?,
    val schedule: Schedule?,
    val officialSite: String?,
    val imdbId: String?,
    val posterSmallUrl: String?,
    val posterLargeUrl: String?,
    /** Plain text; HTML was stripped by the mapper. Empty when absent. */
    val summary: String
)
```

## How to test it
Entities have no logic to test. Tests build them through the `Show` fixtures in `:feature:shows:testing`
([fake](../tests/fake.md)) and assert on them in use-case and repository tests
([test-use-case](../tests/test-use-case.md)).

## Common mistakes it prevents
- DTOs or Android types leaking into business logic.
- Fake default values hiding missing data.
- Shared mutable state between the cache and the UI.
- Display formatting baked into the domain, which ties it to one screen and one locale.
