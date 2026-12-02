# Module — android library + Compose

Used by `:core:designsystem`, `:core:ui`.

```kotlin
plugins { alias(libs.plugins.showscout.android.library.compose) }
android { namespace = "com.alvarorevilla.showscout.core.<designsystem|ui>" }
dependencies {
    // ui: projects.core.designsystem, projects.core.architecture.domain (DataError → message), lifecycle-runtime-compose
}
```
