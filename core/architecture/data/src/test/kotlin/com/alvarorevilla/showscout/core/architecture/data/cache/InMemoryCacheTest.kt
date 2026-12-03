package com.alvarorevilla.showscout.core.architecture.data.cache

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Test

/** Spec A5: TTL, eviction, independent keys, rewrite, clear and concurrent use. */
class InMemoryCacheTest {

    private val timeSource = TestTimeSource()
    private val cache = InMemoryCache<String, Int>(ttl = TTL, timeSource = timeSource)

    @Test
    fun `GIVEN a stored value WHEN read before the ttl THEN returns it`() = runTest {
        // Given
        cache.put(KEY, FIRST_VALUE)
        timeSource += TTL - 1.seconds

        // When
        val value = cache.get(KEY)

        // Then
        assertEquals(FIRST_VALUE, value)
    }

    @Test
    fun `GIVEN a stored value WHEN read exactly at the ttl THEN returns null`() = runTest {
        // Given
        cache.put(KEY, FIRST_VALUE)
        timeSource += TTL

        // When
        val value = cache.get(KEY)

        // Then
        assertNull(value)
    }

    @Test
    fun `GIVEN a stored value WHEN read after the ttl THEN returns null`() = runTest {
        // Given
        cache.put(KEY, FIRST_VALUE)
        timeSource += TTL + 1.seconds

        // When
        val value = cache.get(KEY)

        // Then
        assertNull(value)
    }

    @Test
    fun `GIVEN a rewritten value WHEN read after the original ttl THEN returns the new value`() =
        runTest {
            // Given
            cache.put(KEY, FIRST_VALUE)
            timeSource += TTL - 1.minutes
            cache.put(KEY, SECOND_VALUE)

            // When
            timeSource += TTL - 1.minutes
            val value = cache.get(KEY)

            // Then
            assertEquals(SECOND_VALUE, value)
        }

    @Test
    fun `GIVEN two keys WHEN one expires THEN the other is still valid`() = runTest {
        // Given
        cache.put(KEY, FIRST_VALUE)
        timeSource += TTL / 2 + 1.seconds
        cache.put(OTHER_KEY, SECOND_VALUE)

        // When: KEY is now older than the TTL; OTHER_KEY is not
        timeSource += TTL / 2

        // Then
        assertNull(cache.get(KEY))
        assertEquals(SECOND_VALUE, cache.get(OTHER_KEY))
    }

    @Test
    fun `GIVEN a missing key WHEN read THEN returns null`() = runTest {
        // When
        val value = cache.get(KEY)

        // Then
        assertNull(value)
    }

    @Test
    fun `GIVEN stored values WHEN clear THEN every key returns null`() = runTest {
        // Given
        cache.put(KEY, FIRST_VALUE)
        cache.put(OTHER_KEY, SECOND_VALUE)

        // When
        cache.clear()

        // Then
        assertNull(cache.get(KEY))
        assertNull(cache.get(OTHER_KEY))
    }

    @Test
    fun `GIVEN many concurrent writers WHEN they finish THEN every value is stored`() = runTest {
        // When: real threads, so the Mutex is what keeps the map consistent
        withContext(Dispatchers.Default) {
            (1..CONCURRENT_WRITES).map { index ->
                launch { cache.put(keyOf(index), index) }
            }.joinAll()
        }

        // Then
        (1..CONCURRENT_WRITES).forEach { index -> assertEquals(index, cache.get(keyOf(index))) }
    }

    @Test
    fun `GIVEN expired values WHEN many threads read them concurrently THEN all are null and nothing breaks`() =
        runTest {
            // Given
            (1..CONCURRENT_WRITES).forEach { index -> cache.put(keyOf(index), index) }
            timeSource += TTL

            // When: concurrent reads take the read-and-evict path under the Mutex
            val values = withContext(Dispatchers.Default) {
                (1..CONCURRENT_WRITES).map { index -> async { cache.get(keyOf(index)) } }.awaitAll()
            }

            // Then
            assertTrue(values.all { it == null })
        }

    private fun keyOf(index: Int) = "$KEY$index"

    private companion object {
        val TTL = 5.minutes
        const val KEY = "girls"
        const val OTHER_KEY = "gossip"
        const val FIRST_VALUE = 1
        const val SECOND_VALUE = 2
        const val CONCURRENT_WRITES = 1_000
    }
}
