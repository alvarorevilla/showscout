# Module — android library + Compose

## When to use
Used by `:core:designsystem` and `:core:ui`: shared Compose code that is not a feature screen.

- **`:core:designsystem`** holds `ScoutTheme` (Material 3, dynamic color with a fallback palette, light/dark) and the `Scout*` wrappers (`ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutIcons`). It is the only module that uses `material3` and Coil directly.
  It is a separate module so every feature uses the same theme and it can be previewed in isolation.
- **`:core:ui`** holds reusable composables (state views, skeleton rows) and `DataError.toErrorUi()` ([error-ui](../archetype/error-ui.md)). Putting the
  error-to-message mapping here keeps strings out of domain while letting every feature reuse it.
- Choose this type for Compose code shared by several features. Feature screens use
  [android-feature](android-feature.md), which also brings Hilt, ViewModel and navigation.

## Template
```kotlin
// build.gradle.kts
plugins {
    // Android library + Compose compiler, Compose BOM and tooling, configured once in build-logic.
    alias(libs.plugins.showscout.android.library.compose)
}
android {
    namespace = "com.alvarorevilla.showscout.core.<designsystem|ui>"
}
dependencies {
    // ui: projects.core.designsystem, projects.core.architecture.domain (DataError → message), lifecycle-runtime-compose
    // designsystem: no project dependencies (bottom of the UI stack); libs.coil.compose + libs.coil.network.okhttp for ScoutAsyncImage
}
```

## Notes
- No Hilt and no ViewModels here: these modules contain stateless UI and resources only.
- `:core:ui` may depend on `:core:architecture:domain` (for `DataError`) and `:core:designsystem`; it must never
  depend on a feature module.
- `:core:designsystem` must not depend on `:core:ui` (the dependency goes the other way).
- User-facing text lives in `values/` and `values-es/`; never hardcode strings in shared composables.
- Rely on strong skipping; add `@Immutable` only when the compiler reports an unstable type.
- Full graph: [dependency-rules](dependency-rules.md).
