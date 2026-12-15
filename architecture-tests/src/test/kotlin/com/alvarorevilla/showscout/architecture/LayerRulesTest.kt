package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.assertEquals
import org.junit.Test

/** Samples: presentation importing a domain repository port, and importing a use case. */
private const val REPOSITORY_IMPORT = "RepositoryImport"
private const val USE_CASE_IMPORT = "UseCaseImport"

/**
 * Samples: data importing presentation, `:core:ui`, `:core:designsystem`, and a package only named
 * like `core.ui`.
 */
private const val PRESENTATION_IMPORT = "PresentationImport"
private const val CORE_UI_IMPORT = "CoreUiImport"
private const val DESIGN_SYSTEM_IMPORT = "DesignSystemImport"
private const val CORE_UI_LOOKALIKE_IMPORT = "CoreUiLookalikeImport"

/** Dependency direction `presentation → domain ← data`, checked import by import. */
class LayerRulesTest {

    @Test
    fun `GIVEN domain files WHEN imports inspected THEN no data, presentation, Android, Compose`() {
        // Given
        val domainFiles = productionScope.files.filter { it.packagee?.name.isInLayer(DOMAIN_LAYER) }

        // Then
        domainFiles.assertFalse(strict = true) { file ->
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
        presentationFiles.assertFalse(strict = true) { file ->
            file.imports.any { it.name.isOwnLayerImport(DATA_LAYER) }
        }
    }

    /**
     * Presentation reaches the domain through use cases only: a repository port called from a
     * ViewModel would skip the rules the use case applies (the query parse, the highly rated
     * ranking). Strict: the rule fails if no presentation file is found.
     */
    @Test
    fun `GIVEN presentation files WHEN inspecting imports THEN no domain repository`() {
        // Given
        val presentationFiles =
            productionScope.files.filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }

        // Then
        presentationFiles.assertFalse(strict = true) { it.importsDomainRepository() }
    }

    @Test
    fun `GIVEN a domain repository import and a use case import WHEN checked THEN only the first`() {
        // When
        val found = listOf(
            sampleFile(REPOSITORY_IMPORT),
            sampleFile(USE_CASE_IMPORT)
        ).map { it.importsDomainRepository() }

        // Then
        assertEquals(listOf(true, false), found)
    }

    /**
     * Data hands domain values to the domain only: what the screen shows (UI models, error texts
     * of `:core:ui`, the theme and `AppLocale` of `:core:designsystem`) is presentation's choice.
     * Gradle already keeps those modules off the data modules' classpath; this rule keeps the
     * intent if someone adds the dependency.
     */
    @Test
    fun `GIVEN data files WHEN inspecting imports THEN nothing from presentation, core ui or design system`() {
        // Given
        val dataFiles = productionScope.files.filter { it.packagee?.name.isInLayer(DATA_LAYER) }

        // Then
        dataFiles.assertFalse(strict = true) { it.importsUi() }
    }

    @Test
    fun `GIVEN presentation, core ui, design system, lookalike imports WHEN checked THEN all but last`() {
        // When
        val found = listOf(
            sampleFile(PRESENTATION_IMPORT),
            sampleFile(CORE_UI_IMPORT),
            sampleFile(DESIGN_SYSTEM_IMPORT),
            sampleFile(CORE_UI_LOOKALIKE_IMPORT)
        ).map { it.importsUi() }

        // Then
        assertEquals(listOf(true, true, true, false), found)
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

    /** Whether the file imports a repository port of a domain (`….domain.repository.X`). */
    private fun KoFileDeclaration.importsDomainRepository(): Boolean = imports.any { import ->
        import.name.isOwnLayerImport(DOMAIN_LAYER) && import.name.isInLayer(REPOSITORY_PACKAGE)
    }

    /** Whether the file imports presentation code of any module, `:core:ui` or `:core:designsystem`. */
    private fun KoFileDeclaration.importsUi(): Boolean = imports.any { import ->
        import.name.isOwnLayerImport(PRESENTATION_LAYER) ||
            import.name.isInPackage(CORE_UI_PACKAGE) ||
            import.name.isInPackage(CORE_DESIGN_SYSTEM_PACKAGE)
    }
}
