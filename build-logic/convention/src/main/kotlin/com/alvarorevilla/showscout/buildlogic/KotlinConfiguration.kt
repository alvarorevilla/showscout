package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/**
 * Suffix of every test compilation task (`compileTestKotlin`, `compileDebugUnitTestKotlin`,
 * `compileDebugAndroidTestKotlin`); production tasks never end with it.
 */
private const val TEST_COMPILATION_SUFFIX = "TestKotlin"

/**
 * Coroutine test APIs (`advanceUntilIdle`, `advanceTimeBy`, `runCurrent`, `setMain`) are still
 * marked experimental, yet they are the standard way to test coroutines. Tests opt in once here;
 * production code must opt in explicitly where it uses experimental APIs.
 */
private const val EXPERIMENTAL_COROUTINES_API = "kotlinx.coroutines.ExperimentalCoroutinesApi"

/**
 * Kotlin compiler options for every module (Android and JVM):
 * - JVM 17 bytecode, matching the Java compile options.
 * - Warnings are errors, so the codebase never accumulates them.
 * - Progressive mode: deprecations and fixes of the language apply now, not at the next major
 *   version, so an upgrade never surfaces a backlog of them.
 * - Test compilations opt in to the experimental coroutine test APIs.
 */
internal fun Project.configureKotlin() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(ShowScoutBuildConfig.JVM_TARGET)
            allWarningsAsErrors.set(true)
            progressiveMode.set(true)
            if (name.endsWith(TEST_COMPILATION_SUFFIX)) {
                optIn.add(EXPERIMENTAL_COROUTINES_API)
            }
        }
    }
}

/**
 * Explicit API mode (strict) for library modules: a declaration without a visibility modifier, or
 * a public function or property without its type, does not compile. Kotlin's default is public, so
 * without it any helper leaks to every module that depends on the library; with it, each public
 * declaration is a choice that can be reviewed. Kotlin applies it to production and test-fixture
 * sources and skips tests. Not applied to `:app`: the composition root, which no module depends on,
 * so it has no API to protect. `:architecture-tests` applies the JVM plugin but has only test
 * sources, which the mode never checks. *Rejected:* warning mode (with warnings as errors it fails
 * the same way, under a name that says optional); `internal` by convention only (a forgotten
 * modifier goes unnoticed).
 */
internal fun Project.configureExplicitApi() {
    extensions.configure<KotlinProjectExtension> { explicitApi() }
}
