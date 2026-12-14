// Shows test doubles shared by domain and presentation tests (FakeShowRepository, fixtures).
// Consumed only from test source sets.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    api(projects.feature.shows.domain) // the fakes implement and return domain types
    implementation(libs.kotlinx.coroutines.core) // delay and CancellationException in the fakes
}
