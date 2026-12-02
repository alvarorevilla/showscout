# Conventions — UX

## Summary
Material 3 with dynamic color, light and dark; every screen renders explicit states; accessible by default; English and Spanish with no hardcoded text.
Screens are stateless functions of `State`, so each state below has a preview and a test.

## Theme
- Material 3, dynamic color on Android 12+ with a fallback palette; light and dark (`ShowScoutTheme`, `:core:designsystem`).
- Colors and typography come only from `MaterialTheme`; no hardcoded colors or text sizes in features.

## States
### Search (`SearchContent`)
| State | When | UI |
|---|---|---|
| `Idle` | Query empty or < 2 chars | Hint "Search for a show" |
| `Loading` | Request ongoing | Skeleton rows with shimmer (no external library) |
| `Empty` | `Success(emptyList())` | Icon + text |
| `Error` | `Failure(DataError)` | Message from `toMessageRes()` + Retry |
| `Success` | Non-empty results | `LazyColumn` keyed by id |

### Detail
Loading (skeleton) · Error (message + Retry) · Success.

### Content
- **List row:** small poster + name + year · genres + rating.
- **Detail:** large poster, name, genres, premiere–end, status, rating, network, language, runtime, schedule, summary, official site and IMDb links.
- Missing optional fields are hidden, not shown as "null" or empty labels.
- Posters use Coil `AsyncImage` with placeholder and error images.
- TVMaze is credited in the app (data licensed CC BY-SA).

## Accessibility checklist
- [ ] `contentDescription` on meaningful images; `null` on decorative ones (row posters next to the name are decorative).
- [ ] Touch targets ≥ 48 dp (rows, Retry, links, back).
- [ ] Headings marked with `semantics { heading() }` (detail title, section titles).
- [ ] Errors announced through a live region (`liveRegion = LiveRegionMode.Polite`).
- [ ] Text in `sp`, scalable; layouts survive 200% font scale without clipping.
- [ ] Contrast from Material 3 color roles only; never encode meaning in color alone.
- [ ] Rows are a single merged, clickable node with a clear label (`Modifier.semantics(mergeDescendants = true)`).
- [ ] Focus order follows reading order; TalkBack reads the list row as one item.

## i18n
- English (`values/`) and Spanish (`values-es/`). No hardcoded user-facing text.
- Every new string MUST be added to both files in the same PR.
- Use placeholders (`%1$s`, `%1$d`) for dynamic values; never concatenate translated fragments.
- Use `<plurals>` for counts (e.g. runtime minutes).
- State stores `@StringRes`, not resolved strings, so text follows the current locale.
- `contentDescription` strings are translated too.
- Data from TVMaze (names, genres, summary) is shown as received; it is not translated.

## Rules
- Every screen MUST handle all of its states explicitly; no blank screens.
- Every state MUST have a `@Preview` (light and dark where colors matter).
- Interactive nodes used by tests MUST expose test tags (`SearchTestTags`, `DetailTestTags`).
- The search field MUST update immediately on typing; only the request is debounced.

## Pitfalls
- Showing a spinner instead of the skeleton makes the layout jump when results arrive.
- Showing `Empty` for a query shorter than 2 chars: that is `Idle`.
- A Retry button without a 48 dp target or label is unusable with TalkBack.
- A hardcoded string in a preview leaks into production when the preview code is reused.

## Related
[presentation layer](../layers/presentation.md) · [errors](../architecture/errors.md) · templates: [screen](../templates/classes/screen.md) · [state](../templates/classes/state.md) · [ui model](../templates/classes/ui-model.md)
