# Module — testing

## When to use
Used by:
- `:core:testing`: generic helpers (`MainDispatcherRule`, `TestAppDispatchers`, `recordingCancellation`, fakes of
  core contracts); time uses `kotlin.time.TestTimeSource` directly.
- `:feature:shows:testing`: feature fakes (`FakeShowRepository`, `Show` fixtures).
- `:feature:settings:testing`: `FakeSettingsRepository`.

- Test helpers are shared by several modules; copying them into each `src/test` would let them drift apart.
  A dedicated module gives one implementation of each fake and fixture.
- Generic helpers and feature fakes are split so `core` never depends on a feature, even in tests.
- They are pure Kotlin/JVM modules: they only hold fakes, fixtures and coroutine rules, and the feature
  testing modules depend on a JVM domain. A JVM jar is also usable from instrumented tests
  (`androidTestImplementation`). A fake that needs Android classes stays in the `src/test` of its Android module.
- Fakes that are private to one module (e.g. `FakeShowRemoteDataSource`) stay in that module's `src/test`.

## Template
Copied from the code: `:core:testing`, then `:feature:shows:testing`.
```kotlin
// :core:testing · build.gradle.kts
// Shared test utilities (rules, test dispatchers, fakes of core contracts).
// Consumed only from test source sets: testImplementation(projects.core.testing).
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    // `api` on purpose: a test that adds this module gets the whole test stack in one line.
    api(projects.core.common)
    api(libs.junit)
    api(libs.kotlin.test)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
    api(libs.mockk)
}

// :feature:shows:testing · build.gradle.kts
// Shows test doubles shared by domain and presentation tests (FakeShowRepository, fixtures).
// Consumed only from test source sets.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    api(projects.feature.shows.domain) // the fakes implement and return domain types
    implementation(projects.core.testing) // recordingCancellation, to count cancellations
    implementation(libs.kotlinx.coroutines.core) // delay in the fakes
}
```

## Notes
- Consume these modules only with `testImplementation` / `androidTestImplementation`; never from `main`, or test
  code would ship in the APK.
- A feature testing module depends on the feature `domain`, because fakes implement domain interfaces, and on
  `:core:testing` when a fake uses its helpers; it never depends on `data` or `presentation`.
- Prefer fakes over mocks for stateful collaborators; MockK is available for interaction checks.
- See [fake](../tests/fake.md) and [testing conventions](../../conventions/testing.md).
