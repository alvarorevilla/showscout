// Shared test utilities (rules, test dispatchers, fakes of core contracts).
// Consumed only from test source sets: testImplementation(projects.core.testing).
plugins {
    alias(libs.plugins.showscout.android.library)
}

dependencies {
    // `api` on purpose: a test that adds this module gets the whole test stack in one line.
    api(projects.core.common)
    api(projects.core.architecture.presentation) // FakeImagePreloader implements its port
    api(libs.junit)
    api(libs.kotlin.test)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
    api(libs.mockk)
}
