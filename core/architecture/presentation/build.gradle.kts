// Presentation archetype (BaseMviViewModel).
plugins {
    alias(libs.plugins.showscout.android.library)
}

android {
    namespace = "com.alvarorevilla.showscout.core.architecture.presentation"
}

dependencies {
    implementation(projects.core.architecture.domain)
}
