// Settings presentation: ThemeSettings (its entry point), SettingsViewModel (MVI) and ThemeSwitch.
plugins {
    alias(libs.plugins.showscout.android.feature)
}

android {
    // The theme switch's label, shared by this module's tests and the app's E2E test.
    testFixtures.enable = true
}

dependencies {
    implementation(projects.feature.settings.domain)
    implementation(projects.core.architecture.presentation) // BaseMviViewModel
    implementation(projects.core.designsystem) // ScoutTheme and Scout* components
    testImplementation(projects.core.testing) // MainDispatcherRule
    testImplementation(projects.feature.settings.testing) // FakeSettingsRepository
    // Shared test helpers of the design system: screenshot capture.
    testImplementation(testFixtures(projects.core.designsystem))
    // The Compose compiler runs on every source set of a Compose module, fixtures included, and
    // needs the runtime there.
    testFixturesImplementation(platform(libs.androidx.compose.bom))
    testFixturesImplementation(libs.androidx.compose.ui)
}
