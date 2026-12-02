// Shows test doubles shared by domain and presentation tests (FakeShowRepository, fixtures).
plugins {
    alias(libs.plugins.showscout.android.library)
}

android {
    namespace = "com.alvarorevilla.showscout.feature.shows.testing"
}

dependencies {
    implementation(projects.feature.shows.domain)
}
