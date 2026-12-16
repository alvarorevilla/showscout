// Shows test doubles for domain and presentation tests, consumed only from test source sets.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    api(projects.feature.shows.domain) // the fakes implement and return domain types
    implementation(projects.core.testing) // recordingCancellation, to count cancellations
    implementation(libs.kotlinx.coroutines.core) // delay in the fakes
}
