package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import org.junit.Test

/**
 * Dispatchers are injected through `AppDispatchers`, so tests can replace them with a
 * `TestDispatcher`. Only `DefaultAppDispatchers`, `ObserveEffects` (UI, main thread) and
 * test-support modules may reference `Dispatchers.*`.
 */
class DispatchersRulesTest {

    @Test
    fun `GIVEN production files WHEN inspecting imports THEN only DefaultAppDispatchers uses Dispatchers`() {
        // Given
        val files = productionScope.files
            .filterNot { it.name == DEFAULT_APP_DISPATCHERS }
            // UI effect collector bound to the main thread (Main.immediate), documented exception.
            .filterNot { it.name == OBSERVE_EFFECTS }
            // Test-support modules replace dispatchers on purpose (MainDispatcherRule).
            .filterNot { file -> file.packagee?.name?.matches(testSupportPackage) == true }

        // Then
        files.assertFalse(strict = false) { file ->
            file.imports.any { it.name == DISPATCHERS_IMPORT }
        }
    }
}
