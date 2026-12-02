# Test — cache engine

`:core:architecture:data` · `TestTimeSource`, no real waits.

```kotlin
class InMemoryCacheTest {
    private val timeSource = TestTimeSource()
    private val cache = InMemoryCache<String, Int>(ttl = 5.minutes, timeSource = timeSource)

    @Test
    fun `GIVEN stored value WHEN read before ttl THEN returns it`() = runTest {
        cache.put("k", 1)
        timeSource += 4.minutes
        assertEquals(1, cache.get("k"))
    }

    @Test
    fun `GIVEN stored value WHEN read after ttl THEN returns null`() = runTest {
        cache.put("k", 1)
        timeSource += 5.minutes + 1.seconds
        assertNull(cache.get("k"))
    }
}
```
