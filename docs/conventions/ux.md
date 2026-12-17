# Conventions — UX

## Summary
Material 3 with the ShowScout brand (amber on graphite), light and dark; every screen renders explicit states; accessible by default; English only, with no hardcoded text.
Screens are stateless functions of `State`, so each state below has a preview and a test.

## Theme
- Material 3 with the brand palette on every Android version (no dynamic color), Manrope titles; light and dark (`ScoutTheme`, `:core:designsystem`).
- Colors and typography come only from `ScoutTheme.colors` / `ScoutTheme.typography` (the `MaterialTheme` roles, read without importing Material); no hardcoded colors or text sizes in features.
- Spacing and corners come from `ScoutTheme.spacing` (a 4 dp grid: `extraSmall` 4 · `small` 8 · `medium` 12 · `large` 16 · `extraLarge` 24) and `ScoutTheme.shapes` (Material's: `extraSmall` 4 dp, `small` 8 dp). A size unique to one layout (the poster 120×176, a skeleton bar) stays a private constant beside it.
- Light and dark switch in one frame, as the system's own switch does: a per-color fade would turn the whole screen gray halfway.

## Design system
Every visual building block comes from the design system, prefixed `Scout` (as Now in Android prefixes its components with `Nia`). **A component used in two places moves to the design system** (owner rule):

| Component | Module | Wraps |
|---|---|---|
| `ScoutTheme` | `:core:designsystem` | `MaterialTheme` with the brand palette and type scale, light/dark |
| `ScoutTopAppBar` | `:core:designsystem` | `TopAppBar` with back navigation and title semantics |
| `ScoutSearchField` | `:core:designsystem` | State-based `OutlinedTextField(TextFieldState)` configured for search (single line, IME search, clear button that leaves the focus on the field, the placeholder also as accessibility hint text, optional `InputTransformation`: search passes the 100-character cap); width and test tag come from the caller's modifier |
| `ScoutButton` | `:core:designsystem` | `Button`; Material's touch target (≥ 48 dp) asserted by `ScoutButtonTest` |
| `ScoutAsyncImage` | `:core:designsystem` | Coil's `rememberAsyncImagePainter` in an `Image`, on the shared `posterRequest` (the preload's size, so a preloaded poster comes from memory), with a poster placeholder (loading or no URL), a broken-image icon on error, and an optional content description |
| `ScoutIcons` / `ScoutIcon` | `:core:designsystem` | The icon set used by the app, and the icon composable |
| `ScoutText` / `ScoutTheme.typography` / `ScoutTheme.colors` | `:core:designsystem` | Text and the theme's text styles and color roles, without importing Material |
| `ScoutTheme.spacing` / `ScoutTheme.shapes` | `:core:designsystem` | The spacing scale and the corner shapes every screen and component uses |
| `ScoutLinkButton` | `:core:designsystem` | Drawn like a text button, read as a link (its accessibility text carries the URL as a `LinkAnnotation.Url`); opens an external URL and reports a failure instead of crashing (TVMaze credit, official site, IMDb); `ScoutLinkButtonDefaults.StartAlignedContentPadding` lines its text up with the text above |
| `ScoutIconButton` | `:core:designsystem` | `IconButton` for the top bar's back and the search field's clear, 48 dp target; internal to the design system |
| `AppLocale` / `appPluralStringResource` | `:core:designsystem` | Not a component: the one formatting locale (`Locale.US`) and the plural strings resolved with it (through the private `appResources()`), for every string with a number |
| `ScoutSectionTitle` | `:core:designsystem` | Section title marked as a heading for TalkBack |
| `ScoutRating` | `:core:designsystem` | Star + rating with one decimal in English ("8.0" on any phone), read as "Rating 8.0 out of 10" (search row and detail) |
| `ScoutScaffold` / `ScoutSnackbarState` | `:core:designsystem` | Screen frame (top bar, insets) and one-off messages |
| `ScoutSkeleton` / `ScoutSkeletonLine` | `:core:designsystem` | Gray block with shimmer, in a given shape (the poster's for a poster); a bar as tall as one line of a text style; `scoutLoadingAnnouncement`, the skeleton's one TalkBack node. The building blocks of every loading skeleton |
| `ScoutEmpty` / `ScoutError` | `:core:ui` | Empty and error-with-Retry screen states |

Why: one place for look and behavior, own components distinguishable from Material at a glance, and consistent screens. Features never import `androidx.compose.material3` directly; the architecture tests enforce it. Only wrap what the app uses.

## States
### Top bar of the search screen
The title only, no actions: the theme follows the system's light or dark mode (decision "Theme follows the system"),
and there is no language switch: the app is English only, like TVMaze's content. A light/dark change from the system
redraws in place, in one frame; the query and results survive it.

### Search (`SearchContent`)
| State | When | UI |
|---|---|---|
| `HighlyRated` | Query empty (first launch, cleared field) | "Highly rated" heading, the highly rated shows of the first page of the TVMaze index, TVMaze credit at the end; the hint "Find any TV show by its name." if none has a rating |
| `TooShort` | 1 character | Hint "Type at least 2 characters." |
| `Loading` | A Retry or reload of the same query whose request (and the posters on screen, at most 3 s) runs for more than 150 ms; at once for new typed text (the previous content goes, decision "Search while typing"), on first launch and after process death (no cache, a request is certain) | `ShowRowSkeleton` rows: the result row's own layout in gray `ScoutSkeleton` blocks |
| `Empty` | `Success(emptyList())` | `ScoutEmpty`: icon + text |
| `Error` | `Failure(DataError)` | `ScoutError`: message and recovery from `toErrorUi()` (Retry, or Back for `NotFound`); a network error adds the offline icon and the automatic-retry note only while the device is offline (`SearchState.isOffline`), the generic error icon otherwise |
| `Success` | Non-empty results | `LazyColumn` keyed by id |

### Detail
Owner decisions: the poster beside the header (name, years, rating · network, genres); the summary in full; years in
the header ("2012–2017"; "Since 2022" only while running; the premiere year alone when there is no end date and the
show is not running, or it ended the year it started) and full dates in English ("Feb 20, 2022") under Details. Starting (nothing, first
150 ms) · Loading (the detail's own skeleton, line for line, until the data and the poster are ready, at most 3 s) · Error (message + Retry, or Back when the show no longer exists; the offline icon and the automatic-retry note only while offline, `DetailState.isOffline`) · Success.

### Content
- **List row:** small poster + name + year · genres + rating.
- **Detail:** large poster, name, genres, premiere–end, status, rating, network, language, runtime, schedule, summary, official site and IMDb links. The links sit in the header, under the genres, starting where the header text starts.
- Links come only from valid data: an official site only if it is http(s), the IMDb link only if the id is `tt` and digits (the mapper drops anything else).
- Missing optional fields are hidden, not shown as "null" or empty labels; a blank string from TVMaze counts as missing (the mapper turns it into `null`).
- Posters use `ScoutAsyncImage` with placeholder and error images; a missing poster shows the placeholder.
- TVMaze is credited in the app (data licensed CC BY-SA): a "Data from TVMaze" link at the end of the
  highly rated list (owner decision). A link no app can open shows a snackbar.

## Errors and edge cases by element
| Element | Situation | Behavior |
|---|---|---|
| Search field | Empty / 1 character | Highly rated list (cache-first) / "Type at least 2 characters.", no request |
| Search field | Only spaces | Normalized to empty → treated as empty |
| Search field | More than 100 characters | Capped at 100 while typing (`SearchQueryCap`, the domain's limit) and in every request (`SearchQuery.parse`): a surrogate pair (most emoji) across the limit is dropped whole, never cut in half; an emoji of several code points (flags, skin tones) may lose its last ones |
| Search field | Special characters, emoji | Sent URL-encoded by Retrofit (tested with MockWebServer) |
| Search field | Keyboard Search action | Hides the keyboard and searches at once (no debounce); on an error screen it acts as Retry |
| Search field | Process death | Query restored from `SavedStateHandle` and searched at once; the screen starts in Loading (the cache died with the process, a request is certain), never the highly rated list over a typed query |
| Loading | Retry or reload answered in < 150 ms | No skeleton; result shown directly. New typed text shows the skeleton during the debounce, even when cached |
| Loading | New query while loading | Previous request canceled; its result never shown |
| Error | No connection (the monitor reports offline) | "Can’t reach the network. Check your connection.", the note "We’ll try again automatically when the connection comes back." and Retry; **retries automatically when back online** |
| Error | A connection failed while the device reports online | The same message and Retry, no note: no reconnection is coming, so nothing would retry by itself |
| Error | Rate limited (429), server (5xx), unknown | Message + Retry |
| Error | Show not found (404) | Message + **Back** (no Retry that cannot succeed); on the start screen, with nowhere to go back, Retry |
| Error | A new search fails after previous results | Error replaces the old results (they belonged to another query) |
| Retry button | Tapped repeatedly | Only the last attempt counts (`LatestAttemptRunner.replace` cancels the previous one) |
| List row | Double tap / two rows quickly | Only one detail is opened |
| Poster | Missing or fails to load | Placeholder / error image, never an empty box |
| Detail link | No app can open it | Snackbar "No app can open this link."; no crash; tapped again, the new message replaces the one on screen (no queue) |
| Detail link | Official site not http(s), or IMDb id not `tt` and digits | That link is not shown |
| Any | Unexpected bug outside the data layer | Not caught on purpose: a crash shows the bug; catching it would hide it |

## Accessibility checklist
- [ ] `contentDescription` on meaningful images; `null` on decorative ones (row posters next to the name are decorative).
- [ ] Touch targets ≥ 48 dp (rows, Retry, links, back), measured on the touch bounds: Material draws icon buttons at
  40 dp and extends their touch area.
- [ ] Headings marked with `semantics { heading() }` (top bar title, section titles), each once: the detail header repeats
  the name as plain text, so TalkBack's heading list does not have it twice.
- [ ] Errors announced through a live region (`liveRegion = LiveRegionMode.Polite`).
- [ ] Messages that replace the content without moving focus are polite live regions too: "No shows found for “…”."
  (`ScoutEmpty`) and the search hints ("type at least 2 characters", no rated shows), so TalkBack reads them after
  the typed letter. So are "Loading results", the detail's "Loading show" and the lists, which say how many shows they hold ("10 shows",
  `search_results_count`) from a box around the list: the list itself changes on every scroll.
- [ ] The search field keeps a name with text in it (the placeholder is its hint text) and keeps the focus after Clear.
- [ ] Links are read as links, not buttons (`ScoutLinkButton`).
- [ ] Text in `sp`, scalable; layouts survive 200% font scale without clipping or broken words (detail rows put the
  label above the value and the row subtitle wraps from 1.5×, `LARGE_FONT_SCALE`; checked by 200 % screenshots).
- [ ] Visual separators ("·") are hidden from TalkBack: the header's mark is cleared, and a line of parts (the row's
  "2022 · Drama", the schedule's "Sunday · 22:00") is read with a pause instead (`readAsParts`); related lines are one
  merged item.
- [ ] Contrast from Material 3 color roles only; never encode meaning in color alone.
- [ ] Rows are a single merged, clickable node with a clear label (`clickable(onClickLabel = …)` already merges the row).
- [ ] Focus order follows reading order; TalkBack reads the list row as one item and its action as "double-tap to
  open details" (`onClickLabel`, `search_open_details`).

## i18n
- English only (owner decision): `values/` alone, and the APK keeps only English resources
  (`androidResources.localeFilters += "en"`), so library strings (Material, Compose, TalkBack labels) are English too.
  Why: the API has no Spanish (TVMaze has no language parameter; summaries and most titles come in English), so a
  Spanish interface read half translated. If the API served Spanish, the app would ship both languages with a
  language selector.
- No hardcoded user-facing text: strings live in resources (`contentDescription` included); placeholders (`%1$s`,
  `%1$d`) for dynamic values, never concatenated fragments; `<plurals>` for counts (runtime minutes).
- Strings with a number (`<plurals>`: runtime minutes, the too-short hint, the results count) go through
  `appPluralStringResource` (the resources resolved with `AppLocale`, by the private `appResources()`): the plural category and the digits of `%d` come from
  the resources' locale, so a phone in Russian would read "51 minute" and one in Arabic non-Latin digits. The
  activity's locale is not overridden, because the air time reads the phone's 12/24 h setting from it.
- State stores `@StringRes`, not resolved strings: the reducer stays free of `Context`.
- Names, summaries, genres, statuses and languages from TVMaze are shown as received. Only three title-case spellings
  go through strings in sentence case ("Science-Fiction" → "Science fiction", "To Be Determined" → "To be determined",
  "In Development" → "In development"); any other value, known or not, is shown as received. Statuses are typed in
  the domain (`ShowStatus`), so each known one has its string ("Running", "Ended") and an unknown one is
  `Other`, shown as TVMaze sends it.
- Dates, day names, times and numbers are formatted by the UI with one constant locale, `AppLocale` (`Locale.US`,
  `:core:designsystem`), whatever the phone's language: "Feb 20, 2022", "Sunday", rating "7.8". UI models keep the raw
  value; the detail's years ("2008–2013", "Since 2022") are written with `Int.toString`, never `String.format` (the phone's locale).
  `LocaleRulesTest` keeps every file outside the locale package from reading or picking a locale.
- Layout is always left to right (`supportsRtl="false"`): an English interface is not mirrored on an Arabic or
  Hebrew phone.
- The air time follows the phone's 12/24 h setting, a user setting rather than a language ("9:00 PM" or "21:00"):
  `DateFormat.is24HourFormat` picks the skeleton, `getBestDateTimePattern` gives `AppLocale`'s pattern for it.

## Loading skeletons
Each screen has its own skeleton, shaped like its content (owner decision). The common skeleton guidance of design
systems is that a skeleton imitates the real layout; when it cannot, a progress indicator is used instead.
- A content composable that can be loading gets a `<Name>Skeleton` **in the same file** (`ShowRowSkeleton` next to
  `ShowRow`), drawing a gray `ScoutSkeleton` block where each real component goes.
- Both share the same poster size constants and `ScoutTheme.spacing`, so they cannot drift apart.
- A skeleton line is as tall as the text it stands for: the height comes from the theme's type scale
  (`lineHeight` of the style, in dp at the current font scale), not from a copied number. The row and the detail
  skeletons share one design-system component (`ScoutSkeletonLine(style, barHeight)`): a bar centered in a box of
  that height, so the row skeleton's name, subtitle and rating bars sit where those lines do.
- The screen's loading state repeats the row skeleton (lists) or composes section skeletons (detail).
- The whole skeleton is one accessibility node with a "Loading" description, said politely (`Modifier.scoutLoadingAnnouncement(description)`, in the design system).
- Every skeleton has a screenshot test next to its real counterpart's.

## Rules
- Every screen MUST handle all of its states explicitly; no blank screens.
- Every state MUST have a `@Preview` (light and dark where colors matter), except the detail's `Starting`, which draws nothing for its first 150 ms.
- Interactive nodes used by tests MUST expose test tags (`SearchTestTags`, `DetailTestTags`).
- The search field MUST update immediately on typing; only the request is debounced.

## Known limits
- **Automatic retry** reacts only to the device *going* back online (the monitor's first value, the current state, is
  ignored: it would repeat a request that just failed while online). If connectivity returns while a request is in
  flight and that request then fails with a connectivity error, it is retried once at once; if it settles any other
  way, or another request starts before its answer (a new text, a cleared field), the retry is dropped, so a
  network error that happens later while online is never repeated by itself. Each
  reconnection allows one automatic retry only: a retry that fails the same way while the connection looks online
  waits for the next reconnection (or a tap), since retrying on every error while online could loop.
- **Keyboard:** screens draw edge to edge, so `ScoutScaffold` adds the IME inset; content centered on screen (an
  error's Retry) stays above the keyboard.
- **Edge-to-edge lists** (owner decision): the search list and the detail content scroll under the navigation
  bar; the bottom inset (bar or keyboard) is their content padding, so the last item clears it. Empty, error and
  hint states pad by it outside their own scroll. The JVM screenshots have no system bars, so this is checked on the phone
  (gesture and 3-button navigation, keyboard open).
- **Automatic retry only while the screen is observed**: a reconnection while the app is in the background
  (more than 5 s) sends nothing then; on return, if the error waits for the network and the device is online, it
  retries once at once (`retryConnectivityErrors`, over `retryWhenOnline`). The note "We’ll try again
  automatically when the connection comes back." shows only while the device is offline, when a reconnection is the
  next thing that can happen, so it always holds.
  A return keeps no retry for later: an error that happens after it while online waits for a reconnection or a tap.

## Pitfalls
- Showing a spinner instead of the skeleton makes the layout jump when results arrive.
- Showing `Empty` for a query shorter than 2 chars: that is `TooShort` (or the highly rated list when blank).
- A Retry button without a 48 dp target or label is unusable with TalkBack.
- A hardcoded string in a preview leaks into production when the preview code is reused.

## Related
[presentation layer](../layers/presentation.md) · [errors](../architecture/errors.md)
