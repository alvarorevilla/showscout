# Screenshots

## Summary
The reference images of the screenshot tests (Roborazzi), with the real TVMaze data and posters the demo GIF shows (the
start screen, a search for "dark", the detail of Dark). They are the UI the tests verify, so they cannot go stale.

| | Start (highly rated) | Results | Detail | Error |
|---|---|---|---|---|
| **Light** | ![Highly rated, light](../feature/shows/presentation/src/test/screenshots/search_highly_rated_light.png) | ![Results, light](../feature/shows/presentation/src/test/screenshots/search_success_light.png) | ![Detail, light](../feature/shows/presentation/src/test/screenshots/detail_full_light.png) | ![Error, light](../feature/shows/presentation/src/test/screenshots/search_error_light.png) |
| **Dark** | ![Highly rated, dark](../feature/shows/presentation/src/test/screenshots/search_highly_rated_dark.png) | ![Results, dark](../feature/shows/presentation/src/test/screenshots/search_success_dark.png) | ![Detail, dark](../feature/shows/presentation/src/test/screenshots/detail_full_dark.png) | ![Error, dark](../feature/shows/presentation/src/test/screenshots/search_error_dark.png) |

The demo GIF was recorded on a physical phone (Android 14): cold start, highly rated list, search "dark", open the show
Dark, back. Re-record the references after an intended visual change with `./gradlew recordRoborazziDebug`.

## Beyond the statement
What the app does that the statement does not ask for:
- Highly rated shows on the start screen ([decisions](architecture/decisions.md), "Start screen").
- Light and dark theme, following the system ([decisions](architecture/decisions.md), "Theme follows the system").
- A skeleton until the posters on screen are loaded ([ux](conventions/ux.md#loading-skeletons)).
- Automatic retry when the connection returns ([ux](conventions/ux.md#errors-and-edge-cases-by-element)).
- Edge-to-edge screens, and screens that slide side by side.
- TalkBack labels, 48 dp touch targets and text up to 200 % ([ux](conventions/ux.md#accessibility-checklist)).
- English only, dates and numbers included, whatever the phone's language. The reason is the API: TVMaze has no
  Spanish (no language parameter; summaries and most titles come in English), so a Spanish interface would show
  half-translated screens. If the API served Spanish, the app would ship both languages with a language selector
  ([ux](conventions/ux.md#i18n)).

**Shows without a poster:** some shows have no image in TVMaze; they show a poster placeholder, never an empty box. It is
a decision, not a missing image.

## Related
[README](../README.md) · [ux](conventions/ux.md) · [testing](conventions/testing.md) · [decisions](architecture/decisions.md)
