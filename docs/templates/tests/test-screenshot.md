# Test — Screenshot (Roborazzi)

Location: `src/test` of `:core:designsystem` and `:feature:shows:presentation` · tools: JUnit 4, Robolectric, Roborazzi, Compose UI Test

## What it proves
That every design system component and every screen state looks as intended, in light and dark theme. A logic test can pass while the Error state shows white text on a white background; a screenshot test cannot.

## Why it is written this way
- **On the JVM, no emulator.** Robolectric renders Compose natively (`GraphicsMode.NATIVE`), so the tests run inside `testDebugUnitTest` in seconds. Rejected: emulator screenshot tests (slow, need a device).
- **Stateless screens.** `SearchScreen(state, onEvent)` receives a state, so each case is "build a state, capture". No ViewModel, no fakes.
- **One test per state and theme.** A failure names exactly which state changed.
- **References are committed.** The PR diff shows the image change; re-recording is a deliberate step.
- **Same tool as Now in Android**, Google's reference app.

## Template
```kotlin
/** Fixed device: deterministic output. */
private const val DEVICE_QUALIFIERS = "w411dp-h891dp-xxhdpi"

/**
 * Visual regression tests for [SearchScreen]: one reference image per content state and theme.
 *
 * Re-record with `./gradlew recordRoborazziDebug` only after an intended visual change, and review
 * the image diff in the PR.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = DEVICE_QUALIFIERS)
class SearchScreenScreenshotTest {

    @get:Rule val composeRule = createComposeRule()

    @Test
    fun `GIVEN error state WHEN rendered in dark theme THEN matches reference`() {
        // Given
        val state = SearchState(query = QUERY, content = SearchContent.Error(DataError.Network))

        // When
        composeRule.setContent {
            ScoutTheme(darkTheme = true, dynamicColor = false) { // fixed palette: no device colors
                SearchScreen(state = state, onEvent = {})
            }
        }

        // Then
        composeRule.onRoot().captureRoboImage(SEARCH_ERROR_DARK_PATH)
    }

    private companion object {
        const val QUERY = "girls"
        const val SEARCH_ERROR_DARK_PATH = "src/test/screenshots/search_error_dark.png"
    }
}
```
Verify the exact Roborazzi/Robolectric API names against the resolved versions on first sync.

## Checklist of cases
- Search: Idle, Loading (skeleton), Empty, Error, Success — light and dark.
- Detail: Loading, Error, Success with all fields — light and dark.
- Each `Scout*` component: default and disabled/variant states — light and dark.

## Notes
- Light and dark come from one test class run twice with `ParameterizedRobolectricTestRunner` (`dark={0}`), so every
  case is written once.
- Infinite animations (the skeleton shimmer): set `composeRule.mainClock.autoAdvance = false` before `setContent`, so
  the capture is the first frame and never flaky.
- Components are captured on a tagged `Surface` (their own size); screen states with `onRoot()` (full screen).

## Pitfalls
- Dynamic color enabled in tests: output depends on the machine. Always `dynamicColor = false`.
- Loading real images: use the placeholder; network is not available.
- Re-recording to "make it pass" without looking at the diff.
