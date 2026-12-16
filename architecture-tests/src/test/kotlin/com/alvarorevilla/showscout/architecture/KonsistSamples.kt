package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

/** Samples parsed by Konsist, never compiled (they live in test resources). */
internal const val SAMPLES_DIRECTORY = "architecture-tests/src/test/resources/samples"

/** The sample [name] (no extension), parsed by Konsist like the production code. */
internal fun sampleFile(name: String): KoFileDeclaration =
    Konsist.scopeFromDirectory(SAMPLES_DIRECTORY).files.single { it.name == name }
