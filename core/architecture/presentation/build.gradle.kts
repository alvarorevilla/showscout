// Presentation archetype (BaseMviViewModel).
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    implementation(projects.core.architecture.domain)
}
