# Test — E2E (connected phone + MockWebServer)

Location: `:app/src/androidTest` · tools: JUnit4, Hilt testing (`@HiltAndroidTest`, `@TestInstallIn`), Compose UI test, MockWebServer, custom runner using `HiltTestApplication`

## What it proves
The whole app, wired by Hilt exactly as in production, behaves correctly end to end:
- **Search → list → detail**: typing a query shows the results from the TVMaze search response, and tapping a row opens the detail screen for that id.
- **Error + Retry**: a server error shows the Error state with Retry; tapping Retry re-runs the same query and the results appear.
- The real Retrofit, kotlinx.serialization DTOs, mappers, repository, cache, ViewModel, navigation and Compose UI are all exercised; only the host is different.

## Why it is written this way
- **`@TestInstallIn` replaces only `BaseUrlModule`**: the base URL is its own `@BaseUrl` binding ([DI module](../classes/di-module.md)) precisely so the test can point Retrofit to a local server while every other binding stays real.
- **One MockWebServer per test**: `MockWebServerRule` starts a fresh server before the activity launches and shuts it down afterwards, so responses and recorded requests never leak between tests. Hilt builds a new component per test, so the base URL provider reads the current server.
- **Rule order**: Hilt (0) → server (1) → Compose (2). The server must exist before the activity triggers injection.
- **JSON fixtures in `src/androidTest/assets`**: real TVMaze payloads (`search_shows.json`, `show_139.json`) keep the test deterministic and offline, and also verify DTO parsing against real data.
- **`waitUntil…` instead of sleeps**: Compose waits for the UI condition, which absorbs debounce and network latency without fixed delays.
- **Request assertions** (`takeRequest().path`) prove that Retry really hit the network again with the same query.
- **Names** use underscores (`GIVEN_…_WHEN_…_THEN_…`) because instrumented test names cannot contain spaces on older Android runtimes; bodies use `// Given // When // Then`.
- See [testing conventions](../../conventions/testing.md). Verify the exact MockWebServer API against the OkHttp version in the catalog.

## Template
```kotlin
class MockWebServerRule : ExternalResource() {
    lateinit var server: MockWebServer; private set
    override fun before() { server = MockWebServer().apply { start() }; current = this }
    override fun after() = server.shutdown()
    fun enqueue(code: Int = 200, fixture: String? = null) = server.enqueue(
        MockResponse().setResponseCode(code).apply { fixture?.let { setBody(readAsset(it)) } },
    )
    companion object { lateinit var current: MockWebServerRule }
}

private fun readAsset(name: String): String =
    InstrumentationRegistry.getInstrumentation().context.assets.open(name)
        .bufferedReader().use { it.readText() }

private const val ROOT_PATH = "/"

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BaseUrlModule::class])
object TestBaseUrlModule {
    @Provides @BaseUrl
    fun provideBaseUrl(): String = MockWebServerRule.current.server.url(ROOT_PATH).toString()
}

@HiltAndroidTest
class SearchToDetailTest {
    @get:Rule(order = 0) val hiltRule = HiltAndroidRule(this)
    @get:Rule(order = 1) val serverRule = MockWebServerRule()
    @get:Rule(order = 2) val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun GIVEN_results_WHEN_user_searches_and_taps_THEN_detail_is_shown() {
        // Given
        serverRule.enqueue(fixture = SEARCH_FIXTURE)
        serverRule.enqueue(fixture = DETAIL_FIXTURE)
        // When
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextInput(QUERY)
        composeRule.waitUntilExactlyOneExists(hasText(SHOW_NAME), timeoutMillis = 5_000)
        composeRule.onNodeWithText(SHOW_NAME).performClick()
        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTestTags.TITLE))
        composeRule.onNodeWithTag(DetailTestTags.TITLE).assertTextEquals(SHOW_NAME)
        val paths = List(2) { serverRule.server.takeRequest(1, SECONDS)?.path }
        assertEquals(DETAIL_PATH, paths[1])
    }

    @Test
    fun GIVEN_server_error_WHEN_user_taps_retry_THEN_results_are_shown() {
        // Given
        serverRule.enqueue(code = 500)
        serverRule.enqueue(fixture = SEARCH_FIXTURE)
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextInput(QUERY)
        composeRule.waitUntilExactlyOneExists(
            hasTestTag(SearchTestTags.RETRY),
            timeoutMillis = 5_000,
        )
        // When
        composeRule.onNodeWithTag(SearchTestTags.RETRY).performClick()
        // Then
        composeRule.waitUntilExactlyOneExists(hasText(SHOW_NAME), timeoutMillis = 5_000)
        val paths = List(2) { serverRule.server.takeRequest(1, SECONDS)?.path }
        assertEquals(paths[0], paths[1])
        assertEquals(2, serverRule.server.requestCount)
    }

    private companion object {
        const val SEARCH_FIXTURE = "search_shows.json"
        const val DETAIL_FIXTURE = "show_139.json"
        const val QUERY = "girls"
        const val SHOW_NAME = "Girls" // name of show 139 in the fixtures
        const val DETAIL_PATH = "/shows/139"
    }
}
```

## Checklist of cases
- Happy path: search → list shows fixture results → tap → detail shows the selected show.
- Detail request uses only the id (`/shows/139`).
- Server error (5xx) → Error state with Retry visible.
- Retry → same request sent again → results shown.
- Every test starts with a fresh MockWebServer and enqueues its own fixtures.
- No real network and no fixed sleeps; all waits are UI conditions.
