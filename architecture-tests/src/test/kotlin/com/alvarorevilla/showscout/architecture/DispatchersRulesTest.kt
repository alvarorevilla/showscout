package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/**
 * Dispatchers are injected through `AppDispatchers`, so tests can replace them with a
 * `TestDispatcher`. Only `DefaultAppDispatchers` may reference `Dispatchers.*`.
 */
class DispatchersRulesTest {

    @Test
    fun `GIVEN production files WHEN inspecting imports THEN only DefaultAppDispatchers uses Dispatchers`() {
        // Given
        val files = productionScope.files.filterNot { it.name == DEFAULT_APP_DISPATCHERS }

        // Then
        files.assertFalse(strict = false) { file ->
            file.imports.any { it.name == DISPATCHERS_IMPORT }
        }
    }
}
