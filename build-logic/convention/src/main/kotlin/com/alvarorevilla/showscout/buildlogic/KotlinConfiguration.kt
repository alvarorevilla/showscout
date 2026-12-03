package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/**
 * Kotlin compiler options for every module (Android and JVM):
 * - JVM 17 bytecode, matching the Java compile options.
 * - Warnings are errors, so the codebase never accumulates them.
 */
internal fun Project.configureKotlin() {
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(ShowScoutBuildConfig.JVM_TARGET)
            allWarningsAsErrors.set(true)
        }
    }
}
