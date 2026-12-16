package com.alvarorevilla.showscout.core.architecture.data.cache

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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

/** TTL, LRU size bound, independent keys, rewrite and concurrent use. */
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
    fun `GIVEN many concurrent writers WHEN they finish THEN every value is stored`() = runTest {
        // Given: room for every write, so only thread safety is under test
        val roomy = InMemoryCache<String, Int>(TTL, timeSource, maxEntries = CONCURRENT_WRITES)

        // When: real threads, so the Mutex is what keeps the map consistent
        withContext(Dispatchers.Default) {
            (1..CONCURRENT_WRITES).map { index ->
                launch { roomy.put(keyOf(index), index) }
            }.joinAll()
        }

        // Then
        (1..CONCURRENT_WRITES).forEach { index -> assertEquals(index, roomy.get(keyOf(index))) }
    }

    @Test
    fun `GIVEN expired values WHEN many threads read them at once THEN all null, nothing breaks`() =
        runTest {
            // Given: room for every value, so each one is null because it expired, not evicted
            val roomy = InMemoryCache<String, Int>(TTL, timeSource, maxEntries = CONCURRENT_WRITES)
            (1..CONCURRENT_WRITES).forEach { index -> roomy.put(keyOf(index), index) }
            timeSource += TTL

            // When: concurrent reads take the read-and-evict path under the Mutex
            val values = withContext(Dispatchers.Default) {
                (1..CONCURRENT_WRITES).map { index -> async { roomy.get(keyOf(index)) } }.awaitAll()
            }

            // Then
            assertTrue(values.all { it == null })
        }

    @Test
    fun `GIVEN a full cache WHEN a new value is put THEN the least recently used goes`() = runTest {
        // Given: room for three; "from" is read after the others were stored
        val small = InMemoryCache<String, Int>(TTL, timeSource, maxEntries = SMALL_SIZE)
        small.put(KEY, FIRST_VALUE)
        small.put(OTHER_KEY, SECOND_VALUE)
        small.put(THIRD_KEY, FIRST_VALUE)
        small.get(KEY)

        // When
        small.put(FOURTH_KEY, SECOND_VALUE)

        // Then
        assertNull(small.get(OTHER_KEY))
        assertEquals(FIRST_VALUE, small.get(KEY))
    }

    @Test
    fun `GIVEN an expired entry WHEN read THEN it is removed and frees its slot`() = runTest {
        // Given: room for three; "from" expires, then two fresh values fill the cache
        val small = InMemoryCache<String, Int>(TTL, timeSource, maxEntries = SMALL_SIZE)
        small.put(KEY, FIRST_VALUE)
        timeSource += TTL
        small.put(OTHER_KEY, SECOND_VALUE)
        small.put(THIRD_KEY, FIRST_VALUE)

        // When
        val expired = small.get(KEY)
        small.put(FOURTH_KEY, SECOND_VALUE)

        // Then: the expired entry was dropped on read, so no valid value was evicted
        assertNull(expired)
        assertEquals(SECOND_VALUE, small.get(OTHER_KEY))
    }

    @Test
    fun `GIVEN the default size WHEN one value more than 50 is put THEN only the first is gone`() =
        runTest {
            // Given
            repeat(EXPECTED_MAX_ENTRIES) { cache.put(keyOf(it), it) }

            // When
            cache.put(OTHER_KEY, SECOND_VALUE)

            // Then
            val kept = (1 until EXPECTED_MAX_ENTRIES).map { cache.get(keyOf(it)) }
            assertNull(cache.get(keyOf(0)))
            assertEquals((1 until EXPECTED_MAX_ENTRIES).toList(), kept)
        }

    @Test
    fun `GIVEN a size of 0 WHEN a cache is created THEN it is rejected`() {
        // When / Then: a cache that could hold nothing would evict every value it is given
        assertFailsWith<IllegalArgumentException> {
            InMemoryCache<String, Int>(TTL, timeSource, maxEntries = 0)
        }
    }

    @Test
    fun `GIVEN a size of 1 WHEN two values are put THEN the last one is kept`() = runTest {
        // Given
        val single = InMemoryCache<String, Int>(TTL, timeSource, maxEntries = 1)
        single.put(KEY, FIRST_VALUE)

        // When
        single.put(OTHER_KEY, SECOND_VALUE)

        // Then
        assertNull(single.get(KEY))
        assertEquals(SECOND_VALUE, single.get(OTHER_KEY))
    }

    private fun keyOf(index: Int) = "$KEY$index"

    private companion object {
        val TTL = 5.minutes

        /** The 50 entries the docs state, pinned: changing the default must fail this test. */
        const val EXPECTED_MAX_ENTRIES = 50
        const val KEY = "from"
        const val OTHER_KEY = "lost"
        const val THIRD_KEY = "dark"
        const val FOURTH_KEY = "office"
        const val SMALL_SIZE = 3
        const val FIRST_VALUE = 1
        const val SECOND_VALUE = 2
        const val CONCURRENT_WRITES = 1_000
    }
}
