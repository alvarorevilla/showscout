package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/** Names and locations that make every feature read the same. */
class NamingRulesTest {

    @Test
    fun `GIVEN cache data sources WHEN inspected THEN they live in a cache package`() {
        productionScope.classes().withNameEndingWith(CACHE_DATA_SOURCE_SUFFIX)
            .assertTrue(strict = false) { it.resideInPackage(CACHE_PACKAGE_PATTERN) }
    }

    @Test
    fun `GIVEN MVI State, Event and Effect types WHEN inspected THEN each lives in its own file`() {
        val mviTypes = productionScope.classesAndInterfacesAndObjects()
            .filter { it.packagee?.name.isInLayer(PRESENTATION_LAYER) }
            .filter { type -> MVI_TYPE_SUFFIXES.any { type.name.endsWith(it) } }
            .filter { it.isTopLevel }

        mviTypes.assertTrue(strict = false) { it.containingFile.name == it.name }
    }
}
