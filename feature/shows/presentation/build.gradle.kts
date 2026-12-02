// Shows presentation: search and detail screens (MVI), navigation entries.
plugins {
    alias(libs.plugins.showscout.android.feature)
}

android {
    namespace = "com.alvarorevilla.showscout.feature.shows.presentation"
}

dependencies {
    implementation(projects.feature.shows.domain)            // use cases and Show; never the data module
    implementation(projects.core.architecture.presentation)  // BaseMviViewModel
    implementation(projects.core.architecture.domain)        // Outcome, DataError
    implementation(projects.core.ui)                         // ScoutError/Loading/Empty, DataError -> ErrorUi
    implementation(projects.core.common)                     // NetworkMonitor for automatic retry
    implementation(projects.core.designsystem)               // ScoutTheme and Scout* components

    testImplementation(projects.core.testing)                // MainDispatcherRule, TestNetworkMonitor
    testImplementation(projects.feature.shows.testing)       // FakeShowRepository, Show fixtures
}
