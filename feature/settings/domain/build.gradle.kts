// Settings domain: AppLanguage, AppSettings, SettingsRepository (port) and use cases. No infrastructure.
plugins {
    alias(libs.plugins.showscout.android.library)
}

android {
    // FakeSettingsRepository for the presentation tests, next to the port it fakes.
    testFixtures.enable = true
}

dependencies {
    api(projects.core.architecture.domain) // UseCase in the public API
    api(libs.kotlinx.coroutines.core) // Flow in SettingsRepository's API
    implementation(libs.javax.inject) // @Inject constructors, resolved by Hilt in :app
    testImplementation(projects.core.testing)
}
