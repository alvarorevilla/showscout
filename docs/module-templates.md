# Module templates

The canonical `build.gradle.kts` for each module type, so every module of the same type is configured identically. Build logic lives in convention plugins (prefix `showscout.*`) under `build-logic`; all versions come from `gradle/libs.versions.toml`.

> One template per module type. A new module = copy the matching template, set the `namespace`, declare dependencies.

---

## `settings.gradle.kts`
```kotlin
pluginManagement { includeBuild("build-logic"); repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "showscout"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":core:common", ":core:network", ":core:designsystem", ":core:ui", ":core:testing")
include(":feature:shows:domain", ":feature:shows:data", ":feature:shows:presentation")
```

## Convention plugins (`build-logic`)
Registered ids, applied with one line per module:
`showscout.jvm.library`, `showscout.android.library`, `showscout.android.library.compose`, `showscout.android.feature`, `showscout.android.application`, `showscout.android.application.compose`, `showscout.hilt`.

SDK/JVM set centrally: `compileSdk = 36`, `minSdk = 26`, `targetSdk = 36`, JVM target 17.

---

## Pure Kotlin/JVM module — `:core:common`
```kotlin
plugins { alias(libs.plugins.showscout.jvm.library) }
dependencies {
    implementation(libs.kotlinx.coroutines.core)
}
```

## Android library — `:core:network`, `:feature:shows:domain`, `:feature:shows:data`
```kotlin
plugins {
    alias(libs.plugins.showscout.android.library)
    alias(libs.plugins.showscout.hilt)              // if the module provides/consumes DI
    alias(libs.plugins.kotlin.serialization)        // data / network only
}
android { namespace = "com.alvarorevilla.showscout.<module.path>" }
dependencies {
    implementation(projects.core.common)            // adjust per module
    // domain: coroutines-core, javax.inject
    // data: projects.feature.shows.domain, core.network, retrofit, serialization; test: okhttp-mockwebserver
    // network: retrofit, okhttp, logging, serialization-json
    testImplementation(projects.core.testing)
}
```

## Android library + Compose — `:core:designsystem`, `:core:ui`
```kotlin
plugins { alias(libs.plugins.showscout.android.library.compose) }
android { namespace = "com.alvarorevilla.showscout.core.<designsystem|ui>" }
dependencies {
    // designsystem: material-icons
    // ui: projects.core.designsystem, lifecycle-runtime-compose
}
```

## Android feature — `:feature:shows:presentation`
The feature plugin applies library + compose + hilt and adds lifecycle/viewmodel/navigation deps.
```kotlin
plugins { alias(libs.plugins.showscout.android.feature) }
android { namespace = "com.alvarorevilla.showscout.feature.shows.presentation" }
dependencies {
    implementation(projects.feature.shows.domain)
    implementation(projects.core.ui)
    implementation(projects.core.designsystem)
    implementation(projects.core.common)
    testImplementation(projects.core.testing)
}
```

## Android application — `:app`
```kotlin
plugins {
    alias(libs.plugins.showscout.android.application)
    alias(libs.plugins.showscout.android.application.compose)
    alias(libs.plugins.showscout.hilt)
}
android {
    namespace = "com.alvarorevilla.showscout"
    defaultConfig {
        applicationId = "com.alvarorevilla.showscout"
        versionCode = 1; versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}
dependencies {
    implementation(projects.feature.shows.presentation)
    implementation(projects.feature.shows.data)
    implementation(projects.feature.shows.domain)
    implementation(projects.core.network)
    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(projects.core.common)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.hilt.navigation.compose)
    androidTestImplementation(projects.core.testing)
}
```

---

## Module directory layout
```
feature/shows/
  domain/        src/main/kotlin/com/alvarorevilla/showscout/feature/shows/domain/{model,repository,usecase,error}
  data/          .../data/{remote/{dto,mapper},cache,repository,di}
  presentation/  .../presentation/{search,detail}
core/
  common/        .../core/common/{result,dispatchers}
  network/       .../core/network/di
  designsystem/  .../core/designsystem/theme
  ui/            .../core/ui/components
  testing/       .../core/testing/{rules,fakes,fixtures}
app/             .../showscout/{App,MainActivity,navigation}
```

## Dependency rules (enforced by review, optionally by a lint/arch test)
- `domain` depends on nothing but `core:common` (+ DI annotations).
- `data` depends on `domain`, `core:network`, `core:common`.
- `presentation` depends on `domain`, `core:ui`, `core:designsystem`, `core:common`.
- `:app` may depend on everything (composition root).
- No feature depends on another feature.
