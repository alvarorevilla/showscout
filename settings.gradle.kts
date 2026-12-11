// build-logic is an included build, so its convention plugins resolve like any other plugin.
pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Lets Gradle download the pinned JDK (gradle/gradle-daemon-jvm.properties) on machines that
    // do not have it.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    // Repositories are declared once here; a module declaring its own fails the build.
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "showscout"

// Enables `projects.core.common` style accessors: typos fail at compile time instead of at sync.
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

include(":app")
include(":core:common", ":core:network", ":core:designsystem", ":core:ui", ":core:testing")
include(":core:architecture:domain", ":core:architecture:data", ":core:architecture:presentation")
include(
    ":feature:shows:domain",
    ":feature:shows:data",
    ":feature:shows:presentation",
    ":feature:shows:testing"
)
include(
    ":feature:settings:domain",
    ":feature:settings:data",
    ":feature:settings:presentation",
    ":feature:settings:testing"
)
include(":architecture-tests")
