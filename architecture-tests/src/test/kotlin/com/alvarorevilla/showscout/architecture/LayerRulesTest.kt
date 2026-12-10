package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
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

    /**
     * A UI model is what composables receive, so it holds presentation values only. Checked on the
     * types of its properties, not on its file's imports: the mapper next to it reads the domain
     * entity on purpose. Strict: the rule fails if no UI model is found.
     */
    @Test
    fun `GIVEN UI models WHEN inspecting their properties THEN no domain model type`() {
        // Given
        val uiModels = productionScope.classes()
            .withNameEndingWith(UI_MODEL_SUFFIX)
            .filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }

        // Then
        uiModels.assertFalse(strict = true) { uiModel ->
            val domainModels = uiModel.containingFile.imports
                .map { it.name }
                .filter { it.isOwnLayerImport(DOMAIN_LAYER) && it.isInLayer(MODEL_PACKAGE) }
                .map { it.substringAfterLast(PACKAGE_SEPARATOR) }
            val propertyTypes =
                uiModel.primaryConstructor?.parameters.orEmpty().map { it.type.text } +
                    uiModel.properties().mapNotNull { it.type?.text }
            propertyTypes.any { type ->
                identifier.findAll(type).any { token -> token.value in domainModels }
            }
        }
    }
}
