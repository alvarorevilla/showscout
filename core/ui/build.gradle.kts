// Reusable screen states (ScoutEmpty, ScoutError) and DataError -> ErrorUi.
plugins {
    alias(libs.plugins.showscout.android.library.compose)
}

dependencies {
    implementation(projects.core.designsystem)
    implementation(projects.core.architecture.domain)
    implementation(libs.androidx.lifecycle.runtime.compose) // ObserveEffects: repeatOnLifecycle
    implementation(libs.kotlinx.coroutines.core)

    // Shared test helpers of the design system: screenshot capture and UriHandler fakes.
    testImplementation(testFixtures(projects.core.designsystem))
}
