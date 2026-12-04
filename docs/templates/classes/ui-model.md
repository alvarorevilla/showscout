# Class — UI model

`:feature:shows:presentation` · pkg `presentation.model` · `data class` + `Show.toUiModel()` mapper

## Purpose
`ShowUiModel` is a list row ready to display: every value is already formatted, so composables only place text and
images. It is built from the domain `Show` by the `internal` extension `Show.toUiModel()`.

## Why it is designed this way
- **Formatting happens once, in the ViewModel, not during composition.** The reducer maps `Show` → `ShowUiModel`
  when results arrive; composables do no string joins or date parsing on each recomposition.
  *Rejected:* passing `Show` to composables — formatting logic would spread across UI code and the domain type
  would leak into the UI ([code-style](../../conventions/code-style.md) forbids entities in the UI).
- **Only what the row needs.** The list shows poster, name, year · genres and rating ([ux](../../conventions/ux.md)),
  so the model has five fields; the detail screen has its own state.
- **Nullable where the UI shows "nothing".** `rating` and `posterUrl` are `null` when unknown so the row can hide
  the rating or show the Coil placeholder, instead of rendering a fake value.
- **`id` is kept** as the `LazyColumn` item key and as the payload of `ShowClicked`.
- **Extension-function mapper**, consistent with the [data mapper](mapper.md): pure, no DI, trivially testable.
  It is `internal` because only this module builds UI models.
- **Plain `data class`, no `@Immutable`:** strong skipping covers it.

## Rules
- `data class <Entity>UiModel` in `presentation.model` with display-ready `String`s, ids and URLs.
- Mapper `internal fun <Entity>.toUiModel()` next to it; pure and synchronous.
- No `@StringRes` lookups or `Context` in the mapper; locale-dependent text uses resources in composables.
- Never expose domain types from a UI model.

## Template
```kotlin
// PART_SEPARATOR (" · ") and LIST_SEPARATOR (", ") are defined once in presentation/common/ShowTexts.kt.

/**
 * One search-result row, already formatted. Nullable fields mean "do not show this element",
 * never a placeholder value.
 */
data class ShowUiModel(
    /** Stable key for the list and payload of the navigation. */
    val id: Int,
    val name: String,
    /** "2012 · Drama, Comedy"; missing parts are omitted, `null` when there are none. */
    val subtitle: String?,
    /** One decimal, as TVMaze rates ("6.4", "8.0"). */
    val rating: String?,
    val posterUrl: String?
)

/** Builds the row; no dangling separators when the year or the genres are missing. */
internal fun Show.toUiModel() = ShowUiModel(
    id = id,
    name = name,
    subtitle = listOfNotNull(
        premiered?.year?.toString(),
        genres.takeIf { it.isNotEmpty() }?.joinToString(LIST_SEPARATOR)
    ).takeIf { it.isNotEmpty() }?.joinToString(PART_SEPARATOR),
    rating = rating?.toString(),
    posterUrl = posterSmallUrl
)
```

## How to test it
Pure unit test: map a `Show` fixture with and without year, genres and rating and assert the strings. It is also
covered indirectly by `SearchContent.Success` assertions in [test-viewmodel](../tests/test-viewmodel.md).

## Common mistakes it prevents
- Formatting logic duplicated across composables and re-executed on every recomposition.
- Domain entities leaking into Compose code.
- Subtitles like `" · Drama"` when a field is missing.
