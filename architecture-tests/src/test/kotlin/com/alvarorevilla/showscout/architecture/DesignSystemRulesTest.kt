package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/** Features build UI only with `Scout*` components; only `:core:designsystem` touches Material and Coil. */
class DesignSystemRulesTest {

    @Test
    fun `GIVEN feature files WHEN inspecting imports THEN no Material 3 or Coil`() {
        // Given
        val featureFiles = productionScope.files.filter { it.packagee?.name?.startsWith("$ROOT_PACKAGE.feature") == true }

        // Then
        featureFiles.assertFalse(strict = false) { file ->
            file.imports.any { it.name.startsWith("androidx.compose.material3") || it.name.startsWith("coil3") }
        }
    }
}
