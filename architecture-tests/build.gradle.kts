// Executable architecture rules: Konsist reads the sources of every module from this one JVM module.
// No production module depends on it, and it depends on no production module.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

// The strings parity test reads resource files from every module.
// Declared as inputs so a change to any strings.xml re-runs it instead of reusing a cached result.
tasks.withType<Test>().configureEach {
    systemProperty("showscout.rootDir", rootDir.absolutePath)
    inputs.files(
        fileTree(rootDir) {
            include("**/src/main/res/values*/strings.xml")
            exclude("**/build/**")
        }
    ).withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    testImplementation(libs.konsist)
}
