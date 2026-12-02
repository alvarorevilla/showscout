# Conventions — testing

- **TDD:** tests are written first (`test(...)` commit before `feat(...)`).
- **Stack:** JUnit 4, MockK, kotlinx-coroutines-test, Turbine. `MainDispatcherRule(StandardTestDispatcher())`.
- **Fakes over mocks** for stateful collaborators; MockK only to verify interactions.
- **Where fakes live:** generic helpers in `:core:testing`; `FakeShowRepository` and `Show` fixtures in `:feature:shows:testing`; `FakeShowRemoteDataSource` in the data module's `src/test`.
- **Clock:** `TestTimeSource` for TTL tests (no real waits).
- **Names:** `` `GIVEN … WHEN … THEN …` ``; assertions over `Outcome`.
- **E2E:** instrumented on an emulator; `@HiltAndroidTest` + `@TestInstallIn` replaces the base URL with a `MockWebServer`; flow search → list → detail.
- **Coverage (Kover):** domain and data near 100%, overall ~80%.

```
./gradlew testDebugUnitTest koverHtmlReport
./gradlew connectedDebugAndroidTest   # E2E, needs an emulator
```

Templates: [docs/templates/tests](../templates/tests).
