// Shows presentation: search and detail screens (MVI), navigation entries.
plugins {
    alias(libs.plugins.showscout.android.feature)
    alias(libs.plugins.kotlin.serialization) // @Serializable navigation keys
}

dependencies {
    implementation(projects.feature.shows.domain) // use cases and Show; never the data module
    implementation(projects.core.architecture.presentation) // BaseMviViewModel
    implementation(projects.core.architecture.domain) // Outcome, DataError
    implementation(projects.core.ui) // ScoutError/ScoutEmpty, DataError -> ErrorUi
    implementation(projects.core.common) // NetworkMonitor for automatic retry
    implementation(projects.core.designsystem) // ScoutTheme and Scout* components
    implementation(libs.androidx.navigation3.runtime) // NavKey, NavBackStack, entry DSL

    testImplementation(projects.core.testing) // MainDispatcherRule, TestNetworkMonitor
    testImplementation(projects.feature.shows.testing) // FakeShowRepository, Show fixtures
    testImplementation(libs.kotlinx.serialization.json) // key round trip in ShowsNavigationTest

    // Shared test helpers of the design system: screenshot capture and UriHandler fakes.
    testImplementation(testFixtures(projects.core.designsystem))
}
