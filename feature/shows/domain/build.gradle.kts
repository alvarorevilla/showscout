// Shows domain: Show, ShowRepository (port) and use cases. No infrastructure.
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    api(projects.core.architecture.domain) // Outcome, DataError and UseCase in the public API
    implementation(libs.javax.inject) // @Inject constructors, resolved by Hilt in :app

    testImplementation(projects.core.testing)
    testImplementation(projects.feature.shows.testing)
}
