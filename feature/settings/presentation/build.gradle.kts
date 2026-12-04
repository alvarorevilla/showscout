// Settings presentation: SettingsViewModel (MVI) and SettingsActions, the language and theme buttons.
plugins {
    alias(libs.plugins.showscout.android.feature)
}

dependencies {
    api(projects.feature.settings.domain) // AppSettings in SettingsState, read by :app
    implementation(projects.core.architecture.presentation) // BaseMviViewModel
    implementation(projects.core.designsystem) // ScoutTheme and Scout* components
    testImplementation(projects.core.testing) // MainDispatcherRule
    testImplementation(testFixtures(projects.feature.settings.domain)) // FakeSettingsRepository
    // Shared test helpers of the design system: screenshot capture.
    testImplementation(testFixtures(projects.core.designsystem))
}
