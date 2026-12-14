// Executable architecture rules: Konsist reads the sources of every module from this one JVM
// module. No production module depends on it, and it depends on no production module.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

// The rules read every module's sources and docs: declared as inputs so any change re-runs them
// (otherwise Gradle reuses the last result and a violation in another module goes unnoticed).
tasks.withType<Test>().configureEach {
    systemProperty("showscout.rootDir", rootDir.absolutePath)
    inputs.files(
        fileTree(rootDir) {
            include("**/*.kt", "**/*.kts")
            // DocsLinksTest: the docs and every file they can link to (images, the font license
            // text and the LICENSE included).
            include("**/*.md", "**/*.png", "**/*.gif", "**/*.txt", "LICENSE")
            // .claude holds agent worktrees (other branches); .idea is IDE state.
            exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**", "**/.claude/**", "**/.idea/**")
        }
    ).withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    testImplementation(libs.konsist)
}
