# Class — mapper

`:feature:shows:data` · pkg `data.mapper` · top-level `internal` extension functions (no base type)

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
- **Cleaning happens here, once.** HTML is stripped from `summary`, `network` falls back to `webChannel`, blank
  strings become `null`, nested objects are flattened, so no consumer repeats the logic.
- **A rating only within TVMaze's 0–10 scale.** A value outside it (or NaN) is a broken record and becomes "no
  rating". *Rejected:* clamping, which would show an invented 0 or 10.

## Rules
- Name it `to<Target>()`; declare it `internal` at top level in a `<Source>Mapper.kt` file.
- Return `Target?` when the source can be invalid; return `Target` only when every input is valid by construction.
- Guard required fields first with early `return null`; never use `!!`.
- Keep it pure: no I/O, no clock, no injected dependencies, no logging.
- Formatting for display belongs to `toUiModel()`, not to `toDomain()`.

## Template
```kotlin
/** Schemes a link may open: a web page. */
private const val HTTP_SCHEME = "http://"
private const val HTTPS_SCHEME = "https://"
private val webSchemes = listOf(HTTP_SCHEME, HTTPS_SCHEME)

/** An IMDb title id: `tt` and digits, the only shape the IMDb link is built from. */
private const val IMDB_TITLE_ID_PATTERN = "^tt\\d+$"
private val imdbTitleId = Regex(IMDB_TITLE_ID_PATTERN)

/** The title page of a validated IMDb id. */
private const val IMDB_TITLE_PREFIX = "https://www.imdb.com/title/"
private const val IMDB_TITLE_SUFFIX = "/"

/**
 * TVMaze's rating scale. A value outside it is a broken record, not a rating: it becomes "no
 * rating" instead of a star with a negative or eleven-out-of-ten score. NaN is outside it too:
 * `NetworkJson` rejects it in a response, and a `Double` built in code that holds it fails every
 * comparison. *Rejected:* clamping, which would show an invented 0 or 10.
 */
private const val MIN_RATING = 0.0
private const val MAX_RATING = 10.0
private val ratingRange = MIN_RATING..MAX_RATING

/** TVMaze's spellings of the statuses the app knows; any other is kept as received. */
private const val STATUS_RUNNING = "Running"
private const val STATUS_ENDED = "Ended"
private const val STATUS_TO_BE_DETERMINED = "To Be Determined"
private const val STATUS_IN_DEVELOPMENT = "In Development"

/**
 * Turns a wire show into a domain [Show], or `null` when it cannot be used: without an `id` it
 * cannot be opened, without a name it cannot be shown. Callers drop `null`s from lists.
 * Everything else is cleaned here, once: HTML stripped, `webChannel` fallback, typed dates,
 * blank or invalid values turned into `null` instead of reaching the UI as an empty row or a
 * broken link (an official site only if http(s), an IMDb id only if `tt` and digits, and then
 * its link is built here, next to that check), a rating only within 0–10. The status becomes a
 * [ShowStatus].
 */
internal fun ShowDto.toDomain(): Show? {
    val validName = name.nonBlank()
    if (id == null || validName == null) return null
    return Show(
        id = id,
        name = validName,
        genres = genres.orEmpty().mapNotNull { genre -> genre.nonBlank() },
        premiered = premiered.toLocalDateOrNull(),
        ended = ended.toLocalDateOrNull(),
        status = status.nonBlank()?.toShowStatus(),
        language = language.nonBlank(),
        runtimeMinutes = runtime ?: averageRuntime,
        rating = rating?.average?.takeIf { average -> average in ratingRange },
        network = network?.name.nonBlank() ?: webChannel?.name.nonBlank(),
        schedule = schedule?.toDomain(),
        officialSite = officialSite.nonBlank()?.takeIf(::isWebAddress),
        imdbUrl = externals?.imdb.nonBlank()?.takeIf(imdbTitleId::matches)?.let(::imdbTitleUrl),
        posterSmallUrl = image?.medium.nonBlank(),
        posterLargeUrl = image?.original.nonBlank(),
        summary = summary?.stripHtml().orEmpty()
    )
}

/**
 * Whether [url] is an http(s) address. The link hands it to whatever app claims its scheme, so a
 * `javascript:`, `file:` or `intent:` value from the API never reaches it. *Rejected:* `Uri.parse`,
 * which accepts any scheme and would still need this check.
 */
private fun isWebAddress(url: String): Boolean =
    webSchemes.any { scheme -> url.startsWith(scheme, ignoreCase = true) }

/**
 * TVMaze's exact spelling; another case of a known word is [ShowStatus.Other], shown as
 * received.
 */
private fun String.toShowStatus(): ShowStatus = when (this) {
    STATUS_RUNNING -> ShowStatus.Running
    STATUS_ENDED -> ShowStatus.Ended
    STATUS_TO_BE_DETERMINED -> ShowStatus.ToBeDetermined
    STATUS_IN_DEVELOPMENT -> ShowStatus.InDevelopment
    else -> ShowStatus.Other(this)
}

/** Only ever called with an id that matched [imdbTitleId], so the URL cannot be bent. */
private fun imdbTitleUrl(id: String): String = IMDB_TITLE_PREFIX + id + IMDB_TITLE_SUFFIX

/** Unknown day names are dropped; an empty time means "not given". */
private fun ScheduleDto.toDomain() = Schedule(
    days = days.orEmpty().mapNotNull { day -> day?.toDayOfWeekOrNull() },
    time = time.toLocalTimeOrNull()
)

/**
 * HTML → plain text with every entity decoded (`&amp;`, `&eacute;`…), using AndroidX's
 * `HtmlCompat` (official, no extra library) instead of a hand-written regex, which misses entities.
 */
private fun String.stripHtml(): String =
    HtmlCompat.fromHtml(this, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()

/** The API may send a blank string for a missing value: like `null`, it means "not given". */
private fun String?.nonBlank(): String? = this?.takeIf { text -> text.isNotBlank() }

// Parsing helpers: an invalid value from the API becomes null, it never throws. Only the parse
// exception is caught, so a real bug still surfaces.
private fun String?.toLocalDateOrNull(): LocalDate? = nonBlank()?.let { text ->
    try {
        LocalDate.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun String?.toLocalTimeOrNull(): LocalTime? = nonBlank()?.let { text ->
    try {
        LocalTime.parse(text)
    } catch (_: DateTimeParseException) {
        null
    }
}

private fun String.toDayOfWeekOrNull(): DayOfWeek? =
    DayOfWeek.entries.firstOrNull { day -> day.name.equals(this, ignoreCase = true) }
```

## How to test it
Robolectric unit tests (`HtmlCompat` needs Android classes): build a `ShowDto` or decode a real
TVMaze fixture, call `toDomain()`, assert the result. Cover missing `id`, blank `name`,
the `webChannel` fallback, blank optional strings, HTML stripping and a rating below 0, above 10 or NaN. Repository-level behavior is covered in
[test-repository](../tests/test-repository.md).

## Common mistakes it prevents
- One malformed record failing an entire search (throwing instead of returning `null`).
- DTOs crossing into the domain because the mapper lived in the wrong module.
- Mapper classes and DI bindings that add ceremony without adding behavior.
- HTML or fallback logic duplicated across screens.
