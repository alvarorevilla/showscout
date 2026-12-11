# ShowScout

Search TV shows and open their details: an Android app in Jetpack Compose over the public TVMaze API.

<p align="center">
  <img src="docs/images/showscout-demo.gif" width="300"
       alt="Cold start, top-rated list, searching &quot;dark&quot;, opening the show Dark and going back">
</p>

## API
[TVMaze](https://www.tvmaze.com/api): public, no API key, so the app runs as is (data under CC BY-SA 4.0, credited).
- Search: `GET https://api.tvmaze.com/search/shows?q={query}` (at most 10 results, no paging).
- Start screen: `GET https://api.tvmaze.com/shows?page=0`, ranked by rating in the domain.
- Detail: `GET https://api.tvmaze.com/shows/{id}`.

## How to run
Android Studio 2026.2 or newer (checked with 2026.2.3; AGP 9.5), Android SDK Platform 37.2, JDK 21 (Gradle fetches it).
```
./gradlew installDebug                    # install on a connected device or emulator
./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify  # before every push (no CI)
./gradlew connectedDebugAndroidTest       # E2E on a connected device
```

## Decisions
### Cancellation
- **One pipeline.** Each change of the *normalized* text (trimmed, single spaces), a keyboard Search or a Retry
  replaces the load; `flatMapLatest` cancels the running one at once, its HTTP call included.
- **Only typing waits** the 350 ms debounce, as the load's first step; Search and Retry run at once.
- **Results carry their query**, and the reducer drops any that is not the field's: a stale result never shows.
- `CancellationException` is never swallowed. More in [cancellation](docs/architecture/cancellation.md).

### Cache
- **In memory, per normalized query** (case ignored); TTL 5 minutes on `SystemClock.elapsedRealtimeNanos`, so it
  counts while the phone sleeps and a clock change cannot expire or extend an entry.
- **Valid → no network.** Expired → the next request for that query fetches again, and the screen updates.
- **Only successes are stored**, so a failure is retried next time; at most 50 entries, least recently used out.
- The detail and the start list have their own caches. More in [cache](docs/architecture/cache.md).

### Architecture
- **Data, Domain and Presentation** are Gradle modules per feature, `presentation → domain ← data`; the domain is pure
  Kotlin/JVM and defines the repository port that data implements. Errors are values (`Outcome<T, DataError>`).
- **MVI with one pure reducer:** `reduce(state, result)` makes every state change, async ones included.
- **Compose** for the UI, **Hilt** for injection; **Konsist tests** enforce the layer rules, naming and base classes.
- More in [overview](docs/architecture/overview.md) and [decisions](docs/architecture/decisions.md) (each choice with its
  reason and rejected alternative); the full guide starts at [docs/](docs/README.md).

## Tests
Use cases with mocked repositories (MockK); repository and caches with an injected clock (hit, expiry, failures not
stored); ViewModels in virtual time; Compose UI, screenshot, Konsist and E2E tests. `koverVerify` gates 80 % line
coverage of the logic. Every requirement with the test that proves it: [requirements](docs/requirements.md).

## Screenshots
Every screen in light and dark, from the screenshot tests: [screenshots](docs/screenshots.md).
<img src="feature/shows/presentation/src/test/screenshots/search_success_light.png" width="240" alt="Results, light">
<img src="feature/shows/presentation/src/test/screenshots/detail_full_dark.png" width="240" alt="Detail, dark">

## Beyond the statement
- **English only:** TVMaze has no Spanish, so a Spanish interface read half translated. If the API served Spanish, the
  app would ship both languages with a language selector.
- **Top-rated shows** on the start screen; a **light/dark switch** that is remembered.
- **Accessibility:** TalkBack labels, 48 dp targets, 200 % text. [All extras](docs/screenshots.md#beyond-the-statement).

## Future improvements
- **Disk cache** (Room) for offline use, with stale-while-revalidate; **de-duplication** of identical concurrent queries.
- **Cast** in the detail, **pagination** of the start screen, and **CI** running the full check and the E2E.

## License
MIT, see [LICENSE](LICENSE). Show data from [TVMaze](https://www.tvmaze.com), CC BY-SA 4.0. Manrope font under the SIL
Open Font License 1.1 ([core/designsystem/fonts/Manrope-OFL.txt](core/designsystem/fonts/Manrope-OFL.txt)).
