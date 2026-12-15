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
- They are pure Kotlin/JVM modules (#82): they only hold fakes, fixtures and coroutine rules, and the feature
  testing modules depend on a JVM domain. A JVM jar is also usable from instrumented tests
  (`androidTestImplementation`). A fake that needs Android classes stays in the `src/test` of its Android module.
- Fakes that are private to one module (e.g. `FakeShowRemoteDataSource`) stay in that module's `src/test`.

## Template
```kotlin
// build.gradle.kts
plugins { alias(libs.plugins.showscout.jvm.library) }
dependencies {
    // `api` on purpose: a test that adds this module gets the whole test stack in one line.
    api(projects.core.common)  // NetworkMonitor and Logger, implemented by the fakes
    api(libs.junit); api(libs.kotlin.test); api(libs.kotlinx.coroutines.test); api(libs.turbine); api(libs.mockk)
    // feature testing: api(projects.feature.shows.domain)  // the fakes implement domain interfaces
    //   plus only what the fakes use (e.g. implementation(libs.kotlinx.coroutines.core), and
    //   implementation(projects.core.testing) for recordingCancellation); its consumers add
    //   testImplementation(projects.core.testing) themselves for the test stack
}
```

## Notes
- Consume these modules only with `testImplementation` / `androidTestImplementation`; never from `main`, or test
  code would ship in the APK.
- A feature testing module depends on the feature `domain`, because fakes implement domain interfaces, and on
  `:core:testing` when a fake uses its helpers; it never depends on `data` or `presentation`.
- Prefer fakes over mocks for stateful collaborators; MockK is available for interaction checks.
- See [fake](../tests/fake.md) and [testing conventions](../../conventions/testing.md).
