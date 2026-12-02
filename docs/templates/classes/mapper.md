# Class — mapper

`:feature:shows:data` · pkg `data.remote.mapper` · top-level `internal` extension functions (no base type)

## Purpose
Converts a transport model into a domain model (`ShowDto.toDomain()` in data) or a domain model into a UI model
(`Show.toUiModel()` in presentation, see [ui-model](ui-model.md)). It is the single place where wire data is
validated, defaulted and cleaned.

## Why it is designed this way
- **Extension functions, not mapper classes.** Mapping is a pure, stateless transformation: it has no
  dependencies to inject and nothing to mock. A top-level function is cheaper, reads naturally
  (`dto.toDomain()`), and is tested by calling it. *Rejected:* `ShowMapper` classes or a `Mapper<I, O>` base
  interface injected via Hilt — boilerplate and DI bindings with no behavioral benefit. This is why the archetype
  has no mapper base class ([archetype](../../architecture/archetype.md)).
- **`internal` and placed next to the source type.** The DTO mapper lives in the data module, so the domain never
  learns that DTOs exist; the UI mapper lives in presentation, so the domain never learns about display formatting.
- **Returns `null` for invalid items instead of throwing.** A show without `id` or `name` cannot be displayed or
  navigated to. Returning `null` lets the caller drop that one item (`mapNotNull`) while keeping the rest of the
  search results. *Rejected:* throwing — one malformed record would fail the whole list; and inventing an id or a
  name would create entities the app cannot use.
- **Only essential fields are required.** Everything else maps to `null` or an empty value, matching the
  nullability of [Show](entity.md); the UI decides how to present missing data.
- **Cleaning happens here, once.** HTML is stripped from `summary`, `network` falls back to `webChannel`, nested
  objects are flattened, so no consumer repeats the logic.

## Rules
- Name it `to<Target>()`; declare it `internal` at top level in a `<Source>Mapper.kt` file.
- Return `Target?` when the source can be invalid; return `Target` only when every input is valid by construction.
- Guard required fields first with early `return null`; never use `!!`.
- Keep it pure: no I/O, no clock, no injected dependencies, no logging.
- Formatting for display belongs to `toUiModel()`, not to `toDomain()`.

## Template
```kotlin
/**
 * Maps a TVMaze show to the domain [Show].
 *
 * Returns `null` when the record lacks the fields the app cannot work without ([Show.id] for
 * navigation and caching, a non-blank [Show.name] for display). Callers drop those items with
 * `mapNotNull` rather than failing the whole response.
 *
 * Optional fields are passed through as `null`; the domain does not invent values for them.
 */
internal fun ShowDto.toDomain(): Show? {
    val id = id ?: return null
    val name = name?.takeIf { it.isNotBlank() } ?: return null
    return Show(
        id = id,
        name = name,
        genres = genres.orEmpty(),
        premiered = premiered,
        ended = ended,
        status = status,
        language = language,
        runtimeMinutes = runtime,
        rating = rating?.average,
        // Streaming-only shows have no broadcast network; the web channel is the equivalent.
        network = network?.name ?: webChannel?.name,
        schedule = schedule?.toDomain(),
        officialSite = officialSite,
        imdbId = externals?.imdb,
        posterSmallUrl = image?.medium,
        posterLargeUrl = image?.original,
        // TVMaze returns HTML; the domain stores plain text so no layer renders markup.
        summary = summary.orEmpty().stripHtml(),
    )
}
```

## How to test it
Plain JVM unit tests: build a `ShowDto`, call `toDomain()`, assert the result. Cover missing `id`, blank `name`,
the `webChannel` fallback and HTML stripping. Repository-level behavior is covered in
[test-repository](../tests/test-repository.md).

## Common mistakes it prevents
- One malformed record failing an entire search (throwing instead of returning `null`).
- DTOs crossing into the domain because the mapper lived in the wrong module.
- Mapper classes and DI bindings that add ceremony without adding behavior.
- HTML or fallback logic duplicated across screens.
