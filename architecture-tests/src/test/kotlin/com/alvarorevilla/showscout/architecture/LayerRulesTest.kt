package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/** Dependency direction `presentation → domain ← data`, checked import by import. */
class LayerRulesTest {

    @Test
    fun `GIVEN domain files WHEN inspecting imports THEN nothing from data, presentation or Android`() {
        // Given
        val domainFiles = productionScope.files.filter { it.packagee?.name?.contains(".domain") == true }

        // Then
        domainFiles.assertFalse(strict = false) { file ->
            file.imports.any { import ->
                val name = import.name
                name.isOwnLayer("data") || name.isOwnLayer("presentation") ||
                    name.startsWith("android.") || name.startsWith("androidx.compose")
            }
        }
    }

    @Test
    fun `GIVEN presentation files WHEN inspecting imports THEN nothing from data`() {
        // Given
        val presentationFiles = productionScope.files.filter { it.packagee?.name?.contains(".presentation") == true }

        // Then
        presentationFiles.assertFalse(strict = false) { file -> file.imports.any { it.name.isOwnLayer("data") } }
    }

    /** True for imports of our own `…<layer>…` packages, e.g. `feature.shows.data` or `core.architecture.data`. */
    private fun String.isOwnLayer(layer: String): Boolean =
        startsWith(ROOT_PACKAGE) && split('.').contains(layer)
}
