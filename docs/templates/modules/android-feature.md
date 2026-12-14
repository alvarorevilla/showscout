# Module — android feature

## When to use
Used by `:feature:shows:presentation` and `:feature:settings:presentation`: the module that owns a feature's screens, ViewModels and Navigation 3
entries.

- A presentation module always needs the same set: Android library, Compose, Hilt (for `@HiltViewModel` and
  assisted injection), `hiltViewModel()`, lifecycle/ViewModel and `SavedStateHandle`. The `showscout.android.feature`
  convention plugin applies all of it in one line, so every feature presentation module is configured identically;
  Navigation 3 is added only by the modules that own navigation entries.
- It is a library, not an application: the feature exposes `showsEntries(...)` and `:app` hosts them, so features
  stay independent of each other and of the app shell.

## Template
```kotlin
// build.gradle.kts
plugins {
    // Library + compose + hilt + hiltViewModel/lifecycle/SavedStateHandle, configured in build-logic.
    // Navigation 3 is declared below by the modules that use it.
    alias(libs.plugins.showscout.android.feature)
}
dependencies {
    implementation(projects.feature.shows.domain)            // use cases and Show; never the data module
    implementation(projects.core.architecture.presentation)  // BaseMviViewModel
    implementation(projects.core.architecture.domain)        // Outcome, DataError
    implementation(projects.core.ui)                         // ScoutError/ScoutEmpty, DataError -> ErrorUi
    implementation(projects.core.common)                     // NetworkMonitor for automatic retry
    implementation(projects.core.designsystem)               // ScoutTheme for screens and previews
    implementation(libs.androidx.navigation3.runtime)        // NavKey, NavBackStack, entry DSL
    // No material3 or Coil imports here: posters use ScoutAsyncImage from :core:designsystem
    testImplementation(projects.core.testing)                // MainDispatcherRule
    testImplementation(projects.feature.shows.testing)       // FakeShowRepository, Show fixtures
}
```

## Notes
- Never depend on the feature's `data` module: presentation talks to domain interfaces, and `:app` wires the
  implementation through Hilt. This keeps DTOs and Retrofit out of the UI.
- Never depend on another feature's module; cross-feature navigation goes through `NavKey`s hosted by `:app`.
- Testing modules are added with `testImplementation` only.
- Full graph: [dependency-rules](dependency-rules.md).
