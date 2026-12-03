# Module — testing

## When to use
Used by `:core:testing` (generic helpers: `MainDispatcherRule`, `TestAppDispatchers`, fakes of core contracts (time uses `kotlin.time.TestTimeSource` directly)) and `:feature:shows:testing`
(feature fakes: `FakeShowRepository`, `Show` fixtures).

- Test helpers are shared by several modules; copying them into each `src/test` would let them drift apart.
  A dedicated module gives one implementation of each fake and fixture.
- Generic helpers and feature fakes are split so `core` never depends on a feature, even in tests.
- They are Android libraries so the same helpers can be used from both unit tests and instrumented tests
  (`androidTestImplementation`).
- Fakes that are private to one module (e.g. `FakeShowRemoteDataSource`) stay in that module's `src/test`.

## Template
```kotlin
// build.gradle.kts
plugins { alias(libs.plugins.showscout.android.library) }
dependencies {
    // `api` on purpose: a test that adds this module gets the whole test stack in one line.
    api(projects.core.common)  // NetworkMonitor and Logger, implemented by the fakes
    api(libs.junit); api(libs.kotlin.test); api(libs.kotlinx.coroutines.test); api(libs.turbine); api(libs.mockk)
    // feature testing: implementation(projects.feature.shows.domain)  // fakes implement domain interfaces
}
```

## Notes
- Consume these modules only with `testImplementation` / `androidTestImplementation`; never from `main`, or test
  code would ship in the APK.
- A feature testing module depends on the feature `domain` only, because fakes implement domain interfaces; it
  never depends on `data` or `presentation`.
- Prefer fakes over mocks for stateful collaborators; MockK is available for interaction checks.
- See [fake](../tests/fake.md) and [testing conventions](../../conventions/testing.md).
