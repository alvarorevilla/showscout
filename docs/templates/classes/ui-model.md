# Class — UI model

`:feature:shows:presentation` · pkg `presentation.search` (and `presentation.detail`) · `data class` + `Show.toUiModel()` mapper

## Purpose
`ShowUiModel` is what a list row shows: only the fields it needs, with raw values (a year, the genres as sent, the
rating as a number). It is built from the domain `Show` by the `internal` extension `Show.toUiModel()`, next to it in
the screen's package. The composables format and translate those values in the user's language.

## Why it is designed this way
- **Raw values, formatted by the UI** (decision "Numbers in the UI"). The rating is "8.0" in English and "8,0" in
  Spanish, and genres are translated: both depend on the locale, which only the composition knows. The model keeps
  `rating: Double?` and `genres: List<String>`, and the row builds "2022 · Drama, Horror" with the shared separators
  and `localizedGenres` (`presentation/common/ShowTexts.kt`).
  *Rejected:* formatting in the mapper with a fixed locale — the text would not follow the user's language.
- **Text without language rules is built in the mapper.** The detail model (`ShowDetailUiModel`) gets its years range
  ("2022–2026", "2022–") and its IMDb URL from `toDetailUiModel()`: they read the same in every language.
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
- No `Context`, resources or `Locale` in the mapper: anything that depends on the language is formatted by the
  composables.
- Never expose domain types from a UI model: the detail keeps the schedule as `scheduleDays: List<DayOfWeek>` and
  `airTime: LocalTime?`, not the domain `Schedule` (`java.time` values such as `LocalDate` are fine). Enforced by
  `LayerRulesTest`: a `*UiModel`'s properties hold no type imported from a domain `model` package.

## Template
```kotlin
/**
 * One search-result row, already formatted. Nullable fields mean "do not show this element",
 * never a placeholder value.
 */
data class ShowUiModel(
    /** Stable key for the list and payload of the navigation. */
    val id: Int,
    val name: String,
    /** Premiere year; the row shows "2022 · Drama, Horror", omitting what is missing. */
    val year: Int?,
    /** As TVMaze sends them (English); the row shows them in the user's language. */
    val genres: List<String>,
    /** Formatted by the UI in the user's language ("8.0" / "8,0"). */
    val rating: Double?,
    val posterUrl: String?
)

/** Builds the row; formatting and translation belong to the UI. */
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
/** "2022 · Drama, Horror" in the user's language; `null` when there is neither year nor genre. */
@Composable
private fun subtitle(show: ShowUiModel): String? =
    listOfNotNull(show.year?.toString(), localizedGenres(show.genres))
        .takeIf { it.isNotEmpty() }
        ?.joinToString(PART_SEPARATOR)
```

## How to test it
Pure unit test of the mapper (`ShowUiModelTest`): map a `Show` fixture with and without premiere date and rating and
assert the raw values. The formatting is tested where it happens: `SearchScreenTest` in English and Spanish (decimal
comma, translated genres, unknown genres as sent). It is also covered by the `SearchContent.Success` assertions in
[test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- Text formatted with a fixed locale ("8.0" in a Spanish UI, English genres).
- Domain entities leaking into Compose code.
- Subtitles like `" · Drama"` when a field is missing.
