package com.alvarorevilla.showscout.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

/** Adds Compose to the application module. Apply after `showscout.android.application`. */
class AndroidApplicationComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("showscout-android-application"))
        configureCompose(extensions.getByType<ApplicationExtension>())
    }
}
