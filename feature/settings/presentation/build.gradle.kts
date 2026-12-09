// Settings presentation: SettingsViewModel (MVI) and SettingsActions, the language and theme buttons.
plugins {
    alias(libs.plugins.showscout.android.feature)
}

dependencies {
    implementation(projects.feature.settings.domain)
    implementation(projects.core.architecture.presentation) // BaseMviViewModel
    implementation(projects.core.designsystem) // ScoutTheme and Scout* components
    testImplementation(projects.core.testing) // MainDispatcherRule
    testImplementation(projects.feature.settings.testing) // FakeSettingsRepository
    // Shared test helpers of the design system: screenshot capture.
    testImplementation(testFixtures(projects.core.designsystem))
}
