package com.alvarorevilla.showscout.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** `:app`: Android application with the shared SDK, JVM, Kotlin and quality settings. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId(CatalogPlugin.ANDROID_APPLICATION))
        extensions.configure<ApplicationExtension> {
            configureAndroid(this)
            namespace = ShowScoutBuildConfig.BASE_PACKAGE
            defaultConfig.applicationId = ShowScoutBuildConfig.BASE_PACKAGE
            defaultConfig.targetSdk = ShowScoutBuildConfig.TARGET_SDK
        }
    }
}
