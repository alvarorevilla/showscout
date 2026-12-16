package com.alvarorevilla.showscout.buildlogic

import org.gradle.api.JavaVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/** SDK levels and JVM target shared by every module, so none can drift. */
internal object ShowScoutBuildConfig {
    /** Root package and application id. Module namespaces derive from it and the module path. */
    const val BASE_PACKAGE = "com.alvarorevilla.showscout"

    /** A stable Android API, the newest the project builds with, as Google recommends. */
    const val COMPILE_SDK = 37

    /**
     * Android 37.2: the Compose artifacts need at least 37.1. Compile-time APIs only; runtime
     * behavior follows [TARGET_SDK].
     */
    const val COMPILE_SDK_MINOR = 2
    const val TARGET_SDK = 37

    /** Android 8.0: covers the vast majority of active devices and every API the app needs. */
    const val MIN_SDK = 26

    /** Bytecode level. Gradle itself runs on JDK 21 (gradle/gradle-daemon-jvm.properties). */
    val JAVA_VERSION: JavaVersion = JavaVersion.VERSION_17
    val JVM_TARGET: JvmTarget = JvmTarget.JVM_17
}
