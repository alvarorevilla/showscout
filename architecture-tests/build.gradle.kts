// Executable architecture rules: Konsist reads every module's sources from this JVM module.
plugins {
    alias(libs.plugins.showscout.jvm.library)
}

// Every module's sources and docs are inputs, so a change anywhere re-runs the rules.
tasks.withType<Test>().configureEach {
    systemProperty("showscout.rootDir", rootDir.absolutePath)
    inputs.files(
        fileTree(rootDir) {
            include("**/*.kt", "**/*.kts")
            // DocsLinksTest: the docs and every file they can link to.
            include("**/*.md", "**/*.png", "**/*.gif", "**/*.txt", "LICENSE")
            // .claude holds agent worktrees (other branches); .idea is IDE state.
            exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**", "**/.claude/**", "**/.idea/**")
        }
    ).withPathSensitivity(PathSensitivity.RELATIVE)
}

dependencies {
    testImplementation(libs.konsist)
}
