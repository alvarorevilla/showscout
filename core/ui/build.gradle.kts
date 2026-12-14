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
