# settings.gradle.kts & convention plugins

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

Convention plugins (in `build-logic`, prefix `showscout.*`), applied one line per module:
`showscout.jvm.library`, `showscout.android.library`, `showscout.android.library.compose`,
`showscout.android.feature`, `showscout.android.application`, `showscout.android.application.compose`, `showscout.hilt`.

Set centrally by the plugins: `compileSdk = 36`, `minSdk = 26`, `targetSdk = 36`, JVM target 17. All versions in `gradle/libs.versions.toml`.
