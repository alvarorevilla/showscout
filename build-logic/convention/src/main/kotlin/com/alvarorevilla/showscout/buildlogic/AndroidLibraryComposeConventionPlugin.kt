package com.alvarorevilla.showscout.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.getByType

/**
 * Android library with Compose: `:core:designsystem`, `:core:ui` and, through the feature plugin,
 * screens.
 */
class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId(CatalogPlugin.SHOWSCOUT_ANDROID_LIBRARY))
        configureCompose(extensions.getByType<LibraryExtension>())
    }
}
