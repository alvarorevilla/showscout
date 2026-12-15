# Test — Screenshot (Roborazzi)

Location: `src/test` of `:core:designsystem`, `:core:ui`, `:feature:shows:presentation` and `:feature:settings:presentation` · tools: JUnit 4, Robolectric, Roborazzi, Compose UI Test

## What it proves
That every design system component and every screen state looks as intended, in light and dark theme. A logic test can pass while the Error state shows white text on a white background; a screenshot test cannot.

## Why it is written this way
- **On the JVM, no emulator.** Robolectric renders Compose natively (`GraphicsMode.NATIVE`), so the tests run inside `testDebugUnitTest` in seconds. *Rejected:* emulator screenshot tests (slow, need a device).
- **Stateless screens.** `SearchScreen(state, onEvent)` receives a state, so each case is "build a state, capture". No ViewModel, no fakes.
- **One test per state and theme.** A failure names exactly which state changed.
- **References are committed.** The PR diff shows the image change; re-recording is a deliberate step.
- **Real posters, never downloaded.** Put the posters in `src/test/resources/posters/`, use their paths as the image URLs of the test data and pass them to `captureScout(posters = …)`, which puts them in Coil's memory cache before the first frame (see `ScreenshotShows` in shows presentation). Keep one case without a poster so the placeholder stays covered. *Rejected:* placeholders everywhere (the references, and the README, show no image) and generated posters (do not look like the app).

## Template
```kotlin
// :feature:shows:presentation · SearchScreenScreenshotTest.kt
/**
 * One reference per search state, light and dark. The start screen and the results use real TVMaze
 * data and posters ([ScreenshotShows], as in the README); the rows' edge cases (no rating, genres
 * or poster, a name too long) and the results at 200 % font have their own reference.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS)
class SearchScreenScreenshotTest(private val darkTheme: Boolean) {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `GIVEN no rated shows WHEN rendered THEN matches the reference`() =
        capture(HIGHLY_RATED_EMPTY, SearchState(content = SearchContent.HighlyRated(emptyList())))

    @Test
    fun `GIVEN HighlyRated WHEN rendered THEN matches the reference`() = capture(
        HIGHLY_RATED,
        SearchState(content = SearchContent.HighlyRated(ScreenshotShows.HIGHLY_RATED))
    )

    @Test
    fun `GIVEN TooShort WHEN rendered THEN matches the reference`() =
        capture(TOO_SHORT, SearchState(query = ONE_CHARACTER, content = SearchContent.TooShort))

    @Test
    fun `GIVEN Loading WHEN rendered THEN matches the reference`() =
        capture(LOADING, SearchState(query = QUERY, content = SearchContent.Loading))

    @Test
    fun `GIVEN Empty WHEN rendered THEN matches the reference`() = capture(
        EMPTY,
        SearchState(query = NO_RESULTS_QUERY, content = SearchContent.Empty(NO_RESULTS_QUERY))
    )

    @Test
    fun `GIVEN a network error while offline WHEN rendered THEN matches the reference`() = capture(
        ERROR,
        SearchState(
            query = QUERY,
            content = SearchContent.Error(DataError.Network),
            isOffline = true
        )
    )

    @Test
    fun `GIVEN Success WHEN rendered THEN matches the reference`() = capture(
        SUCCESS,
        SearchState(
            query = QUERY,
            content = SearchContent.Success(ScreenshotShows.DARK_RESULTS)
        )
    )

    @Test
    @Config(qualifiers = ScoutScreenshots.DEVICE_QUALIFIERS, fontScale = LARGE_FONT)
    fun `GIVEN Success at 200 percent font WHEN rendered THEN each subtitle wraps, not cut`() =
        capture(
            SUCCESS_LARGE_FONT,
            SearchState(
                query = QUERY,
                content = SearchContent.Success(ScreenshotShows.DARK_RESULTS)
            )
        )

    @Test
    fun `GIVEN rows missing optional fields WHEN rendered THEN matches the reference`() =
        capture(EDGE_CASES, SearchState(query = FROM_QUERY, content = SearchContent.Success(ROWS)))

    private fun capture(name: String, state: SearchState) =
        composeRule.captureScout(name, darkTheme, Capture.Screen, ScreenshotShows.POSTERS) {
            SearchScreen(query = TextFieldState(state.query), state = state, onEvent = {})
        }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = ScoutScreenshots.THEME_PARAMETER)
        fun themes() = ScoutScreenshots.THEMES

        private const val HIGHLY_RATED_EMPTY = "search_highly_rated_empty"
        private const val HIGHLY_RATED = "search_highly_rated"
        private const val TOO_SHORT = "search_too_short"
        private const val LOADING = "search_loading"
        private const val EMPTY = "search_empty"
        private const val ERROR = "search_error"
        private const val SUCCESS = "search_success"
        private const val SUCCESS_LARGE_FONT = "search_success_font_200"
        private const val LARGE_FONT = 2.0f
        private const val QUERY = ScreenshotShows.DARK_QUERY
        private const val FROM_QUERY = "from"
        private const val EDGE_CASES = "search_rows_edge_cases"
        private const val ONE_CHARACTER = "f"
        private const val NO_RESULTS_QUERY = "zzzz"
        private const val FROM = "FROM"
        private const val STRANGERS = "Strangers from Hell"
        private const val FROM_SCRATCH = "From Scratch"
        private const val PICTURES_FROM = "Pictures from..."
        private const val LONG_NAME = "A show with a name too long for one line of the list"
        private const val DRAMA = "Drama"
        private const val COMEDY = "Comedy"
        private const val HORROR = "Horror"
        private const val THRILLER = "Thriller"
        private const val FAMILY = "Family"
        private const val MYSTERY = "Mystery"
        private const val SCIENCE_FICTION = "Science-Fiction"
        private const val FROM_RATING = 7.8
        private const val STRANGERS_RATING = 7.7
        private const val LONG_RATING = 5.4

        /**
         * Full row, no rating, no genres, nothing optional, no poster, and text that must
         * ellipsize.
         */
        private val ROWS = listOf(
            ShowUiModel(
                54723,
                FROM,
                year = 2022,
                genres = listOf(DRAMA, HORROR, SCIENCE_FICTION),
                FROM_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                id = 40651,
                name = STRANGERS,
                year = 2019,
                genres = listOf(DRAMA, THRILLER, MYSTERY),
                rating = STRANGERS_RATING,
                posterUrl = null
            ),
            ShowUiModel(
                59029,
                FROM_SCRATCH,
                year = 2020,
                genres = emptyList(),
                rating = null,
                posterUrl = null
            ),
            ShowUiModel(
                62698,
                PICTURES_FROM,
                year = null,
                genres = emptyList(),
                rating = null,
                posterUrl = null
            ),
            ShowUiModel(
                id = 37989,
                name = LONG_NAME,
                year = 2020,
                genres = listOf(COMEDY, DRAMA, FAMILY, MYSTERY, SCIENCE_FICTION),
                rating = LONG_RATING,
                posterUrl = null
            )
        )
    }
}

// :core:designsystem · ScoutScreenshots.kt
private const val DIR = "src/test/screenshots/"
private const val PNG = ".png"
private const val LIGHT = "_light"
private const val DARK = "_dark"
private const val CAPTURED = "captured"
private const val SHIMMER_HALF_SWEEP_MS = 600L
private val ComponentPadding = 8.dp

/**
 * Shared setup of the screenshot tests: one fixed device, light and dark, and the capture itself.
 * Every screenshot test is a `ParameterizedRobolectricTestRunner` over [THEMES].
 */
object ScoutScreenshots {
    /** Fixed device: deterministic output. */
    const val DEVICE_QUALIFIERS: String = "w411dp-h891dp-xxhdpi"

    /** Parameter name shown in the test report. */
    const val THEME_PARAMETER: String = "dark={0}"

    /** Light, then dark. */
    val THEMES: List<Array<Any>> = listOf(arrayOf(false), arrayOf(true))
}

/**
 * Renders [content] in `ScoutTheme` (light or dark, fixed by [darkTheme]: never the machine's
 * setting), freezes the clock half a shimmer sweep in for both capture modes (deterministic, and
 * the highlight is visible; screens without animations are unaffected), puts the [posters] (test
 * resource paths, used as image URLs by the test data) in the memory cache of an image loader set
 * for this capture, and saves `src/test/screenshots/<name>_<light|dark>.png`. Coil's loader is
 * process-wide, so it is reset after the capture: no later test in the JVM inherits it.
 * Re-record with `recordRoborazziDebug` only after an intended visual change.
 */
@OptIn(DelicateCoilApi::class) // SingletonImageLoader.reset
fun ComposeContentTestRule.captureScout(
    name: String,
    darkTheme: Boolean,
    capture: Capture = Capture.Screen,
    posters: List<String> = emptyList(),
    content: @Composable () -> Unit
) {
    mainClock.autoAdvance = false
    // Before the first image is composed, so posters draw on the first frame.
    ScoutPosters.seed(ApplicationProvider.getApplicationContext(), posters)
    try {
        setContent {
            ScoutTheme(darkTheme = darkTheme) {
                when (capture) {
                    Capture.Component -> Surface(Modifier.testTag(CAPTURED)) {
                        Column(Modifier.padding(ComponentPadding)) { content() }
                    }

                    Capture.Screen -> Surface { content() }
                }
            }
        }
        mainClock.advanceTimeBy(SHIMMER_HALF_SWEEP_MS)
        val node = if (capture == Capture.Component) onNodeWithTag(CAPTURED) else onRoot()
        node.captureRoboImage("$DIR$name${if (darkTheme) DARK else LIGHT}$PNG")
    } finally {
        // The capture's loader is process-wide: the next test in this JVM starts without it.
        SingletonImageLoader.reset()
    }
}

// :core:designsystem · Capture.kt
/** What is captured: a component at its own size, or the whole screen. */
enum class Capture { Component, Screen }
```
Shared setup lives in the design system's test fixtures (`testImplementation(testFixtures(projects.core.designsystem))`):
`captureScout` fixes the theme (light or dark), freezes the clock half a shimmer sweep in and saves
`src/test/screenshots/<name>_<light|dark>.png`; `ScoutScreenshots` holds the device, the theme parameter and the
themes. `Capture.Component` crops to the component on a padded surface; `Capture.Screen` captures the whole root.

## Checklist of cases
- Search: HighlyRated (and its empty hint), TooShort, Loading (skeleton), Empty, Error (network, offline), Success,
  Success at 200 % font, rows missing optional fields — light and dark.
- Detail: Loading, Error, Success with all fields — light and dark.
- Each `Scout*` component: default and disabled/variant states — light and dark.

## Notes
- Light and dark come from one test class run twice with `ParameterizedRobolectricTestRunner` (`dark={0}`), so every
  case is written once.
- Infinite animations (the skeleton shimmer): set `composeRule.mainClock.autoAdvance = false` before `setContent`, so
  the capture is the first frame and never flaky.
- Components are captured on a tagged `Surface` (their own size); screen states with `onRoot()` (full screen).

## Pitfalls
- Theme following the machine: pass `darkTheme` explicitly so the output never depends on it.
- Downloading images: use the posters in `src/test/resources` (`captureScout(posters = …)`); there is no network.
- Re-recording to "make it pass" without looking at the diff.
