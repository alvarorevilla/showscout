# ShowScout

Android app to search TV shows and view their details, built with Jetpack Compose over the public [TVMaze API](https://www.tvmaze.com/api).

A small, focused app whose goal is to show clean architecture, correct concurrency and cancellation, an in-memory cache with expiry, and a solid test suite.

## Screenshots
<!-- Added in v1.0.0 (#16): search, detail and error states in light and dark, taken from the Roborazzi screenshot-test references, so the README always shows the verified UI. -->
_Coming with the v1.0.0 release._

## Features
- **Search** with a text field; results in a list (poster, name, year · genres, rating).
- **Cancellation**: a new query cancels the ongoing request; results from a previous search are never shown.
- **Detail** with poster and full information (genres, dates, status, rating, network, language, runtime, schedule, summary, links).
- **Cache**: search results and show details are cached in memory for 5 minutes; a valid entry is returned without network.
- Retry on error, skeleton loading, light/dark theme in the ShowScout brand (amber on graphite), English and Spanish (following the phone),
  and a light/dark switch on the main screen that is remembered.

## Tech stack
Jetpack Compose · Material 3 · multi-module (feature × layer + core) · MVI with reducer · Navigation 3 · Hilt · Kotlin Coroutines & Flow · Retrofit 3 + kotlinx.serialization · Coil · JUnit 4, MockK, Turbine, Compose UI Test, MockWebServer · Roborazzi screenshot tests · Spotless/ktlint, detekt, Kover · Konsist architecture tests.

## API
[TVMaze](https://www.tvmaze.com/api) — public, no API key.
- Search: `GET https://api.tvmaze.com/search/shows?q={query}`
- Start screen (top rated): `GET https://api.tvmaze.com/shows?page=0`
- Detail: `GET https://api.tvmaze.com/shows/{id}`
- Data licensed CC BY-SA; TVMaze is credited in the app.

## Architecture
Clean Architecture with dependency inversion: domain depends on no other layer. See [docs/](docs/README.md): [architecture](docs/architecture/overview.md), [layers](docs/layers), [conventions](docs/conventions) and [templates](docs/templates/README.md).

## How to run
Requirements: latest Android Studio and Android SDK 37. Gradle runs on JDK 21 and downloads it automatically if missing.

    ./gradlew installDebug                                   # install the app
    ./gradlew testDebugUnitTest                              # unit tests
    ./gradlew connectedDebugAndroidTest                      # E2E (connected phone)
    ./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport
                                                             # full pre-push check
    ./gradlew recordRoborazziDebug                           # re-record screenshot tests

## Future improvements
Cast in the detail screen · accessibility checks in UI tests · disk cache (offline) · request de-duplication for identical concurrent queries.

## License
MIT — see [LICENSE](LICENSE). The Manrope font is under the SIL Open Font License 1.1
([core/designsystem/fonts/Manrope-OFL.txt](core/designsystem/fonts/Manrope-OFL.txt)).
