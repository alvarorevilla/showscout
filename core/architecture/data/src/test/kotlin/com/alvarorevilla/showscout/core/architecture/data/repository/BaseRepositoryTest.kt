package com.alvarorevilla.showscout.core.architecture.data.repository

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Spec A6: cache-first reads; only successes are stored. */
class BaseRepositoryTest {

    private val cache = mutableMapOf<String, Int>()
    private var fetchCalls = 0
    private var fetchResult: Outcome<Int, DataError> = Outcome.Success(FRESH_VALUE)
    private val repository = TestRepository()

    @Test
    fun `GIVEN a cached value WHEN cacheFirst THEN returns it without fetching`() = runTest {
        // Given
        cache[KEY] = CACHED_VALUE

        // When
        val result = repository.load(KEY)

        // Then
        assertEquals(Outcome.Success(CACHED_VALUE), result)
        assertEquals(0, fetchCalls)
    }

    @Test
    fun `GIVEN a miss and a successful fetch WHEN cacheFirst THEN stores and returns it`() =
        runTest {
            // When
            val result = repository.load(KEY)

            // Then
            assertEquals(Outcome.Success(FRESH_VALUE), result)
            assertEquals(FRESH_VALUE, cache[KEY])
            assertEquals(1, fetchCalls)
        }

    @Test
    fun `GIVEN a miss and a failed fetch WHEN cacheFirst THEN returns the failure and stores nothing`() =
        runTest {
            // Given
            fetchResult = Outcome.Failure(DataError.Network)

            // When
            val result = repository.load(KEY)

            // Then
            assertEquals(Outcome.Failure(DataError.Network), result)
            assertTrue(cache.isEmpty())
        }

    /** Exposes the protected `cacheFirst` over an in-test cache and fetch. */
    private inner class TestRepository : BaseRepository() {
        suspend fun load(key: String) = cacheFirst(
            key = key,
            read = { cache[it] },
            write = { k, v -> cache[k] = v },
            fetch = {
                fetchCalls++
                fetchResult
            }
        )
    }

    private companion object {
        const val KEY = "girls"
        const val CACHED_VALUE = 1
        const val FRESH_VALUE = 2
    }
}
