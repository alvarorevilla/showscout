# ShowScout

Android app to search TV shows and see their details, built with Jetpack Compose over the public
[TVMaze API](https://www.tvmaze.com/api): type a query, get a list, open a show. It is built for what the test evaluates:
clean architecture, separation of responsibilities, correct concurrency and cancellation, an in-memory cache with expiry,
and tests that prove every requirement.

<p align="center">
  <img src="docs/images/showscout-demo.gif" width="300"
       alt="Cold start, top-rated list, searching &quot;dark&quot;, opening the show Dark and going back">
</p>

<sub>Recorded on a physical phone (Android 14): cold start, top-rated list, search "dark", open the show Dark, back.</sub>

## Screenshots
The reference images of the screenshot tests (Roborazzi), with the real TVMaze data and posters of the GIF.

| | Start (top rated) | Results | Detail | Error |
|---|---|---|---|---|
| **Light** | ![Top rated, light](feature/shows/presentation/src/test/screenshots/search_top_rated_light.png) | ![Results, light](feature/shows/presentation/src/test/screenshots/search_success_light.png) | ![Detail, light](feature/shows/presentation/src/test/screenshots/detail_full_light.png) | ![Error, light](feature/shows/presentation/src/test/screenshots/search_error_light.png) |
| **Dark** | ![Top rated, dark](feature/shows/presentation/src/test/screenshots/search_top_rated_dark.png) | ![Results, dark](feature/shows/presentation/src/test/screenshots/search_success_dark.png) | ![Detail, dark](feature/shows/presentation/src/test/screenshots/detail_full_dark.png) | ![Error, dark](feature/shows/presentation/src/test/screenshots/search_error_dark.png) |

## API
[TVMaze](https://www.tvmaze.com/api): public and with no API key, so the app runs as is. Data under CC BY-SA 4.0;
TVMaze is credited in the app.

| Use | Request |
|---|---|
| Search | `GET https://api.tvmaze.com/search/shows?q={query}` (at most 10 results, no paging) |
| Start screen | `GET https://api.tvmaze.com/shows?page=0`, ranked by rating in the domain |
| Detail | `GET https://api.tvmaze.com/shows/{id}` |

Chosen because it needs no key, answers a search with posters, ratings and genres, and has a detail endpoint by id.

## How to run
Requirements: Android Studio 2026.2 or newer (checked with 2026.2.3; the project uses AGP 9.5) and Android SDK 37.
Gradle runs on JDK 21 and downloads it if missing.

```
./gradlew installDebug                    # install the app on a connected device or emulator
./gradlew testDebugUnitTest               # unit, UI, screenshot and architecture tests
./gradlew connectedDebugAndroidTest       # E2E on a connected device
./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport
                                          # full check (there is no CI: run before every push)
./gradlew recordRoborazziDebug            # re-record screenshots after an intended visual change
```

## Cancellation
- **Cancelled at the keystroke.** Each change of the trimmed text is a new load, and so is a keyboard Search or a Retry
  that has something to redo; `flatMapLatest` over the loads cancels the running one at once. A typed load waits the
  350 ms debounce as its first step, so fast typing still sends one request; Search and Retry run at once.
- **Strict:** the previous content goes at once (skeleton, or "type at least 2 characters"), never under a new text.
- **Results carry their query** and the reducer drops any that is not the field's: a safety net.
- **The HTTP call is really cancelled** (OkHttp closes the request), and `CancellationException` is never swallowed:
  `safeCall` rethrows it, and there is no `runCatching` in suspend code.

More in [cancellation](docs/architecture/cancellation.md).

## Cache
- **In memory, per query**, normalized once by the use case (trimmed, single spaces) and lowercased by the repository:
  "FROM", " from " and "from" share an entry. The detail and the start screen have their own caches.
- **TTL 5 minutes**, counted with `SystemClock.elapsedRealtime`, so it keeps counting while the phone sleeps and a clock
  change cannot expire or extend an entry. Tests advance an injected clock.
- **Valid → no network; expired → fetched and updated.** Only successes are stored, so a failure is retried next time.
- **Thread-safe:** a `Mutex` guards the map, and the network call runs outside the lock. At most 50 entries per cache,
  least recently used first out.

More in [cache](docs/architecture/cache.md).

## Architecture
- **Clean Architecture:** data, domain and presentation are separate Gradle modules (`presentation → domain ← data`). The
  domain is pure Kotlin/JVM, so the compiler rejects Android there; it defines the `ShowRepository` port and data
  implements it.
- **MVI with a reducer:** the UI sends user events only; every state change is an internal result (async ones
  included) that goes through one pure `reduce(state, result)`.
- **Errors are values:** `Outcome<T, DataError>` from data to presentation; each error maps to a message and the recovery
  that works (Retry, automatic retry when back online, or Back).
- **Enforced by tests:** Konsist architecture tests check the layer rules, naming and the base classes.

More in [modules](docs/architecture/modules.md); every decision with its reason and the rejected alternative is in
[decisions](docs/architecture/decisions.md); the full guide starts at [docs/](docs/README.md).

## Tests
Unit tests with virtual time (ViewModels, use cases, repository, caches, data sources against MockWebServer with real
TVMaze responses); fakes over mocks, and MockK where the statement asks for mocked repositories; Compose UI and
screenshot tests in light and dark; Konsist architecture tests; E2E on a phone against MockWebServer. Line coverage of
at least 80 % on the logic modules is enforced by `koverVerify`. Every requirement of the statement and the test that
proves it: [requirements](docs/requirements.md).

## Beyond the statement
- Top-rated shows on the start screen.
- Light and dark theme with a switch that is remembered.
- A skeleton until the posters on screen are loaded.
- Automatic retry when the connection returns.
- Edge-to-edge screens.
- TalkBack labels, 48 dp touch targets and text up to 200 %.
- English only, dates and numbers included, whatever the phone's language. The reason is the API: TVMaze has no
  Spanish (no language parameter; summaries and most titles come in English), so a Spanish interface showed
  half-translated screens. If the API served Spanish, the app would ship both languages with a language selector.
- Screens that slide side by side.

**Shows without a poster:** some shows have no image in TVMaze; they show a poster placeholder, never an empty box. It is
a decision, not a missing image.

## Future improvements
- **Disk cache** (Room) for offline use, with stale-while-revalidate.
- **Request de-duplication** for identical concurrent queries.
- **Cast** in the detail screen, and **pagination** of the start screen.
- **CI** running the full check and the E2E on an emulator.

## License
MIT, see [LICENSE](LICENSE). Show data from [TVMaze](https://www.tvmaze.com), CC BY-SA 4.0. The Manrope font is under the
SIL Open Font License 1.1 ([core/designsystem/fonts/Manrope-OFL.txt](core/designsystem/fonts/Manrope-OFL.txt)).
