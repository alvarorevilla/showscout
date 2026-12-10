# ShowScout

Android app to search TV shows and see their details, built with Jetpack Compose over the public
[TVMaze API](https://www.tvmaze.com/api).

A small app on purpose: one feature, two screens, so that what the test evaluates is done properly. That means clean
architecture, separation of responsibilities, correct concurrency and cancellation, an in-memory cache with expiry, and
tests that prove every requirement.

<p align="center">
  <img src="docs/images/showscout-demo.gif" width="300"
       alt="Cold start, top-rated list, searching &quot;dark&quot;, opening the show Dark and going back">
</p>

<sub>Recorded on a physical phone (Android 14): cold start, top-rated list, search "dark", open the show Dark, back.</sub>

## Contents
[Screenshots](#screenshots) · [Requirements](#requirements-and-where-they-are-proven) · [API](#api) ·
[Cancellation](#cancellation) · [Cache](#cache) · [Architecture](#architecture) · [Tests](#tests) ·
[How to run](#how-to-run) · [Future improvements](#future-improvements) · [License](#license)

## Screenshots
These are the reference images of the screenshot tests (Roborazzi), so the README shows exactly the UI the tests verify.
They use the same TVMaze data and posters as the GIF; the posters are test resources, so the tests never reach the network.

| | Start (top rated) | Results | Detail | Error |
|---|---|---|---|---|
| **Light** | ![Top rated, light](feature/shows/presentation/src/test/screenshots/search_top_rated_light.png) | ![Results, light](feature/shows/presentation/src/test/screenshots/search_success_light.png) | ![Detail, light](feature/shows/presentation/src/test/screenshots/detail_full_light.png) | ![Error, light](feature/shows/presentation/src/test/screenshots/search_error_light.png) |
| **Dark** | ![Top rated, dark](feature/shows/presentation/src/test/screenshots/search_top_rated_dark.png) | ![Results, dark](feature/shows/presentation/src/test/screenshots/search_success_dark.png) | ![Detail, dark](feature/shows/presentation/src/test/screenshots/detail_full_dark.png) | ![Error, dark](feature/shows/presentation/src/test/screenshots/search_error_dark.png) |

## Requirements and where they are proven
Every requirement of the statement, where it is solved and the test that proves it.

| Requirement | Solved in | Proven by |
|---|---|---|
| Search screen with a text field; results in a list | [`SearchScreen`](feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchScreen.kt), [`SearchViewModel`](feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchViewModel.kt) | [`SearchViewModelTest`](feature/shows/presentation/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchViewModelTest.kt) "GIVEN results WHEN searched THEN Success with rows in order"; [`SearchScreenTest`](feature/shows/presentation/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchScreenTest.kt); E2E [`SearchToDetailTest`](app/src/androidTest/kotlin/com/alvarorevilla/showscout/e2e/SearchToDetailTest.kt) |
| A new search cancels the previous one; old results are never shown | `flatMapLatest` in `SearchViewModel`; `safeCall` rethrows `CancellationException` | [`SearchCancellationTest`](feature/shows/presentation/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchCancellationTest.kt) "GIVEN a running search WHEN the text changes THEN it is cancelled at once and never shown"; [`ShowRemoteDataSourceImplTest`](feature/shows/data/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/data/remote/ShowRemoteDataSourceImplTest.kt) "GIVEN a held response WHEN the search is cancelled THEN the HTTP call is cancelled too"; E2E "GIVEN a slow search WHEN a new query THEN only its results ever show" |
| Detail screen when a result is selected, with at least three fields | [`DetailScreen`](feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/detail/DetailScreen.kt) (poster, years, rating, network, genres, summary, status, dates, language, runtime, schedule, links) | [`DetailViewModelTest`](feature/shows/presentation/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/detail/DetailViewModelTest.kt) "GIVEN an id WHEN the screen is observed THEN that show is loaded and shown"; [`DetailScreenTest`](feature/shows/presentation/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/detail/DetailScreenTest.kt); E2E "GIVEN results WHEN a show is tapped THEN its detail and back to the list" |
| Data, Domain and Presentation separated | 18 Gradle modules, `presentation → domain ← data` ([modules](docs/architecture/modules.md)) | [`LayerRulesTest`](architecture-tests/src/test/kotlin/com/alvarorevilla/showscout/architecture/LayerRulesTest.kt) (Konsist) and the compiler: a forbidden import does not build |
| Declarative UI | Jetpack Compose: stateless `XScreen` + stateful `XRoute` | Compose UI tests and 24 screenshot tests, light and dark |
| Search logic supports task cancellation | One cancellable pipeline: each new text, keyboard Search or Retry is a new load; `flatMapLatest` cancels the running one at once | `SearchCancellationTest` "GIVEN an error WHEN a new query is typed and Search pressed THEN only the new one, at once", "GIVEN a slow retry WHEN Retry again THEN only the last attempt counts" |
| Cache per query for a limited time (5 min) | [`InMemoryCache`](core/architecture/data/src/main/kotlin/com/alvarorevilla/showscout/core/architecture/data/cache/InMemoryCache.kt) (TTL 5 min) under the repository | [`InMemoryCacheTest`](core/architecture/data/src/test/kotlin/com/alvarorevilla/showscout/core/architecture/data/cache/InMemoryCacheTest.kt) "GIVEN a stored value WHEN read exactly at the ttl THEN returns null" |
| Valid cache → no network call | `BaseRepository.cacheFirst` | [`ShowRepositoryImplTest`](feature/shows/data/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/data/repository/ShowRepositoryImplTest.kt) "GIVEN a cached query just before the TTL WHEN searching THEN cached value, no network" |
| Expired cache → network call and cache updated | `cacheFirst` stores every new `Success` | `ShowRepositoryImplTest` "GIVEN a cached query exactly at the TTL WHEN searching THEN fetched again and replaced" |
| Cache in memory | `InMemoryCache`: a map behind a `Mutex`, no disk | `InMemoryCacheTest` "GIVEN many concurrent writers WHEN they finish THEN every value is stored" |
| Domain tests with mocked repositories | Use cases over the `ShowRepository` port | [`SearchShowsUseCaseTest`](feature/shows/domain/src/test/kotlin/com/alvarorevilla/showscout/feature/shows/domain/usecase/SearchShowsUseCaseTest.kt): fakes, plus MockK in "GIVEN a padded valid query WHEN invoked THEN the mocked repository is called once with it trimmed" |
| Data tests of the cache (use and expiry) | `ShowRepositoryImpl` over `InMemoryCache` | `ShowRepositoryImplTest` (hit, expiry, failure not cached, independent keys, detail and index caches) and `InMemoryCacheTest` |
| Presentation tests (optional, valued) | `BaseMviViewModel`, `SearchViewModel`, `DetailViewModel`, Compose screens | [`BaseMviViewModelTest`](core/architecture/presentation/src/test/kotlin/com/alvarorevilla/showscout/core/architecture/presentation/BaseMviViewModelTest.kt), `SearchViewModelTest`, `DetailViewModelTest`, Compose UI tests, screenshot tests, 5 E2E tests on a phone |

## API
[TVMaze](https://www.tvmaze.com/api): public, no API key. Data under CC BY-SA 4.0; TVMaze is credited in the app.

| Use | Request |
|---|---|
| Search | `GET https://api.tvmaze.com/search/shows?q={query}` (at most 10 results, no paging) |
| Start screen (top rated) | `GET https://api.tvmaze.com/shows?page=0`, sorted by rating in the domain |
| Detail | `GET https://api.tvmaze.com/shows/{id}` |

Chosen over other public APIs because it needs no key (the reviewer can run the app as is), answers search with
posters, ratings and genres, and has a detail endpoint by id.

## Cancellation
Each change of the trimmed text (and a keyboard Search or a Retry) becomes a new load in `SearchViewModel`:

```
text changed → Load(query) → flatMapLatest { wait 350 ms if typed → search(query) } → events → reducer → state
```

- **`flatMapLatest` cancels the running search at the keystroke**, not when the debounce ends. The cancellation reaches
  the Retrofit call, so OkHttp closes the request; the old answer never arrives.
- **Strict while waiting:** the previous results go at once (skeleton, or "type at least 2 characters"), so they never
  show under a new text.
- **Results carry their query** and the reducer drops any that is not the field's: a safety net.
- **Cancellation is never swallowed.** `safeCall` maps exceptions to `DataError` values but rethrows
  `CancellationException`, and there is no `runCatching` in suspend code.
- **The debounce only saves requests**: one request per typing pause. Keyboard Search, Retry and the restored query skip
  it.
- Proven at three levels: the ViewModel (virtual time), the data source (MockWebServer holds the answer and the HTTP call
  is cancelled), and E2E on a phone. More in [cancellation](docs/architecture/cancellation.md).

## Cache
- **Where:** in the data layer, under the repository (`ShowSearchCacheDataSource`, `ShowDetailCacheDataSource` and
  `ShowIndexCacheDataSource` for the start screen), all built on `InMemoryCache<K, V>`. Singletons, so they outlive
  screens and ViewModels. Cache policy belongs to data, not to the ViewModel.
- **Key:** the query as normalized once by the use case (trimmed, single spaces), lowercased, so "FROM", " from " and
  "from" share an entry; the detail cache is keyed by id.
- **TTL:** 5 minutes, measured with an injected `TimeSource`. It reads `SystemClock.elapsedRealtimeNanos()`: it keeps
  counting while the phone sleeps and changing the phone's clock cannot expire or extend entries, and tests advance time
  without waiting.
- **Size:** at most 50 entries per cache; when full, the least recently used goes first.
- **Only successes are stored.** A failure is never cached, so the next attempt goes to the network.
- **Thread safety:** a `Mutex` guards the map. The network call runs outside the lock, so one slow query never blocks
  another.
- **Flow:** `cacheFirst` returns a valid entry without touching the network; otherwise it fetches, stores the success and
  returns it. More in [cache](docs/architecture/cache.md).

## Architecture
```
 ┌──────────── :app (composition root: Hilt graph, NavDisplay host) ────────────┐
 │  :feature:shows:presentation   MVI (State / Event / Effect + reducer)        │
 │              │                                                               │
 │              ▼                                                               │
 │  :feature:shows:domain         Show, ShowRepository (interface), use cases   │
 │              ▲                                                               │
 │              │ implements                                                    │
 │  :feature:shows:data           TvMazeApi, DTOs, mappers, caches, repository  │
 └──────────────────────────────────────────────────────────────────────────────┘
        all of them build on :core:* (architecture bases, network, ui, theme)
```

- **Clean Architecture with dependency inversion:** domain is pure Kotlin and defines the port (`ShowRepository`); data
  implements it. Domain knows nothing about Retrofit, Compose or Android.
- **18 Gradle modules** (feature × layer, plus core) so that a forbidden dependency is a compile error, not a code-review
  comment. Oversized for one feature on purpose: it is the base an app grows on, and the rules are enforced by Konsist.
- **One small archetype of base classes** reused by every feature: `Outcome`, `DataError`, `UseCase`, `BaseDataSource`
  (`safeCall`), `BaseRepository` (`cacheFirst`), `InMemoryCache`, `BaseMviViewModel`.
- **MVI with a reducer:** the UI only sends events; every state change goes through one pure `reduce(state, event)`,
  async results included. Three models per show (DTO, domain, UI), so an API change never reaches the UI.
- **Errors are values:** `Outcome<T, DataError>` from data to presentation; each error maps to a message and the recovery
  that works (Retry, automatic retry when back online, or Back).
- **Navigation 3**, with feature-owned entries; the show's id and name travel, so the detail's top bar is filled from the
  first frame while the data loads.

Every decision with its reason and the rejected alternative is in [decisions](docs/architecture/decisions.md); the full
guide starts at [docs/](docs/README.md).

### Also in the app
Top-rated list on the start screen · skeleton until the posters on screen are loaded · retry when the connection returns
· query restored after process death · light and dark theme with a switch that is remembered · English and Spanish
(following the phone) · TalkBack labels and 48 dp touch targets · text up to 200 %.

## Tests
| Kind | What | Where |
|---|---|---|
| Unit | Use cases, repository and caches, data sources (MockWebServer with real TVMaze responses), mappers, ViewModels with virtual time | `src/test` of each module |
| UI | Compose UI tests of every screen state; 24 screenshot tests (Roborazzi), light and dark | `src/test` of `feature/*/presentation`, `core/designsystem` and `core/ui` |
| Architecture | Konsist: layer rules, naming, no `!!`, no string literals outside constants, English/Spanish parity, docs links | [`architecture-tests`](architecture-tests/src/test/kotlin/com/alvarorevilla/showscout/architecture) |
| E2E | The real app against MockWebServer on a phone: search → detail → back, error + Retry, cancellation, theme switch | [`app/src/androidTest`](app/src/androidTest/kotlin/com/alvarorevilla/showscout/e2e) |

338 unit tests (362 runs with the light and dark parameters) and 5 E2E tests, all green; 93.3 % line coverage (Kover). Fakes over mocks, `StandardTestDispatcher` with
virtual time, an injected clock for the cache. More in [testing](docs/conventions/testing.md).

## How to run
Requirements: latest Android Studio and Android SDK 37. Gradle runs on JDK 21 and downloads it if missing.

```
./gradlew installDebug                    # install the app on a connected device or emulator
./gradlew testDebugUnitTest               # unit, UI, screenshot and architecture tests
./gradlew connectedDebugAndroidTest       # E2E on a connected device
./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport
                                          # full check (there is no CI: run before every push)
./gradlew recordRoborazziDebug            # re-record screenshots after an intended visual change
```

## Future improvements
- **Disk cache** (Room) for offline use, with stale-while-revalidate.
- **Request de-duplication:** share one in-flight request between identical concurrent queries (not needed today:
  `flatMapLatest` keeps one search at a time).
- **Cast** in the detail screen, and **pagination** of the start screen.
- **Baseline Profile and R8** to speed up the first frame of each screen.
- **CI** running the full check and the E2E on an emulator.

## How it was built
GitFlow with one issue per task, a spec per issue (`specs/`), tests before code, a review before every pull request and
a check on a physical phone before every merge. Releases `v0.1.0` → `v1.0.0` are tagged on `main`.

## License
MIT, see [LICENSE](LICENSE). Show data from [TVMaze](https://www.tvmaze.com), CC BY-SA 4.0. The Manrope font is under the
SIL Open Font License 1.1 ([core/designsystem/fonts/Manrope-OFL.txt](core/designsystem/fonts/Manrope-OFL.txt)).
