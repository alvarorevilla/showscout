# Module — android application

## When to use
Only `:app`, the composition root. It is the one module that sees every other module, so it is where the Hilt
graph is assembled (`@HiltAndroidApp App`), feature implementations are bound to their interfaces, and feature
navigation entries are hosted in a `NavDisplay`.

- Keeping the app module thin (application class, `MainActivity`, nav host) means features can be built and
  tested without it, and adding a feature is a matter of adding its entries here.
- It depends on feature `data` modules only so Hilt can see their `@Module`s; no code in `:app` calls data classes.

## Template
```kotlin
// build.gradle.kts
plugins {
    alias(libs.plugins.showscout.android.application)          // SDK levels, JVM 17, build types
    alias(libs.plugins.showscout.android.application.compose)  // Compose for MainActivity and NavDisplay
    alias(libs.plugins.showscout.hilt)                         // Hilt graph root
}
/** Version of the release being prepared. versionCode is derived so it always grows with it. */
val appVersionName = "0.6.0"

android {
    defaultConfig {
        // versionName follows the release being prepared; versionCode is derived from it so it always grows
        versionName = appVersionName
        versionCode = appVersionName.split(".").map(String::toInt).let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
        // Custom runner that swaps the Application for HiltTestApplication in E2E tests.
        testInstrumentationRunner = "com.alvarorevilla.showscout.HiltTestRunner"
    }
}
dependencies {
    implementation(projects.feature.shows.presentation)  // screens and showsEntries(...)
    implementation(projects.feature.shows.data)          // Hilt modules binding ShowRepository
    implementation(projects.core.designsystem)           // ScoutTheme around the NavDisplay
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)  // one ViewModel store per nav entry
    androidTestImplementation(libs.hilt.android.testing)  // @HiltAndroidTest, @TestInstallIn
    androidTestImplementation(libs.okhttp.mockwebserver)  // replaces the base URL for deterministic E2E
}
```

## Notes
- `ACCESS_NETWORK_STATE` and `INTERNET` come from `:core:network`'s manifest (merged); `:app` does not repeat them.
- `:app` binds `Logger`: `LogcatLogger` in debug, `NoOpLogger` in release ([logger](../archetype/logger.md)).
- No feature logic, ViewModels or screens in `:app`; it only composes what features expose.
- Nothing may depend on `:app`.
- E2E tests live here because only the app has the full graph; `@TestInstallIn` replaces the base URL with a
  `MockWebServer` (see [test-e2e](../tests/test-e2e.md)).
- Full graph: [dependency-rules](dependency-rules.md).

## Theme outside Compose
`MainActivity` only hosts Compose. What Android draws outside Compose (the activity's day/night mode, the system
bars, the window background, the app's night mode for the splash on Android 12+) follows the app's theme through
`WindowTheme` (`:app`, tested by `WindowThemeTest`), with colors from `ScoutSystemColors` (design system). The splash
stays until it is applied, and it is applied again after every configuration change.
