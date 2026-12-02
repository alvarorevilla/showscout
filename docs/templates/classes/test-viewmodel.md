# Test — ViewModel

- **Location:** `:feature:shows:presentation` `src/test`
- `MainDispatcherRule(StandardTestDispatcher())`; fake with per-query delay for the cancellation test.

```kotlin
@get:Rule val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

@Test
fun `GIVEN typing fast WHEN debounce elapses THEN only last query searched`() = runTest {
    collectStates()
    vm.onQueryChange("g"); advanceTimeBy(100)
    vm.onQueryChange("gi"); advanceTimeBy(100)
    vm.onQueryChange("girls"); advanceUntilIdle()
    assertEquals(1, remote.callCount)
}

@Test
fun `GIVEN slow previous search WHEN new query THEN only latest results shown`() = runTest {
    remote.delays = mapOf("girls" to 1_000L, "gossip" to 100L)
    collectStates()
    vm.onQueryChange("girls"); advanceTimeBy(DEBOUNCE_MS + 500)
    vm.onQueryChange("gossip"); advanceUntilIdle()
    assertTrue(vm.uiState.value is SearchUiState.Success)
    assertEquals(listOf("girls"), remote.cancelledQueries)
}
```
