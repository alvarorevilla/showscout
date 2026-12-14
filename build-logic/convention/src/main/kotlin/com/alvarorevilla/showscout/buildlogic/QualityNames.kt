package com.alvarorevilla.showscout.buildlogic

/** Class and annotation patterns excluded from coverage. */
internal object KoverExclusion {
    const val COMPOSABLE = "androidx.compose.runtime.Composable"
    const val PREVIEW = "androidx.compose.ui.tooling.preview.Preview"
    const val DAGGER_MODULE = "dagger.Module"
    const val DAGGER_GENERATED = "dagger.internal.DaggerGenerated"
    const val FACTORY_INSTANCE_HOLDER = "*Factory\$InstanceHolder"
    const val FACTORY = "*_Factory"
    const val FACTORY_NESTED = "*_Factory$*"
    const val HILT_MODULES = "*_HiltModules*"
    const val MEMBERS_INJECTOR = "*_MembersInjector"
    const val GENERATED_INJECTOR = "*_GeneratedInjector"
    const val HILT_PREFIX = "Hilt_*"
    const val HILT_AGGREGATED_DEPS = "hilt_aggregated_deps.*"
    const val DAGGER_HILT_INTERNAL = "dagger.hilt.internal.*"
    const val COMPOSABLE_SINGLETONS = "*ComposableSingletons*"
    const val BUILD_CONFIG = "*.BuildConfig"
    const val R_CLASS = "*.R"
    const val R_NESTED = "*.R$*"
}

/** ktlint `.editorconfig` properties set through Spotless (there is no `.editorconfig` file). */
internal object KtlintProperty {
    const val CODE_STYLE = "ktlint_code_style"
    const val CODE_STYLE_ANDROID_STUDIO = "android_studio"
    const val FUNCTION_NAMING_IGNORED_ANNOTATIONS =
        "ktlint_function_naming_ignore_when_annotated_with"
    const val COMPOSABLE_ANNOTATION = "Composable"

    /** Instrumented test names use underscores (no spaces allowed there), so `@Test` is exempt. */
    const val TEST_ANNOTATION = "Test"
    const val ANNOTATION_SEPARATOR = ","
    const val IGNORE_BACK_TICKED_IDENTIFIER = "ktlint_ignore_back_ticked_identifier"
}
