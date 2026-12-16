// Shared test utilities, consumed only from test source sets.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    // `api` on purpose: a test that adds this module gets the whole test stack in one line.
    api(projects.core.common)
    api(libs.junit)
    api(libs.kotlin.test)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
    api(libs.mockk)
}
