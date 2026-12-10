package com.alvarorevilla.showscout.feature.shows.presentation.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json
import org.junit.Test

/** Spec A1–A3: one detail per tap burst; keys survive saved state. */
class ShowsNavigationTest {

    private val backStack = NavBackStack<NavKey>(SearchKey)

    @Test
    fun `GIVEN search on top WHEN a result is tapped twice THEN one detail is opened`() {
        // When
        backStack.navigateToDetail(FIRST_ID, NAME)
        backStack.navigateToDetail(FIRST_ID, NAME)

        // Then
        assertEquals(listOf(SearchKey, DetailKey(FIRST_ID, NAME)), backStack.toList())
    }

    @Test
    fun `GIVEN search on top WHEN two rows are tapped quickly THEN only the first detail opens`() {
        // When
        backStack.navigateToDetail(FIRST_ID, NAME)
        backStack.navigateToDetail(SECOND_ID, NAME)

        // Then
        assertEquals(listOf(SearchKey, DetailKey(FIRST_ID, NAME)), backStack.toList())
    }

    @Test
    fun `GIVEN a detail on top WHEN asked to open another THEN nothing is pushed`() {
        // Given
        backStack.add(DetailKey(FIRST_ID, NAME))

        // When
        backStack.navigateToDetail(SECOND_ID, NAME)

        // Then
        assertEquals(listOf(SearchKey, DetailKey(FIRST_ID, NAME)), backStack.toList())
    }

    @Test
    fun `GIVEN a detail on top WHEN back is requested twice THEN search stays, never an empty stack`() {
        // Given
        backStack.add(DetailKey(FIRST_ID, NAME))

        // When: top-bar back tapped twice, or right after the system back
        backStack.navigateBack()
        backStack.navigateBack()

        // Then
        assertEquals(listOf<NavKey>(SearchKey), backStack.toList())
    }

    @Test
    fun `GIVEN the keys WHEN serialized and restored THEN they are equal`() {
        // When
        val detail = Json.decodeFromString<DetailKey>(
            Json.encodeToString(DetailKey(FIRST_ID, NAME))
        )
        val search = Json.decodeFromString<SearchKey>(Json.encodeToString(SearchKey))

        // Then: the saved back stack restores the same screens after process death
        assertEquals(DetailKey(FIRST_ID, NAME), detail)
        assertEquals(SearchKey, search)
    }

    private companion object {
        const val FIRST_ID = 54723
        const val NAME = "FROM"
        const val SECOND_ID = 4771
    }
}
