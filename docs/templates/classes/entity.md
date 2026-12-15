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
- **Domain naming, not wire naming:** `runtimeMinutes`, `imdbUrl`, `posterSmallUrl` / `posterLargeUrl` describe
  meaning; the API's nesting (`image.medium`, `externals.imdb`) stays in the data layer.
- **No Android or serialization annotations.** The domain module depends only on `:core:architecture:domain` and
  `javax.inject` (for `@Inject` constructors), so the entity is pure Kotlin and reusable in any test.
- **Typed values, not TVMaze's strings.** `status` is a `ShowStatus` (`Running`, `Ended`, `ToBeDetermined`,
  `InDevelopment`, `Other(raw)`), so a rule such as "Since 2022 only while running" is a property (`isRunning`) and
  presentation maps each case to a text instead of comparing `"Running"`. *Rejected:* a `String` status (the spelling
  spread into the UI); an enum without `Other` (a status TVMaze adds later would be lost). Links arrive ready:
  `imdbUrl` is built by the mapper next to the id check that makes it safe.
- **Inputs with rules are value types.** `SearchQuery` is a `@JvmInline value class` with a private constructor: the
  only way to get one is `SearchQuery.parse(text)` → `Blank` / `TooShort` / `Valid(query)`, which normalizes, caps
  and checks the minimum in one place, so the use case and the repository port receive a query that is normalized
  by its type. *Rejected:* a `String` with a comment saying it "arrives normalized".
- **Typed values, not formatted text.** Dates are `java.time` types (`LocalDate`, `DayOfWeek`, `LocalTime`), validated
  once by the mapper, and the rating a `Double`; formatting (in English, `AppLocale`) is the [UI model](ui-model.md)'s job.

## Rules
- `data class` in `domain.model`, only `val` properties, no behavior beyond derived properties that state a domain
  rule (`isRunning`).
- Non-null only for fields the app cannot work without; validate them in the mapper.
- Use `List<T>` (empty when absent) instead of `List<T>?`.
- No `@Serializable`, `@Parcelize`, `@StringRes` or Compose types.

## Template
```kotlin
// :feature:shows:domain · Schedule.kt
/**
 * When a show airs. Typed so presentation renders the days and time in English with the phone's
 * 12/24 h setting ("Sunday · 10:00 PM") instead of re-parsing English text from the API.
 *
 * @param days empty when the source gives no days.
 * @param time `null` when the source gives no time.
 */
public data class Schedule(val days: List<DayOfWeek>, val time: LocalTime?)

// :feature:shows:domain · Show.kt
/**
 * A TV show as understood by the app.
 *
 * [id] and [name] are guaranteed valid by the data-layer mapper. Nullable fields mean the source
 * did not provide the information, and the UI hides them. Dates are typed (`java.time`), so an
 * invalid value never reaches the UI and presentation formats them in English.
 */
public data class Show(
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
     * *Rejected:* the bare id, which left the URL to presentation, away from the check that makes
     * it safe to open.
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
```
`ShowStatus` (a sealed interface with `Other(raw)`) and `SearchQuery` (value class, private constructor, `parse`,
`normalize`, `MIN_LENGTH` and `MAX_LENGTH`) live next to it, each in its own file.

## How to test it
Derived rules are tested on the entity (`ShowTest`: `isRunning` for each status) and value types on their own
(`SearchQueryTest`: every `parse` outcome). Tests build them through the `Show` fixtures in `:feature:shows:testing`
([fake](../tests/fake.md)) and assert on them in use-case and repository tests
([test-use-case](../tests/test-use-case.md)).

## Common mistakes it prevents
- DTOs or Android types leaking into business logic.
- Fake default values hiding missing data.
- Shared mutable state between the cache and the UI.
- Display formatting baked into the domain, which ties it to one screen and one locale.
