package com.alvarorevilla.showscout.architecture

import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/** Domain defines the port (`XRepository`); data implements it with an `internal` adapter. */
class PortAndAdapterRulesTest {

    @Test
    fun `GIVEN repository implementations WHEN inspected THEN internal and implementing a domain port`() {
        // Given
        val implementations = productionScope.classes().withNameEndingWith("RepositoryImpl")

        // Then
        implementations.assertTrue(strict = false) { impl ->
            impl.hasInternalModifier &&
                impl.parents().any { parent ->
                    parent.name == impl.name.removeSuffix("Impl") &&
                        parent.sourceDeclaration?.asInterfaceDeclaration()?.packagee?.name?.contains(".domain") == true
                }
        }
    }
}
