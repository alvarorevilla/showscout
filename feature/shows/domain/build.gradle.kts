// Shows domain: Show, ShowRepository (port) and use cases.
plugins {
    alias(libs.plugins.showscout.android.library)
}

android {
    namespace = "com.alvarorevilla.showscout.feature.shows.domain"
}

dependencies {
    implementation(projects.core.architecture.domain)
}
