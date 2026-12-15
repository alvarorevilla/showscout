# Module — android library

## When to use
Used by `:core:architecture:data`, `:core:architecture:presentation`, `:core:network` and the feature `data`
modules (`:feature:shows:data`, `:feature:settings:data`): modules without Compose UI that either need Android/AndroidX artifacts or host Hilt modules.

- **Data modules (`:core:architecture:data`, `:core:network`, the feature `data` modules)** declare Hilt `@Module`s
  (dispatchers, clock, OkHttp/Retrofit, repository and DataStore bindings). Hilt's code generation for Android components runs
  in Android modules, so these are Android libraries with the `hilt` convention plugin.
- **`:core:architecture:presentation`** extends AndroidX `ViewModel` (`viewModelScope`), which is an Android
  artifact. It declares no Hilt module, so it does not apply the `hilt` plugin.
- Feature `domain` modules are not Android libraries: they use [jvm-library](jvm-library.md), so the
  compiler rejects Android APIs there.
- If the module needs Compose, use [android-library-compose](android-library-compose.md) or, for a feature
  presentation module, [android-feature](android-feature.md).

## Template
Copied from the code: a feature data module, then `:core:architecture:presentation` (no Hilt, no serialization).
```kotlin
// :feature:shows:data · build.gradle.kts
// Shows data: TVMaze API, DTOs, mappers, caches and ShowRepositoryImpl (adapter), with its own
// Hilt module.
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)
    alias(libs.plugins.kotlin.serialization) // @Serializable DTOs
}

dependencies {
    implementation(projects.feature.shows.domain)
    implementation(projects.core.architecture.data)
    implementation(projects.core.network)
    implementation(projects.core.common)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.core.ktx) // HtmlCompat (androidx.core) for the summary

    testImplementation(projects.core.testing)
    testImplementation(projects.feature.shows.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.retrofit.converter.kotlinx.serialization)
    testImplementation(libs.robolectric) // HtmlCompat runs on Android classes
    testImplementation(libs.androidx.test.ext.junit)
}

// :core:architecture:presentation · build.gradle.kts
// Presentation archetype: BaseMviViewModel, delayed loading, the ImagePreloader port and the
// retry of connectivity errors.
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    api(libs.androidx.lifecycle.viewmodel) // ViewModel and viewModelScope in the base class API
    api(projects.core.architecture.domain) // Outcome and DataError in loadWithSkeleton, the retry
    api(projects.core.common) // NetworkMonitor in retryConnectivityErrors

    testImplementation(projects.core.testing)
}
```

## Notes
- Apply the `hilt` plugin only where a Hilt `@Module` is declared; it adds annotation processing and slows the
  build otherwise.
- `:core:architecture:data` depends on Retrofit only for `HttpException` in `BaseDataSource`; it does not create
  Retrofit instances (that is `:core:network`).
- DTOs and `@Serializable` stay in data modules; they never appear in domain or presentation.
- Use `implementation` by default; `api` only for a dependency whose types appear in the module's public API (the
  base classes' constructors, for example), with a comment saying which.
- Full graph: [dependency-rules](dependency-rules.md).
