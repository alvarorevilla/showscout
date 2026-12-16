import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "com.alvarorevilla.showscout.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        allWarningsAsErrors = true
    }
}

dependencies {
    // Only the APIs needed to configure extensions; the real plugins come from the root build.
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.compiler.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)
    compileOnly(libs.kover.gradlePlugin)
    compileOnly(libs.roborazzi.gradlePlugin)
    compileOnly(libs.spotless.gradlePlugin)
}

tasks.validatePlugins {
    enableStricterValidation = true
    failOnWarning = true
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.showscout.android.application.asProvider().get().pluginId
            implementationClass =
                "com.alvarorevilla.showscout.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidApplicationCompose") {
            id = libs.plugins.showscout.android.application.compose.get().pluginId
            implementationClass =
                "com.alvarorevilla.showscout.buildlogic.AndroidApplicationComposeConventionPlugin"
        }
        register("androidLibrary") {
            id = libs.plugins.showscout.android.library.asProvider().get().pluginId
            implementationClass =
                "com.alvarorevilla.showscout.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidLibraryCompose") {
            id = libs.plugins.showscout.android.library.compose.get().pluginId
            implementationClass =
                "com.alvarorevilla.showscout.buildlogic.AndroidLibraryComposeConventionPlugin"
        }
        register("androidFeature") {
            id = libs.plugins.showscout.android.feature.get().pluginId
            implementationClass =
                "com.alvarorevilla.showscout.buildlogic.AndroidFeatureConventionPlugin"
        }
        register("hilt") {
            id = libs.plugins.showscout.hilt.get().pluginId
            implementationClass = "com.alvarorevilla.showscout.buildlogic.HiltConventionPlugin"
        }
        register("root") {
            id = libs.plugins.showscout.root.get().pluginId
            implementationClass = "com.alvarorevilla.showscout.buildlogic.RootConventionPlugin"
        }
        register("jvmLibrary") {
            id = libs.plugins.showscout.jvm.library.get().pluginId
            implementationClass =
                "com.alvarorevilla.showscout.buildlogic.JvmLibraryConventionPlugin"
        }
    }
}
