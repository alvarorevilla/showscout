# Test — use case

- **Location:** `:feature:shows:domain` `src/test`
- Fake repository; assert over `Outcome`. Names `GIVEN … WHEN … THEN …`.

```kotlin
@Test
fun `GIVEN repository returns shows WHEN invoke THEN returns them`() = runTest {
    repository.result = Outcome.Success(listOf(aShow))
    val result = useCase("girls")
    assertEquals(Outcome.Success(listOf(aShow)), result)
}

@Test
fun `GIVEN blank query WHEN invoke THEN returns empty without calling repository`() = runTest {
    val result = useCase("  ")
    assertEquals(Outcome.Success(emptyList<Show>()), result)
    assertTrue(repository.searchedQueries.isEmpty())
}
```
