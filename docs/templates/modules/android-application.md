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
android {
    namespace = "com.alvarorevilla.showscout"
    defaultConfig {
        applicationId = "com.alvarorevilla.showscout"
        // versionName follows the release being prepared (first app build: 0.2.0); versionCode increments per release
        versionCode = 1; versionName = "0.2.0"
        // Custom runner that swaps the Application for HiltTestApplication in E2E tests.
        testInstrumentationRunner = "com.alvarorevilla.showscout.HiltTestRunner"
    }
    buildTypes {
        release {
            // R8: removes unused code and resources, obfuscates and optimizes the release build.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Debug signing so the release build can be installed and checked locally (no store upload).
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}
dependencies {
    implementation(projects.feature.shows.presentation)  // screens and showsEntries(...)
    implementation(projects.feature.shows.data)          // Hilt modules binding ShowRepository
    implementation(projects.core.designsystem)           // ScoutTheme around the NavDisplay
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)  // one ViewModel store per nav entry
    androidTestImplementation(projects.core.testing)
    androidTestImplementation(libs.hilt.android.testing)  // @HiltAndroidTest, @TestInstallIn
    androidTestImplementation(libs.okhttp.mockwebserver)  // replaces the base URL for deterministic E2E
}
```

## Notes
- **R8 in release.** Retrofit, OkHttp and kotlinx.serialization ship their own consumer rules, so `proguard-rules.pro` only needs rules for our `@Serializable` DTOs if R8 reports them. Check with `./gradlew assembleRelease` and a manual run of the release build before each release.
- No feature logic, ViewModels or screens in `:app`; it only composes what features expose.
- Nothing may depend on `:app`.
- E2E tests live here because only the app has the full graph; `@TestInstallIn` replaces the base URL with a
  `MockWebServer` (see [test-e2e](../tests/test-e2e.md)).
- Full graph: [dependency-rules](dependency-rules.md).
