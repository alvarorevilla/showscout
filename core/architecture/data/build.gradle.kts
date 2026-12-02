// Data archetype (BaseDataSource, BaseRepository, InMemoryCache).
plugins {
    alias(libs.plugins.showscout.android.library)
}

android {
    namespace = "com.alvarorevilla.showscout.core.architecture.data"
}

dependencies {
    implementation(projects.core.architecture.domain)
    implementation(projects.core.common)
}
