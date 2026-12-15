package com.alvarorevilla.showscout.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** Android library modules: shared SDK, JVM, Kotlin and quality settings. */
class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId(CatalogPlugin.ANDROID_LIBRARY))
        extensions.configure<LibraryExtension> {
            configureAndroid(this)
            configureExplicitApi()
            namespace = moduleNamespace()
            // Libraries have no targetSdk of their own; tests and lint still need one.
            testOptions.targetSdk = ShowScoutBuildConfig.TARGET_SDK
            lint.targetSdk = ShowScoutBuildConfig.TARGET_SDK
        }
    }
}
