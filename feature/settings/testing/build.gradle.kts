// Settings test doubles shared by domain and presentation tests (FakeSettingsRepository).
// Consumed only from test source sets.
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    api(projects.feature.settings.domain) // the fake implements and returns domain types
    api(projects.core.testing)
}
