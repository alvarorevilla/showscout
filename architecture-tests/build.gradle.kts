// Executable architecture rules: Konsist reads the sources of every module from this one JVM module.
// No production module depends on it, and it depends on no production module.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.konsist)
}
