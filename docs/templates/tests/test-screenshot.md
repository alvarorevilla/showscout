# Test — Screenshot (Roborazzi)

Location: `src/test` of `:core:designsystem` and `:feature:shows:presentation` · tools: JUnit 4, Robolectric, Roborazzi, Compose UI Test

## What it proves
That every design system component and every screen state looks as intended, in light and dark theme. A logic test can pass while the Error state shows white text on a white background; a screenshot test cannot.

## Why it is written this way
- **On the JVM, no emulator.** Robolectric renders Compose natively (`GraphicsMode.NATIVE`), so the tests run inside `testDebugUnitTest` in seconds. *Rejected:* emulator screenshot tests (slow, need a device).
- **Stateless screens.** `SearchScreen(state, onEvent)` receives a state, so each case is "build a state, capture". No ViewModel, no fakes.
- **One test per state and theme.** A failure names exactly which state changed.
- **References are committed.** The PR diff shows the image change; re-recording is a deliberate step.
- **Real posters, never downloaded.** Put the posters in `src/test/resources/posters/`, use their paths as the image URLs of the test data and pass them to `captureScout(posters = …)`, which puts them in Coil's memory cache before the first frame (see `ScreenshotShows` in shows presentation). Keep one case without a poster so the placeholder stays covered. *Rejected:* placeholders everywhere (the references, and the README, show no image) and generated posters (do not look like the app).
- **Same tool as Now in Android**, Google's reference app.

## Template
```kotlin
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
    fun `GIVEN HighlyRated WHEN rendered THEN matches the reference`() =
        capture(HIGHLY_RATED, SearchState(content = SearchContent.HighlyRated(ROWS)))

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
    fun `GIVEN Error WHEN rendered THEN matches the reference`() = capture(
        ERROR,
        SearchState(query = QUERY, content = SearchContent.Error(DataError.Network))
    )

    @Test
    fun `GIVEN Success WHEN rendered THEN matches the reference`() =
        capture(SUCCESS, SearchState(query = QUERY, content = SearchContent.Success(ROWS)))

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
        private const val QUERY = "from"
        private const val ONE_CHARACTER = "f"
        private const val NO_RESULTS_QUERY = "zzzz"
        // … row fixtures
    }
}
```
Shared setup lives in the design system's test fixtures (`testImplementation(testFixtures(projects.core.designsystem))`):
`captureScout` fixes the theme (light or dark), freezes the clock half a shimmer sweep in and saves
`src/test/screenshots/<name>_<light|dark>.png`; `ScoutScreenshots` holds the device, the theme parameter and the
themes. `Capture.Component` crops to the component on a padded surface; `Capture.Screen` captures the whole root.

## Checklist of cases
- Search: HighlyRated (and its empty hint), TooShort, Loading (skeleton), Empty, Error, Success — light and dark.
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
