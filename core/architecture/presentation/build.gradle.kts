// Presentation archetype (BaseMviViewModel).
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    api(libs.androidx.lifecycle.viewmodel) // ViewModel and viewModelScope in the base class API
    implementation(projects.core.architecture.domain)

    testImplementation(projects.core.testing)
}
