# ShowScout

Android app to search TV shows and view their details, built with Jetpack Compose over the public [TVMaze API](https://www.tvmaze.com/api).

It is a small, focused app whose goal is to demonstrate clean architecture, correct concurrency and cancellation, an in-memory cache with expiry, and a solid test suite.

## Features
- **Search screen**: a text field that queries TV shows and shows the results in a list.
- **Cancellation**: typing a new query cancels the ongoing request; results from a previous search are never shown.
- **Detail screen**: tapping a result opens a detail with the poster image and several fields (genres, premiere, rating, network, status, summary…).
- **In-memory cache**: results are cached per query for a limited time (TTL). A valid cached result is returned without hitting the network; an expired one is refetched.

## Tech stack
- Jetpack Compose, Material 3
- Multi-module architecture (feature + core modules)
- Navigation 3
- Hilt (dependency injection)
- Kotlin Coroutines & Flow (UDF with `StateFlow`)
- Retrofit 3 + kotlinx.serialization
- Coil (image loading)
- JUnit 4, MockK, Turbine, Compose UI Test

## API
[TVMaze](https://www.tvmaze.com/api) — public, no API key required.
- Search: `GET https://api.tvmaze.com/search/shows?q={query}`
- Detail: `GET https://api.tvmaze.com/shows/{id}`
- Data licensed CC BY-SA; TVMaze is credited in the app.

## Architecture
See [docs/](docs/README.md): [architecture/](docs/architecture/overview.md), [layers/](docs/layers/domain.md) and [templates/](docs/templates/README.md).

## How to run
Requirements: Android Studio (latest), JDK 17, Android SDK 36.

    ./gradlew installDebug      # install the app
    ./gradlew testDebugUnitTest # unit tests
    ./gradlew connectedCheck    # UI / E2E tests (needs a device/emulator)

## License
MIT — see [LICENSE](LICENSE).
