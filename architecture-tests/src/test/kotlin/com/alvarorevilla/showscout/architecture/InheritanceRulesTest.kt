package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/** Every class of a kind extends its archetype base, so all of them behave the same way. */
class InheritanceRulesTest {

    @Test
    fun `GIVEN use cases WHEN inspected THEN they implement UseCase`() {
        productionScope.classes().withNameEndingWith("UseCase")
            .assertTrue(strict = false) { it.hasParentWithName("UseCase") }
    }

    @Test
    fun `GIVEN view models WHEN inspected THEN they extend BaseMviViewModel`() {
        productionScope.classes().withNameEndingWith("ViewModel")
            .filterNot { it.name == "BaseMviViewModel" }
            .assertTrue(strict = false) { it.hasParentWithName("BaseMviViewModel") }
    }

    @Test
    fun `GIVEN remote data source implementations WHEN inspected THEN they extend BaseDataSource`() {
        productionScope.classes().withNameEndingWith("RemoteDataSourceImpl")
            .assertTrue(strict = false) { it.hasParentWithName("BaseDataSource") }
    }
}
