// Presentation archetype: BaseMviViewModel, delayed loading, the ImagePreloader port and the
// retry of connectivity errors.
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    api(libs.androidx.lifecycle.viewmodel) // ViewModel and viewModelScope in the base class API
    api(projects.core.architecture.domain) // Outcome and DataError in loadWithSkeleton, the retry
    api(projects.core.common) // NetworkMonitor in retryConnectivityErrors

    testImplementation(projects.core.testing)
}
