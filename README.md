<h1 align="center">ShowScout</h1>

<p align="center">Search TV shows and open their details: an Android app in Jetpack Compose over the public TVMaze API.</p>

<p align="center">
  <img src="docs/images/showscout-demo.gif" height="520"
       alt="Cold start, highly rated list, searching &quot;dark&quot;, opening the show Dark and going back">
  <img src="feature/shows/presentation/src/test/screenshots/search_success_light.png" height="520" alt="Results, light">
  <img src="feature/shows/presentation/src/test/screenshots/detail_full_dark.png" height="520" alt="Detail, dark">
</p>
<p align="center"><a href="docs/screenshots.md">Every screen in light and dark</a></p>

## API
[TVMaze](https://www.tvmaze.com/api), public and without an API key, so the app runs as is. Data under CC BY-SA 4.0.

| Use | Endpoint |
|---|---|
| Search (at most 10 results) | `GET https://api.tvmaze.com/search/shows?q={query}` |
| Start screen, ranked by rating | `GET https://api.tvmaze.com/shows?page=0` |
| Detail | `GET https://api.tvmaze.com/shows/{id}` |

## How to run
Open the project in Android Studio and run it (Gradle downloads JDK 21 if missing), or install a debug build from
the [latest release](https://github.com/alvarorevilla/showscout/releases/latest).

```sh
# Install on a connected device or emulator
./gradlew installDebug

# Unit tests
./gradlew testDebugUnitTest

# End-to-end tests on a connected device
./gradlew connectedDebugAndroidTest
```

## Where to start reading
The brief lives in six files; everything else supports them or is one of the extras listed at the end.

| Brief | File |
|---|---|
| Search screen | [`SearchViewModel`](feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchViewModel.kt) |
| Debounce and cancellation | [`SearchLoadPlanner`](feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/search/SearchLoadPlanner.kt), [`LatestAttemptRunner`](core/architecture/presentation/src/main/kotlin/com/alvarorevilla/showscout/core/architecture/presentation/mvi/LatestAttemptRunner.kt) |
| Detail | [`DetailViewModel`](feature/shows/presentation/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/presentation/detail/DetailViewModel.kt) |
| Cache | [`ShowRepositoryImpl`](feature/shows/data/src/main/kotlin/com/alvarorevilla/showscout/feature/shows/data/repository/ShowRepositoryImpl.kt), [`InMemoryCache`](core/architecture/data/src/main/kotlin/com/alvarorevilla/showscout/core/architecture/data/cache/InMemoryCache.kt) |

## Decisions

### Cancellation
- `LatestAttemptRunner.replace()` cancels the running load in the call, the HTTP request included; `flatMapLatest`
  starts the next one.
- Typed text of 2+ characters waits for the 350 ms debounce; keyboard Search and Retry run at once (Search is
  ignored once its search has started; after an error it acts as Retry).
- Each result belongs to a query (the highly rated list to the blank one) and the reducer drops any other; the screen
  draws only the content of the field's text, so a stale result never shows, not even for a frame.

More in [cancellation](docs/architecture/cancellation.md), which follows one search step by step and names the extras
beyond the brief (automatic retry, image preload, highly rated list).

### Cache
- In memory, one entry per normalized query, case ignored.
- Valid for 5 minutes on `SystemClock.elapsedRealtimeNanos`: time asleep counts, changes to the device clock do not.
- While valid, no network call. Once expired, the next request for that query fetches again and the screen updates.
- Only successes are stored, at most 50 entries (least recently used out). The detail and the start list have
  their own caches, with the same rules; an empty start list is not stored.

More in [cache](docs/architecture/cache.md).

### Architecture
- One Gradle module per layer and feature, so the compiler enforces `presentation → domain ← data`; the base
  classes are the pieces every screen shares.
- The domain is pure Kotlin/JVM and defines the repository port; errors are values (`Outcome<T, DataError>`).
- MVI with one pure reducer, Compose for the UI, Hilt for injection; Konsist tests enforce the rules.

More in the [overview](docs/architecture/overview.md) and the [decisions](docs/architecture/decisions.md), each with
its reason and rejected alternative.

## Tests
Use cases with mocked repositories (MockK), each call verified; the cache with an injected clock, ViewModels in
virtual time, plus Compose UI, screenshot, architecture and end-to-end tests. `koverVerify` requires 80 % line
coverage of the logic. Each requirement and the test that proves it: [requirements](docs/requirements.md).

## Beyond the statement
- Highly rated shows on the start screen, and accessibility (TalkBack, 48 dp targets, 200 % text). All of them in
  [extras](docs/screenshots.md#beyond-the-statement).

## License
MIT, see [LICENSE](LICENSE). Data from [TVMaze](https://www.tvmaze.com), CC BY-SA 4.0. Manrope font under the
SIL Open Font License 1.1 ([core/designsystem/fonts/Manrope-OFL.txt](core/designsystem/fonts/Manrope-OFL.txt)).
Posters belong to their owners and are not covered by the MIT license.
