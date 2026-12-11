// Presentation archetype: BaseMviViewModel, delayed loading and the ImagePreloader port.
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    api(libs.androidx.lifecycle.viewmodel) // ViewModel and viewModelScope in the base class API

    testImplementation(projects.core.testing)
}
