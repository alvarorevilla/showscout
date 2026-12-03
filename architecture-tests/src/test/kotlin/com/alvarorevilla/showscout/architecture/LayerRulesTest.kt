package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/** Dependency direction `presentation → domain ← data`, checked import by import. */
class LayerRulesTest {

    @Test
    fun `GIVEN domain files WHEN inspecting imports THEN nothing from data, presentation or Android`() {
        // Given
        val domainFiles = productionScope.files.filter { it.packagee?.name.isInLayer(DOMAIN_LAYER) }

        // Then
        domainFiles.assertFalse(strict = false) { file ->
            file.imports.any { import ->
                val name = import.name
                name.isOwnLayerImport(DATA_LAYER) ||
                    name.isOwnLayerImport(PRESENTATION_LAYER) ||
                    name.startsWith(ANDROID_PACKAGE) ||
                    name.startsWith(COMPOSE_PACKAGE)
            }
        }
    }

    @Test
    fun `GIVEN presentation files WHEN inspecting imports THEN nothing from data`() {
        // Given
        val presentationFiles =
            productionScope.files.filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }

        // Then
        presentationFiles.assertFalse(strict = false) { file ->
            file.imports.any { it.name.isOwnLayerImport(DATA_LAYER) }
        }
    }
}
