package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/** Suffix of every test compilation task, never of a production one. */
private const val TEST_COMPILATION_SUFFIX = "TestKotlin"

/** The coroutine test APIs are experimental but standard: tests opt in once, here. */
private const val EXPERIMENTAL_COROUTINES_API = "kotlinx.coroutines.ExperimentalCoroutinesApi"

/** JVM 17 bytecode, warnings as errors, progressive mode, and the coroutine test opt-in. */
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
