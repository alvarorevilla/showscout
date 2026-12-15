# Module — android library + Compose

## When to use
Used by `:core:designsystem` and `:core:ui`: shared Compose code that is not a feature screen.

- **`:core:designsystem`** holds `ScoutTheme` (Material 3, brand palette and Manrope titles, light/dark) and the `Scout*` wrappers (`ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`, `ScoutAsyncImage`, `ScoutIcons`). It is the only module that uses `material3` and Coil directly. Its test fixtures hold the screenshot capture and the
  `UriHandler` fakes every UI test shares.
  It is a separate module so every feature uses the same theme and it can be previewed in isolation.
- **`:core:ui`** holds reusable composables (empty and error states) and `DataError.toErrorUi()` ([error-ui](../archetype/error-ui.md)). Putting the
  error-to-message mapping here keeps strings out of domain while letting every feature reuse it.
- Choose this type for Compose code shared by several features. Feature screens use
  [android-feature](android-feature.md), which also brings Hilt, ViewModel and navigation.

## Template
Copied from the code: `:core:ui`, then `:core:designsystem` (the only one with test fixtures).
```kotlin
// :core:ui · build.gradle.kts
// Reusable screen states (ScoutEmpty, ScoutError) and DataError -> ErrorUi.
plugins {
    alias(libs.plugins.showscout.android.library.compose)
}

dependencies {
    implementation(projects.core.designsystem)
    api(projects.core.architecture.domain) // DataError in DataError.toErrorUi()
    api(libs.kotlinx.coroutines.core) // Flow in ObserveEffects
    implementation(libs.androidx.lifecycle.runtime.compose) // ObserveEffects: repeatOnLifecycle

    // Shared test helpers of the design system: screenshot capture and UriHandler fakes.
    testImplementation(testFixtures(projects.core.designsystem))
}

// :core:designsystem · build.gradle.kts
// ScoutTheme and Scout* components: the only module that uses Material 3 directly.
plugins {
    alias(libs.plugins.showscout.android.library.compose)
}

android {
    // Test helpers shared by every module's UI tests: screenshot capture and UriHandler fakes.
    testFixtures.enable = true
}

dependencies {
    // api: modules that render UI receive the Compose UI and Material types used by ScoutTheme's
    // API.
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui)
    implementation(libs.coil.compose) // ScoutAsyncImage
    // ScoutAsyncImage collects the painter state with the lifecycle, as every screen does.
    implementation(libs.androidx.lifecycle.runtime.compose)

    testFixturesApi(platform(libs.androidx.compose.bom))
    // ComposeContentTestRule is part of the helpers' API.
    testFixturesApi(libs.androidx.compose.ui.test.junit4)
    testFixturesImplementation(libs.coil.compose) // ScoutPosters in Coil's memory cache
    // ApplicationProvider (androidx.test:core, through ext.junit), to seed the posters early.
    testFixturesImplementation(libs.androidx.test.ext.junit)
    testFixturesImplementation(libs.kotlin.test) // assertTouchTargetIsAtLeast
    testFixturesImplementation(libs.roborazzi)
    testFixturesImplementation(libs.roborazzi.compose)
}
```

## Notes
- No Hilt and no ViewModels here: these modules contain stateless UI and resources only.
- `:core:ui` may depend on `:core:architecture:domain` (for `DataError`) and `:core:designsystem`; it must never
  depend on a feature module.
- `:core:designsystem` must not depend on `:core:ui` (the dependency goes the other way).
- User-facing text lives in `values/` (English only); never hardcode strings in shared composables.
- Rely on strong skipping; add `@Immutable` only when the compiler reports an unstable type.
- Full graph: [dependency-rules](dependency-rules.md).
