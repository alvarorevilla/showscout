// Shows domain: Show, ShowRepository (port) and use cases.
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    implementation(projects.core.architecture.domain)
}
