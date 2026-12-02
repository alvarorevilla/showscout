// Shared test utilities (rules, clock, fakes of core contracts). Consumed only from test source sets.
plugins {
    alias(libs.plugins.showscout.android.library)
}

android {
    namespace = "com.alvarorevilla.showscout.core.testing"
}
