# Module — android library

## When to use
Used by `:core:architecture:data`, `:core:architecture:presentation`, `:core:network` and the feature `data`
modules: modules without Compose UI that either need Android/AndroidX artifacts or host Hilt modules.

- **Data modules (`:core:architecture:data`, `:feature:shows:data`, `:core:network`)** declare Hilt `@Module`s
  (dispatchers, clock, OkHttp/Retrofit, repository bindings). Hilt's code generation for Android components runs
  in Android modules, so these are Android libraries with the `hilt` convention plugin.
- **`:core:architecture:presentation`** extends AndroidX `ViewModel` (`viewModelScope`), which is an Android
  artifact.
- Feature `domain` modules are not Android libraries: they use [jvm-library](jvm-library.md) (#82), so the
  compiler rejects Android APIs there.
- If the module needs Compose, use [android-library-compose](android-library-compose.md) or, for a feature
  presentation module, [android-feature](android-feature.md).

## Template
```kotlin
// build.gradle.kts
plugins {
    // compileSdk 37, minSdk 26, JVM 17, lint/format/coverage: all from the convention plugin.
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)          // if it declares Hilt modules
    alias(libs.plugins.kotlin.serialization)    // data / network only (DTOs, Json converter)
}
dependencies {
    // feature data:    feature domain, :core:architecture:data, :core:network, :core:common, retrofit, serialization
    // arch data:       :core:architecture:domain, :core:common, retrofit (HttpException)
    // arch presentation: :core:architecture:domain, lifecycle-viewmodel
    testImplementation(projects.core.testing)   // shared rules and clock helpers, test source set only
}
```

## Notes
- Apply the `hilt` plugin only where a Hilt `@Module` is declared; it adds annotation processing and slows the
  build otherwise.
- `:core:architecture:data` depends on Retrofit only for `HttpException` in `BaseDataSource`; it does not create
  Retrofit instances (that is `:core:network`).
- DTOs and `@Serializable` stay in data modules; they never appear in domain or presentation.
- Use `implementation`, not `api`, for project dependencies so transitive layers do not leak to consumers.
- Full graph: [dependency-rules](dependency-rules.md).
