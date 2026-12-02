# Module template — android library + Compose

Used by `:core:designsystem`, `:core:ui`.

```kotlin
plugins { alias(libs.plugins.showscout.android.library.compose) }
android { namespace = "com.alvarorevilla.showscout.core.<designsystem|ui>" }
dependencies {
    // designsystem: material-icons
    // ui: projects.core.designsystem, lifecycle-runtime-compose
}
```
