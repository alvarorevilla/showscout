// Shows test doubles shared by domain and presentation tests (FakeShowRepository, fixtures).
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    implementation(projects.feature.shows.domain)
}
