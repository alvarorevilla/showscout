package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

private const val SINGLETON_ANNOTATION = "Singleton"

/** Names, locations and scopes that make every feature read the same. */
class NamingRulesTest {

    @Test
    fun `GIVEN cache data sources WHEN inspected THEN they live in a cache package`() {
        // Given
        val caches = productionScope.classes().withNameEndingWith(CACHE_DATA_SOURCE_SUFFIX)

        // Then
        caches.assertTrue(strict = false) { it.resideInPackage(CACHE_PACKAGE_PATTERN) }
    }

    /**
     * App-scoped caches survive screen recreation. Strict: the rule fails if no cache exists, so it
     * can never pass by checking nothing.
     */
    @Test
    fun `GIVEN cache data sources WHEN inspected THEN they are Singleton`() {
        // Given
        val caches = productionScope.classes().withNameEndingWith(CACHE_DATA_SOURCE_SUFFIX)

        // Then
        caches.assertTrue(strict = true) { it.hasAnnotationWithName(SINGLETON_ANNOTATION) }
    }

    @Test
    fun `GIVEN MVI State, Event, Result, Effect and Content types WHEN inspected THEN one file each`() {
        // Given
        val mviTypes = productionScope.classesAndInterfacesAndObjects()
            .filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }
            .filter { type -> MVI_TYPE_SUFFIXES.any { type.name.endsWith(it) } }
            .filter { it.isTopLevel }

        // Then
        mviTypes.assertTrue(strict = false) { it.containingFile.name == it.name }
    }
}
