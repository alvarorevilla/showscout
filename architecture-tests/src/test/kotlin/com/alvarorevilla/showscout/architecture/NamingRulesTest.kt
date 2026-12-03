package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/** Names and locations that make every feature read the same. */
class NamingRulesTest {

    @Test
    fun `GIVEN cache data sources WHEN inspected THEN they live in a cache package`() {
        productionScope.classes().withNameEndingWith("CacheDataSource")
            .assertTrue(strict = false) { it.resideInPackage("..cache..") }
    }

    @Test
    fun `GIVEN MVI State, Event and Effect types WHEN inspected THEN each lives in its own file`() {
        val mviTypes = productionScope.classesAndInterfacesAndObjects()
            .filter { it.packagee?.name?.contains(".presentation") == true }
            .filter { type -> listOf("State", "Event", "Effect", "Content").any { type.name.endsWith(it) } }
            .filter { it.isTopLevel }

        mviTypes.assertTrue(strict = false) { it.containingFile.name == it.name }
    }
}
