package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/**
 * Observes the settings: returns a `Flow`, so it is a plain function, not a `suspend` `UseCase`.
 */
private const val OBSERVE_SETTINGS_USE_CASE = "ObserveSettingsUseCase"

/**
 * Every class of a kind extends its archetype base, so all of them behave the same way. One
 * exception: [OBSERVE_SETTINGS_USE_CASE], which returns a `Flow` instead of one result.
 */
class InheritanceRulesTest {

    @Test
    fun `GIVEN use cases WHEN inspected THEN they implement UseCase`() {
        // Given
        val classes = productionScope.classes().withNameEndingWith(USE_CASE)
            .filterNot { it.name == OBSERVE_SETTINGS_USE_CASE }

        // Then
        classes.assertTrue(strict = false) { it.hasParentNamed(USE_CASE) }
    }

    @Test
    fun `GIVEN view models WHEN inspected THEN they extend BaseMviViewModel`() {
        // Given
        val classes = productionScope.classes().withNameEndingWith(VIEW_MODEL_SUFFIX)
            .filterNot { it.name == BASE_MVI_VIEW_MODEL }

        // Then
        classes.assertTrue(strict = false) { it.hasParentNamed(BASE_MVI_VIEW_MODEL) }
    }

    @Test
    fun `GIVEN remote data source implementations WHEN inspected THEN they extend the base`() {
        // Given
        val classes = productionScope.classes().withNameEndingWith(REMOTE_DATA_SOURCE_IMPL_SUFFIX)

        // Then
        classes.assertTrue(strict = false) { it.hasParentNamed(BASE_DATA_SOURCE) }
    }
}
