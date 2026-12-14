# Test — Cache engine (`InMemoryCache`)

Location: `:core:architecture:data/src/test` · tools: JUnit4, coroutines-test (`runTest`), `kotlin.time.TestTimeSource`

## What it proves
The generic engine behind every cache data source ([in-memory cache](../archetype/in-memory-cache.md), [cache architecture](../../architecture/cache.md)):
- A value read **within the TTL** (5 minutes) is returned.
- A value read **at or after the TTL** is gone (expiry is checked on read; the boundary is exclusive: `elapsed < ttl`).
- Writing again **refreshes** the timestamp, so the TTL counts from the last write.
- **Keys are independent**: expiry or overwrite of one key never affects another.
- **Concurrent access** from many coroutines on several threads loses no writes and never throws (the `Mutex` guards the map).

## Why it is written this way
- **`TestTimeSource` instead of real waits**: the cache receives a `TimeSource.WithComparableMarks`, so the test moves time with `timeSource += 4.minutes`. A five-minute TTL is tested in microseconds, deterministically, with no flaky `sleep`.
- **Boundary values** (`4.minutes`, exactly `5.minutes`, `5.minutes + 1.seconds`) pin down the off-by-one behaviour of `<` instead of only "long before / long after".
- **The engine is tested once, generically** (`InMemoryCache<String, Int>`); cache data sources only delegate, so their behaviour is covered through the repository test ([test-repository](test-repository.md)).
- **Concurrency on `Dispatchers.Default`**: `runTest` runs on a single thread, which would never expose a race. The concurrent case switches to a real multi-threaded dispatcher so an unguarded `HashMap` would fail or lose entries.
- **Names** follow `` `GIVEN … WHEN … THEN …` `` with `// Given // When // Then` blocks.

## Template
```kotlin
class InMemoryCacheTest {
    private val timeSource = TestTimeSource()
    private val cache = InMemoryCache<String, Int>(ttl = 5.minutes, timeSource = timeSource)

    @Test
    fun `GIVEN stored value WHEN read before ttl THEN returns it`() = runTest {
        // Given
        cache.put(KEY, 1)
        timeSource += 4.minutes
        // When / Then
        assertEquals(1, cache.get(KEY))
    }

    @Test
    fun `GIVEN stored value WHEN read exactly at ttl THEN returns null`() = runTest {
        // Given
        cache.put(KEY, 1)
        timeSource += 5.minutes
        // When / Then
        assertNull(cache.get(KEY))
    }

    @Test
    fun `GIVEN stored value WHEN read after ttl THEN returns null`() = runTest {
        // Given
        cache.put(KEY, 1)
        timeSource += 5.minutes + 1.seconds
        // When / Then
        assertNull(cache.get(KEY))
    }

    @Test
    fun `GIVEN value rewritten WHEN read after original ttl THEN returns new value`() = runTest {
        // Given
        cache.put(KEY, 1)
        timeSource += 4.minutes
        cache.put(KEY, 2)
        // When
        timeSource += 4.minutes
        // Then
        assertEquals(2, cache.get(KEY))
    }

    @Test
    fun `GIVEN two keys WHEN one expires THEN the other is still valid`() = runTest {
        // Given
        cache.put(OLD_KEY, 1)
        timeSource += 3.minutes
        cache.put(NEW_KEY, 2)
        // When
        timeSource += 3.minutes
        // Then
        assertNull(cache.get(OLD_KEY))
        assertEquals(2, cache.get(NEW_KEY))
    }

    @Test
    fun `GIVEN missing key WHEN read THEN returns null`() = runTest {
        assertNull(cache.get(MISSING_KEY))
    }

    @Test
    fun `GIVEN a full cache WHEN a new value is put THEN the least recently used goes`() = runTest {
        // Given: room for two; KEY_A is read after KEY_B was stored
        val small = InMemoryCache<String, Int>(ttl = 5.minutes, timeSource = timeSource, maxEntries = 2)
        small.put(KEY_A, 1)
        small.put(KEY_B, 2)
        small.get(KEY_A)
        // When
        small.put(KEY, 3)
        // Then
        assertNull(small.get(KEY_B))
        assertEquals(1, small.get(KEY_A))
    }

    @Test
    fun `GIVEN many coroutines on several threads WHEN writing and reading THEN no write is lost`() = runTest {
        // When
        withContext(Dispatchers.Default) {
            (1..1_000).map { i -> launch { cache.put("$KEY$i", i); cache.get("$KEY$i") } }.joinAll()
        }
        // Then
        (1..1_000).forEach { i -> assertEquals(i, cache.get("$KEY$i")) }
    }

    private companion object {
        const val KEY = "k"
        const val OLD_KEY = "old"
        const val NEW_KEY = "new"
        const val MISSING_KEY = "missing"
        const val KEY_A = "a"
        const val KEY_B = "b"
    }
}
```

## Checklist of cases
- Hit within TTL returns the value.
- Read exactly at the TTL returns `null` (exclusive boundary).
- Read after the TTL returns `null`.
- Rewriting a key returns the new value and restarts its TTL.
- Keys expire independently.
- Missing key returns `null`.
- A full cache drops the least recently used entry (LRU, at most 50 by default).
- Concurrent writes and reads from many threads lose nothing and do not throw.
