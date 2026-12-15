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
- **JSON fixtures in `src/androidTest/assets`**: real TVMaze payloads (`search_from.json`, `search_lost.json`, `show_54723.json`, `show_169.json`, `shows_page_0.json`) keep the test deterministic and offline, and also verify DTO parsing against real data.
- **`waitUntil…` instead of sleeps**: Compose waits for the UI condition, which absorbs debounce and network latency without fixed delays.
- **Wait for the first rows**: a lazy list composes only the rows on screen, so a row further down is missing on a small screen. Check the first rows of a result, or scroll to the row.
- **Request assertions** (the rule's recorded `requests`, in order) prove that Retry really hit the network again with the same query.
- **Names** use underscores (`GIVEN_…_WHEN_…_THEN_…`) because instrumented test names cannot contain spaces on older Android runtimes; bodies use `// Given // When // Then`.
- **One recording dispatcher, installed by the rule before the activity starts:** the start screen asks for the
  index page as the activity launches, before the test body runs, so the rule answers it (`startScreen`) and records
  every request; each test sets only `answer` (by query, id, attempt number), so slow answers can be simulated on
  purpose. Tests wait for the index request before typing, so typing never races the start screen.
- **A replaced search is proven with a latch, not by the end state:** the server holds the old search until the new
  results are on screen, then releases it, and `assertFailsWith<ComposeTimeoutException>` checks that its results
  never appear. A final-screen check alone would also pass with a pipeline that waits for the old search
  (`flatMapConcat`), and a sleep would depend on the phone's speed. The wait for the new results (5 s) stays below
  OkHttp's 10 s read timeout, so a held request cannot time out and free a non-canceling pipeline in time. That the
  request itself is cancelled is proven on the JVM (`SearchCancellationTest`, `ShowRemoteDataSourceImplTest`).
- **Fixtures without posters:** real TVMaze responses with `image` removed, so the test never reaches the internet.
- **Cleartext to localhost only, debug builds only** (`src/debug` network security config): MockWebServer speaks
  plain http on the phone; release stays HTTPS only (owner decision).
- **`junit4.v2.createAndroidComposeRule`** (the v1 rule is deprecated and the build treats warnings as errors).
- See [testing conventions](../../conventions/testing.md).

## Template
```kotlin
// :app · MockWebServerRule.kt
/** The start screen's request: the index page, sent as soon as the activity starts. */
internal const val INDEX_TARGET = "/shows?page=0"
private const val NOT_FOUND_CODE = 404

/**
 * A fresh MockWebServer per test, started before the activity triggers injection (rule order)
 * and closed afterwards, so responses and recorded requests never leak between tests.
 *
 * One recording dispatcher is installed before the server starts, so the start screen's request,
 * sent as the activity launches and before the test body runs, is always answered ([startScreen])
 * and recorded. Every other request goes to [answer], which each test sets before it acts.
 * *Rejected:* each test installing its own dispatcher in its body: the start screen's request could
 * arrive first and wait in the default queue, so it could be missed or recorded late.
 */
class MockWebServerRule(private val startScreen: () -> MockResponse) : ExternalResource() {
    val server = MockWebServer()

    /** Answers every request but the start screen's; a 404 until the test sets it. */
    @Volatile
    var answer: (target: String) -> MockResponse = {
        MockResponse.Builder().code(NOT_FOUND_CODE).build()
    }

    private val targets = mutableListOf<String>()

    /** Every request target the server received, in order. */
    val requests: List<String>
        get() = synchronized(targets) { targets.toList() }

    override fun before() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val target = request.target
                synchronized(targets) { targets += target }
                return if (target == INDEX_TARGET) startScreen() else answer(target)
            }
        }
        server.start()
        current = this
    }

    override fun after() {
        server.close()
        // Fails fast if a later test ever reads it before its own server starts.
        current = null
    }

    companion object {
        /** Read by [TestBaseUrlModule] when Hilt builds the graph for the running test. */
        var current: MockWebServerRule? = null
            private set
    }
}

/** Reads a real TVMaze response stored in `src/androidTest/assets`. */
internal fun fixture(name: String): String =
    InstrumentationRegistry.getInstrumentation().context.assets.open(name).bufferedReader().use {
        it.readText()
    }

// :app · TestBaseUrlModule.kt
private const val ROOT_PATH = "/"
private const val NO_SERVER = "MockWebServerRule must run before the activity (rule order 1)"

/** Replaces only the base URL: every other binding of the app stays real. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [BaseUrlModule::class])
internal object TestBaseUrlModule {
    @Provides
    @BaseUrl
    fun provideBaseUrl(): String = checkNotNull(MockWebServerRule.current) {
        NO_SERVER
    }.server.url(ROOT_PATH).toString()
}

// :app · SearchToDetailTest.kt
/**
 * The app as in production (Hilt graph, Retrofit, DTOs, mappers, cache, ViewModels, navigation,
 * Compose), with MockWebServer serving real TVMaze responses as the only fake. Not covered: the
 * app's image loader (HiltTestApplication replaces ShowScoutApplication; the fixtures have no
 * posters, so the image preloader returns at once). Names use underscores: instrumented test names
 * cannot have spaces.
 */
@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
internal class SearchToDetailTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // Before the activity: injection reads the server's URL, and the start screen asks at once.
    @get:Rule(order = 1)
    val serverRule = MockWebServerRule(startScreen = { ok(INDEX_FIXTURE) })

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<MainActivity>()

    /**
     * Answers search by query and detail by id (the rule answers the start screen with page 0),
     * then waits for the start screen's request, so typing never races it.
     */
    private fun serve(answer: (String) -> MockResponse) {
        serverRule.answer = answer
        composeRule.waitUntil(TIMEOUT_MS) { INDEX_TARGET in recorded() }
    }

    private fun recorded() = serverRule.requests

    private fun ok(fixtureName: String) = MockResponse.Builder().body(fixture(fixtureName)).build()

    /** Replaces the whole query in one step, so no intermediate empty query is searched. */
    private fun search(query: String) =
        composeRule.onNodeWithTag(SearchTestTags.FIELD).performTextReplacement(query)

    @Test
    fun GIVEN_launch_WHEN_shown_THEN_highly_rated_shows_and_a_tap_opens_one() {
        // Given
        serve { target ->
            if (target == HIGHLY_RATED_DETAIL_TARGET) ok(HIGHLY_RATED_DETAIL_FIXTURE) else NOT_FOUND
        }

        // When
        composeRule.waitUntilExactlyOneExists(
            hasTestTag(SearchTestTags.HIGHLY_RATED_HEADING),
            TIMEOUT_MS
        )

        // Then: Breaking Bad (9.2) is listed; Utopia, without a rating, is left out
        composeRule.onNodeWithText(BREAKING_BAD).assertExists()
        composeRule.onNodeWithText(UTOPIA).assertDoesNotExist()

        // When: the first row, on screen whatever its size
        composeRule.onNodeWithText(BREAKING_BAD).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTestTags.NAME), TIMEOUT_MS)
        composeRule.onNodeWithTag(DetailTestTags.NAME).assertTextEquals(BREAKING_BAD)
        assertEquals(listOf(INDEX_TARGET, HIGHLY_RATED_DETAIL_TARGET), recorded())
    }

    @Test
    fun GIVEN_results_WHEN_a_row_is_tapped_THEN_its_detail_and_back_shows_the_results() {
        // Given
        serve { target ->
            when (target) {
                FROM_TARGET -> ok(FROM_FIXTURE)
                DETAIL_TARGET -> ok(DETAIL_FIXTURE)
                else -> NOT_FOUND
            }
        }

        // When
        search(FROM_QUERY)
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        composeRule.onNodeWithText(FROM).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasTestTag(DetailTestTags.NAME), TIMEOUT_MS)
        composeRule.onNodeWithTag(DetailTestTags.NAME).assertTextEquals(FROM)
        assertEquals(listOf(INDEX_TARGET, FROM_TARGET, DETAIL_TARGET), recorded())

        // When: back
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

        // Then: the results are still there, without a new request. The detail is gone first: its
        // name is "FROM" too, so it must not be the node found.
        composeRule.waitUntilDoesNotExist(hasTestTag(DetailTestTags.NAME), TIMEOUT_MS)
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        assertEquals(listOf(INDEX_TARGET, FROM_TARGET, DETAIL_TARGET), recorded())
    }

    @Test
    fun GIVEN_a_server_error_WHEN_Retry_THEN_the_same_request_and_the_results() {
        // Given
        val attempts = AtomicInteger()
        serve { target ->
            val firstFromRequest = target == FROM_TARGET && attempts.getAndIncrement() == 0
            if (firstFromRequest) {
                SERVER_ERROR
            } else {
                ok(FROM_FIXTURE)
            }
        }
        search(FROM_QUERY)
        val retry = composeRule.activity.getString(CoreUiR.string.action_retry)
        composeRule.waitUntilExactlyOneExists(hasText(retry), TIMEOUT_MS)

        // When
        composeRule.onNodeWithText(retry).performClick()

        // Then
        composeRule.waitUntilExactlyOneExists(hasText(FROM), TIMEOUT_MS)
        assertEquals(listOf(INDEX_TARGET, FROM_TARGET, FROM_TARGET), recorded())
    }

    @Test
    fun GIVEN_a_slow_search_WHEN_a_new_query_THEN_only_its_results_ever_show() {
        // Given: "from" is held by the server until the test releases it; "lost" answers at once.
        // A latch, not a sleep: deterministic on any phone, however slow.
        val releaseFrom = CountDownLatch(1)
        serve { target ->
            when (target) {
                FROM_TARGET -> {
                    releaseFrom.await(HELD_ANSWER_MAX_S, TimeUnit.SECONDS)
                    ok(FROM_FIXTURE)
                }

                LOST_TARGET -> ok(LOST_FIXTURE)

                else -> NOT_FOUND
            }
        }
        search(FROM_QUERY)
        composeRule.waitUntil(TIMEOUT_MS) { FROM_TARGET in recorded() }

        try {
            // When
            search(LOST_QUERY)

            // Then: the new results appear while "from" is still held, so it was not waited for.
            // Their first row: lower rows are not composed on a small screen (API 30 emulator).
            composeRule.waitUntilAtLeastOneExists(hasText(LOST), NEW_RESULTS_TIMEOUT_MS)
        } finally {
            releaseFrom.countDown()
        }

        // Then: once "from" is answered, its results never replace the new ones. That its request
        // is cancelled is proven on the JVM (SearchCancellationTest, ShowRemoteDataSourceImplTest).
        assertFailsWith<ComposeTimeoutException> {
            composeRule.waitUntilAtLeastOneExists(hasText(FROM), STALE_WINDOW_MS)
        }
        composeRule.onAllNodesWithText(LOST).onFirst().assertExists()
    }

    private companion object {
        const val FROM_FIXTURE = "search_from.json"
        const val LOST_FIXTURE = "search_lost.json"
        const val DETAIL_FIXTURE = "show_54723.json"

        /** Breaking Bad's detail: the start screen's first row, the one its test opens. */
        const val HIGHLY_RATED_DETAIL_FIXTURE = "show_169.json"
        const val INDEX_FIXTURE = "shows_page_0.json"
        const val BREAKING_BAD = "Breaking Bad"
        const val UTOPIA = "Utopia"
        const val FROM_QUERY = "from"
        const val LOST_QUERY = "lost"
        const val FROM_TARGET = "/search/shows?q=from"
        const val LOST_TARGET = "/search/shows?q=lost"
        const val DETAIL_TARGET = "/shows/54723"
        const val HIGHLY_RATED_DETAIL_TARGET = "/shows/169"

        /**
         * First "from" result, named in capitals: on screen whatever its size, and only in those
         * results (not on the start screen nor in the "lost" results; the other "from" names, such
         * as "From Darkness", differ as a whole text).
         */
        const val FROM = "FROM"

        /** Name of the first "lost" result (three shows share it). */
        const val LOST = "Lost"
        const val TIMEOUT_MS = 10_000L

        /**
         * Must stay well below OkHttp's 10 s read timeout: a held "from" request that is not
         * cancelled fails at 10 s and frees the queue, so waiting longer would let a non-canceling
         * pipeline pass.
         */
        const val NEW_RESULTS_TIMEOUT_MS = 5_000L

        /**
         * Upper bound for a held answer, so a failing test never blocks a server thread forever.
         */
        const val HELD_ANSWER_MAX_S = 30L

        /** How long a stale result would need to show up after "from" is released. */
        const val STALE_WINDOW_MS = 3_000L
        const val SERVER_ERROR_CODE = 500
        const val NOT_FOUND_CODE = 404
        val SERVER_ERROR: MockResponse = MockResponse.Builder().code(SERVER_ERROR_CODE).build()
        val NOT_FOUND: MockResponse = MockResponse.Builder().code(NOT_FOUND_CODE).build()
    }
}
```

## Checklist of cases
- Launch: the highly rated list first (`/shows?page=0`), a tap opens its detail.
- Search → list shows fixture results → tap → detail shows the selected show (request by id only, `/shows/54723`);
  Back shows the results again.
- Server error (5xx) → Error state with Retry; Retry → the same request sent again → results shown.
- A slow search replaced by a new query → only the new results ever show.
- Every test starts with a fresh MockWebServer and sets its own `answer`; requests are asserted in order.
- No real network and no fixed sleeps; all waits are UI conditions.
