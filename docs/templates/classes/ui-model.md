# Class — UI model

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · `data class` + `Show.toUiModel()` mapper

## Purpose
`ShowUiModel` is what a list row shows: only the fields it needs, with raw values (a year, the genres as received, the
rating as a number). It is built from the domain `Show` by the `internal` extension `Show.toUiModel()`, next to it in
the screen's package. The composables format those values in English (`AppLocale`).

## Why it is designed this way
- **Raw values, formatted by the UI** (decision "Numbers in the UI"). The rating is "7.8" and dates "Feb 20, 2022" on
  any phone (`AppLocale`); the air time also needs the phone's 12/24 h setting and some genres a string resource, both
  known only in composition. The model keeps `rating: Double?` and `genres: List<String>`, and the row builds
  "2022 · Drama, Horror" with the shared separators and `genresText` (`presentation/common/ShowTexts.kt`).
  *Rejected:* formatting in the mapper — it has no access to the 12/24 h setting or to resources.
- **Links come ready from the domain; rules come from domain types.** The detail model (`ShowDetailUiModel`) copies
  `Show.imdbUrl`, built by the data mapper next to the id check. Its years stay numbers (`Years`: `Range`, `Single`,
  `Since`, the last decided by `Show.isRunning`) because "Since 2022" is English text from a string resource; the
  screen writes them with `yearsText`. The status is a `StatusText` mapped from `ShowStatus` with an exhaustive
  `when`: a string resource for a known status ("To be determined"), TVMaze's text for `Other`. *Rejected:* comparing
  TVMaze's raw spelling (`"Running"`) in presentation; carrying `ShowStatus` itself, which ties composables to the
  domain model.
- **Only what the row needs.** Poster, name, year, genres and rating ([ux](../../conventions/ux.md)); the detail has
  its own model.
- **Nullable means "do not show this element".** `year`, `rating` and `posterUrl` are `null` when unknown, so the row
  hides them (or `ScoutAsyncImage` shows its placeholder) instead of rendering a fake value.
- **`id` is kept** as the `LazyColumn` item key and as the payload of `ShowClicked`.
- **Extension-function mapper**, consistent with the [data mapper](mapper.md): pure, no DI, trivially testable. It is
  `internal` because only this module builds UI models. The domain type never reaches a composable
  ([code-style](../../conventions/code-style.md) forbids entities in the UI).
- **Plain `data class`, no `@Immutable`:** strong skipping covers it.

## Rules
- `data class <Entity>UiModel` in the package of the screen that shows it, with ids, URLs and raw values.
- Mapper `internal fun <Entity>.toUiModel()` next to it; pure and synchronous.
- No `Context`, resources or `Locale` in the mapper: dates, times and numbers are formatted by the composables with
  `AppLocale`.
- Never expose domain types from a UI model: the detail keeps the schedule as `scheduleDays: List<DayOfWeek>` and
  `airTime: LocalTime?`, not the domain `Schedule` (`java.time` values such as `LocalDate` are fine). Enforced by
  `LayerRulesTest`: a `*UiModel`'s properties hold no type imported from a domain `model` package.

## Template
```kotlin
/**
 * One row of the search or highly rated list, with raw values the row formats. Nullable fields mean
 * "do not show this element", never a placeholder value.
 */
internal data class ShowUiModel(
    /** Stable key for the list and payload of the navigation. */
    val id: Int,
    val name: String,
    /** Premiere year; the row shows "2022 · Drama, Horror", omitting what is missing. */
    val year: Int?,
    /** As TVMaze sends them (English); the row rewrites only "Science-Fiction" (`genresText`). */
    val genres: List<String>,
    /** Formatted by the UI with `AppLocale` ("7.8" on any phone). */
    val rating: Double?,
    val posterUrl: String?
)

/** Builds the row; formatting belongs to the UI. */
internal fun Show.toUiModel() = ShowUiModel(
    id = id,
    name = name,
    year = premiered?.year,
    genres = genres,
    rating = rating,
    posterUrl = posterSmallUrl
)
```

The row formats in composition, with no dangling separator when the year or the genres are missing:
```kotlin
/**
 * "2022" and "Drama, Horror", shown as "2022 · Drama, Horror"; empty when there is neither year nor
 * genre, so the line is hidden.
 */
@Composable
private fun subtitleParts(show: ShowUiModel): List<String> =
    listOfNotNull(show.year?.toString(), genresText(show.genres))
```

## How to test it
Pure unit test of the mapper (`ShowUiModelTest`): map a `Show` fixture with and without premiere date and rating and
assert the raw values. The formatting is tested where it happens: `SearchScreenTest` (genres as received, decimal point
also on a phone in Spanish). It is also covered by the `SearchContent.Success` assertions in
[test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- Text formatted with the phone's locale ("8,0" or "20 feb 2022" in an English screen).
- Domain entities leaking into Compose code.
- Subtitles like `" · Drama"` when a field is missing.
