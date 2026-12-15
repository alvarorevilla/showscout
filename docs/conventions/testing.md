# Conventions — testing

## Summary
TDD with fast, deterministic unit tests at the base and a few E2E flows on the connected phone at the top.
Stack: JUnit 4 with `kotlin.test` assertions, MockK, kotlinx-coroutines-test, Turbine; Roborazzi + Robolectric for screenshot tests; Compose UI Test + MockWebServer for E2E. Fakes over mocks; virtual time over real waits.

## Commands
```
./gradlew testDebugUnitTest                      # all unit tests
./gradlew testDebugUnitTest koverVerify koverHtmlReport   # unit tests + coverage rule (≥ 80 %) + report
./gradlew testDebugUnitTest -Proborazzi.test.verify=true   # also compare screenshots with the references
./gradlew recordRoborazziDebug                   # re-record references after an intended visual change
./gradlew connectedDebugAndroidTest              # E2E, on the connected phone
```

## Test pyramid
```
            ▲  E2E (phone + MockWebServer)         search → detail, error + Retry, cancellation, theme
           ▲▲  Screenshot tests (Roborazzi, JVM)    Scout* components, every screen state, light/dark
           ▲▲  ViewModel tests                      pipeline, reducer, effects
         ▲▲▲▲  Repository + cache tests             cache-first, TTL, failures
       ▲▲▲▲▲▲  Use case, mapper, safeCall tests     rules, mapping, error mapping
```

## Which test proves which requirement
| Requirement | Test | Module |
|---|---|---|
| Search returns results | `SearchShowsUseCaseTest`, `SearchViewModelTest` | domain, presentation |
| Query < 2 chars does not call the API (it cannot become a `SearchQuery`) | `SearchQueryTest`, `SearchViewModelTest` "GIVEN one character WHEN searched THEN TooShort and no request" | domain, presentation |
| Debounce: only the last typed query is searched | `SearchViewModelTest` "fast typing" | presentation |
| New query cancels the previous at the keystroke; stale results never shown | `SearchLoadPlannerTest` (the planner alone: debounce for typed text only, Search and Retry at once, each load canceling the previous, in the call, and its buffered answers dropped); `SearchCancellationTest` and `SearchImmediateMainTest` (keystroke, keyboard Search, Retry, reconnection, reducer guard, an answer arriving before the field's apply; cancellation asserted on `cancelledQueries`); `SearchFuzzTest` (random typing, waits, Retry, Search, reconnections and failures over 256 fixed seeds, queued and eager main: every state belongs to the field, no superseded request completes, not even at the instant of a Retry, the final content is the field's); `SearchFollowOrderTest` (queued and eager main, answers with and without suspension: a cleared field, Search before the apply, a restored text); `SearchScreenTest` (the screen withholds content that is not the field's text's); `SearchFieldWritesTest` (through the real field: typing, paste, the clear button, undo and a programmatic write never show another text's rows in the next frame); `SearchScreenFuzzTest` (random writes of every kind, Search, Retry, network errors and waits through the real field, 16 seeds, checked after every frame, waits included; every row, "no results" message and network error drawn is the drawn text's; the frame sees each write before the ViewModel follows, so it fails without `SearchState.contentFor`); `LatestAttemptRunnerTest` (the runner both screens share: a replacement at every interleaving after an answer is released never lets it through, and cancels the running attempt in the call); `ShowRemoteDataSourceImplTest` (the OkHttp call itself is cancelled); `SearchToDetailTest` (E2E: new results before the slow answer) | presentation, data, app |
| Retry re-runs the same query | `SearchViewModelTest` "retry" | presentation |
| Empty / Error / Success states | `SearchViewModelTest`, `DetailViewModelTest` | presentation |
| Tap navigates to detail; Back returns to the list | `SearchViewModelTest` (effect), `SearchToDetailTest` (E2E on the phone) | presentation, app |
| Valid cache entry → no network (4:59) | `ShowRepositoryImplTest` "just before the TTL", "cached detail" | data |
| Entry expires at 5 min and is replaced (the 5 minutes pinned in the test, so changing `cacheTtl` fails it) | `InMemoryCacheTest`, `ShowRepositoryImplTest` "exactly at the TTL", "expired detail" | core data, data |
| Failures are not cached | `ShowRepositoryImplTest` "failed search", "failed detail" | data |
| One normalization (trimmed, single spaces, Unicode spaces too) and the 100-character cap in the domain (`SearchQuery.parse`); `"FROM"` and `"from"` share one entry; the remote gets the query as sent; queries cached independently; detail cache separate | `SearchQueryTest`, `SearchShowsUseCaseTest`, `ShowRepositoryImplTest` | domain, data |
| The cache clock counts deep sleep | `ElapsedRealtimeTimeSourceTest` (Robolectric), `CoreDataModuleTest` | core data |
| Each cache keeps at most 50 entries, least recently used first | `InMemoryCacheTest` | core data |
| A cancelled request reaches the caller as cancellation and caches nothing | `ShowRepositoryImplTest` "cancelled" | data |
| App graph provides the repository (shared) and the Logger per build type; the app starts without the live API | `AppGraphTest`, `LoggerModuleTest`, `LogcatLoggerTest`, `MainActivityTest` (Robolectric, Hilt, local server) | app |
| Each `DataError` → one message and the only recovery that works (Back for `NotFound`, auto-retry for `Network`); only `Network` waits for the network (`isConnectivity`), and the UI's `RetryWhenOnline` follows it | `DataErrorTest`, `ErrorUiTest`, `ScoutErrorTest` | core domain, core ui |
| Search field: keyboard Search, clear button; 100-character cap while typing (`SearchQueryCap`) | `ScoutSearchFieldTest`, `SearchScreenTest` | design system, presentation |
| Touch targets ≥ 48 dp, headings, live regions (errors, no results, search hint), loading description | `ScoutButtonTest`, `ScoutSearchFieldTest` (clear button), `ScoutTopAppBarTest`, `ScoutErrorTest`, `SearchScreenTest` and `DetailScreenTest` "polite live region", `ThemeSwitchTest` (one assertion: `assertTouchTargetIsAtLeast`) | design system, core ui |
| Effects handled only while visible, once and in order | `ObserveEffectsTest` | core ui |
| Every component and screen state in light and dark | `DesignSystemScreenshotTest`, `CoreUiScreenshotTest` (Roborazzi) | design system, core ui |
| README and docs never link to a missing file; the screenshots page, linked from the README, shows the screenshot references (search, detail, error; light and dark) | `DocsLinksTest` | architecture tests |
| Server errors are not retried automatically (only network errors) | `SearchViewModelTest` | presentation |
| Row model keeps raw values (year, genres, rating, small poster); missing ones are `null` | `ShowUiModelTest` | presentation |
| Screen actions become events; rows and loading are accessible; TVMaze link never crashes | `SearchScreenTest` | presentation |
| Detail loads by id once observed; Starting, Loading after 150 ms; Retry cancels the previous load (asserted on `cancelledIds`) and an older answer never lands after it, with the Retry tapped 0 to 12 main-thread tasks after the answer is released and every reduction observed in the call; NotFound → Back; network errors reloaded on reconnection only | `DetailViewModelTest`; `LatestAttemptRunnerTest` (the shared runner, every interleaving) | presentation, core |
| Detail years, genres, status text, IMDb URL and schedule as presentation values (no domain type in a UI model: `LayerRulesTest`); missing fields hidden | `ShowDetailUiModelTest`, `DetailScreenScreenshotTest` (minimal show) | presentation |
| Years: "Since 2022" only while running (`Show.isRunning`), the premiere year alone without an end date otherwise, "2008–2013", one year when it ended the year it started; TalkBack reads the same text | `ShowTest`, `ShowDetailUiModelTest`, `DetailScreenTest` | domain, presentation |
| Detail labels, dates, schedule and rating in English, also on a phone in Spanish; plurals and digits in English on a phone in Russian or Arabic; links open or report failure | `DetailScreenTest`, `SearchScreenTest` (hint on a phone in Arabic) | presentation |
| Only the locale package reads or picks a locale | `LocaleRulesTest` | architecture tests |
| Rating with a decimal point and a label ("Rating 8.5 out of 10"), also on a phone in Spanish | `ScoutRatingTest` | design system |
| Highly rated: by rating, unrated out, ties in index order, at most 50 | `GetHighlyRatedShowsUseCaseTest` | domain |
| Blank query = highly rated list: at once on launch, after clearing, retried, cancelled by typing (asserted on `cancelledIndexRequestCount`) | `SearchViewModelTest`, `SearchCancellationTest` | presentation |
| Image preloading: parallel, once per URL, at most 3 s | `PreloadImagesTest` | core presentation |
| Skeleton until the posters on screen are ready (search, highly rated, detail) | `SearchViewModelTest`, `DetailViewModelTest` | presentation |
| Theme switch: toggle, stored theme (`ThemeMode`, read and written in the boolean format of the `dark_theme` key), ViewModel, label and event; one-frame switch; quick taps (two, or dark, light, dark) never show an earlier choice after the last tap, and a failed write keeps the choice; splash colors and night mode | `ThemeModeTest`, `AppSettingsTest`, `SettingsUseCasesTest`, `DataStoreThemeSourceTest`, `SettingsViewModelTest`, `ThemeSettingsTest`, `ThemeSwitchTest` (unit, the internal switch: label, switch role and state, event, 48 dp), `ScoutThemeTest`, `ScoutTopAppBarTest`, `SplashThemeTest`, `NightModeTest`, `e2e.ThemeSwitchTest` (E2E on the phone: same activity, query kept) | settings |
| Reconnections: only a return to online counts; on a return to the screen, one retry only if online and the error waits for the network; the monitor follows the current default network (a switch from Wi-Fi to mobile data, then its loss, reads offline) and never repeats a value, even for a collector arriving while sharing stops (one retry, not two) | `NetworkMonitorTest`, `ConnectivityManagerNetworkMonitorTest` | core common, core network |
| Loading only after 150 ms, once, never after the work ends | `DelayedLoadingTest` | core presentation |
| A link opens its URL or reports the failure, never crashes; it is read as a link (its URL as a link annotation, not the button role), with a 48 dp touch target | `ScoutLinkButtonTest` | design system |
| The search field keeps its name with text (hint text) and the focus after Clear | `ScoutSearchFieldTest` | design system |
| Loading and the lists are polite live regions; the lists say how many shows ("1 show", "2 shows") | `SearchScreenTest`, `DetailScreenTest` (the detail's loading) | presentation |
| The detail name is a heading once (top bar); the links sit in the header under the genres, at their start edge | `DetailScreenTest`, `DetailScreenScreenshotTest` | presentation |
| Keyboard Search on a new text, then the field back to the old one within one snapshot apply: the old one is searched | `SearchCancellationTest` | presentation |
| Genres, status and language as TVMaze gives them (three title-case spellings in sentence case); unknown ones as received; each status typed by the mapper (`ShowStatus`, `Other` for an unknown one) | `ShowMapperTest`, `ShowDetailUiModelTest`, `SearchScreenTest`, `DetailScreenTest` | data, presentation |
| 200 % font: no broken words, the row subtitle wraps (one line at normal size); header, schedule and row subtitle read without "·"; section headings | `DetailScreenScreenshotTest`, `SearchScreenScreenshotTest`, `DetailScreenTest`, `SearchScreenTest` | presentation |
| Exception → `DataError`; cancellation and JVM `Error`s rethrown, not logged; cause logged | `BaseDataSourceTest` | core data |
| 404 → `NotFound` → Back; special characters URL-encoded | `ShowRemoteDataSourceImplTest` (MockWebServer), `DetailViewModelTest` | data, presentation |
| The automatic-retry note and the offline icon show only while the device is offline; a network error while online shows the same message, the generic error icon and Retry only; the state follows the monitor (also across a new search, and back online); a monitor that cannot follow the network (no `ConnectivityManager`, a refused callback) reports online | `ScoutErrorTest`, `CoreUiScreenshotTest` (`scout_error_network_online`), `SearchScreenTest`, `DetailScreenTest`, `SearchReconnectionTest`, `DetailViewModelTest`, `ConnectivityManagerNetworkMonitorTest` | core ui, presentation |
| Network error retried automatically when back online, also when it lands after a reconnection during its request; one retry per reconnection (no loop while online); a reconnection or a return followed by settled content, or by another load before the answer (a new text, a cleared field), keeps no retry, so a network error that happens later while online is not repeated | `NetworkMonitorTest`, `RetryConnectivityErrorsTest`; `SearchViewModelTest`, `SearchReconnectionTest`, `DetailViewModelTest` with `TestNetworkMonitor`; one system callback for the app (`ConnectivityManagerNetworkMonitorTest`, `AppGraphTest`) | core, presentation, app |
| No skeleton flash on fast answers; TooShort hint; 100-char cap; keyboard Search at once and only once; query restored | `SearchViewModelTest` | presentation |
| Double tap opens one detail; two quick backs never empty the stack | `ShowsNavigationTest`, `BackStackTest` | presentation, app |
| Back stack survives rotation and process death | `BackStackRestorationTest` (real saver) + device check | presentation |
| Invalid items dropped, HTML stripped, blank strings (status, language, network, site, IMDb id, posters, dates; blank genres dropped) as `null`; an official site only if http(s), an IMDb id only if `tt` and digits, and its link built there; a rating below 0, above 10 or NaN as no rating | `ShowMapperTest` | data |
| An id repeated in a search answer or the index page is kept once: the first copy, in the answer's order | `ShowRemoteDataSourceImplTest` "an id twice" | data |
| An empty index page is not cached: the next load asks the remote again | `ShowRepositoryImplTest` "an empty index page" | data |
| A malformed JSON body → `Unknown`; a server that never answers → `Timeout` through OkHttp's real read timeout | `ShowRemoteDataSourceImplTest` (MockWebServer) | data |
| Two identical searches at once: two requests (no request sharing), both succeed, one cache entry | `ShowRepositoryImplTest` | data |
| A message effect never delays a navigation effect (snackbar in its own coroutine) | `SearchScreenTest`, `DetailScreenTest` "message effect then a navigation effect" | presentation |
| Observed-only work stops 5 s after the last observer and restarts with the next; no automatic retry with no observer | `BaseMviViewModelTest` "observed work", `SearchViewModelTest`, `DetailViewModelTest` "no observer" | core presentation, presentation |
| A row's TalkBack action reads "open details"; the air time follows the 12/24 h setting; English day names | `SearchScreenTest` "click action", `DetailFormattingTest` (Robolectric) | presentation |
| Edge-to-edge split of the scaffold padding (the bottom goes to the scrolling content) | `ScoutScaffoldTest` | design system |
| Each screen state looks right (HighlyRated, TooShort, Loading, Empty, Error, Success; detail) in light and dark | `SearchScreenScreenshotTest`, `DetailScreenScreenshotTest` | presentation |
| Design system components; shared states; the theme switch | `DesignSystemScreenshotTest`, `CoreUiScreenshotTest`, `ThemeSwitchScreenshotTest` | core designsystem, core ui, settings presentation |
| Whole flow on a real device | `SearchToDetailTest` | app |

## Screenshot tests
Roborazzi (the tool Now in Android uses) renders composables on the JVM with Robolectric, saves a reference PNG and fails when a later render differs. It covers what logic tests cannot see: colors, spacing, truncated text, dark theme.
- **Where:** `:core:designsystem` (each `Scout*` component), `:core:ui` (`ScoutEmpty`, `ScoutError`), `:feature:shows:presentation` (each `SearchScreen` / `DetailScreen` state) and `:feature:settings:presentation` (the theme switch). Stateless `XScreen` composables make this trivial: pass a state, capture.
- **References** live in `src/test/screenshots/` and are committed; re-record only for intended visual changes and review the image diff in the PR.
- **Determinism:** fixed device config and SDK, never the network: the posters are real TVMaze images read from the test resources and put in Coil's memory cache before each capture (`ScoutPosters`); always recorded on the same machine type.
Template: [test-screenshot](../templates/tests/test-screenshot.md).

## Verification on a physical device
Automated tests prove the logic; the device proves the app. Both are required.

**Every PR** is checked on the connected phone with the `device-check` skill (install, launch, light/dark, font 200 %, landscape, logcat, plus what the PR touches), keeping the screen on with a wake key event every 5 minutes and restoring every device setting it changes. Every PR that touches app, data or presentation code
also runs the instrumented tests, since any of them can break the flow:
`./gradlew connectedDebugAndroidTest` (E2E search → detail, error + Retry, cancellation, with MockWebServer).

**Before every release** (`release/x.y.z`), the full checklist below is run by hand on the phone with the release
candidate installed (`./gradlew installDebug`), and the result is written in the release PR:

| Area | Check on the device |
|---|---|
| Search | Typing, debounce, keyboard Search, 1 character hint, 100-character cap, spaces only, special characters and emoji |
| Cancellation | Type a query, immediately type another: only the latest results appear |
| Cache | Repeat a query within 5 min: instant, no skeleton; after 5 min: loads again |
| Offline | Airplane mode → error with Retry; disable airplane mode → retries by itself |
| Edge to edge | Search list and detail scroll under the navigation bar; the last item clears it (gesture and 3-button navigation); with the keyboard open the error's Retry stays above it |
| Errors | Detail of a removed show (404) → Back; link with no browser → message, no crash |
| Navigation | Double tap on a row opens one detail; back returns to the same scroll position and query |
| Lifecycle | Rotation keeps state; "Don't keep activities" (developer options) restores the query |
| Appearance | Light and dark, font scale 200 %, small and large screen |
| Accessibility | TalkBack reads rows as one item with "double-tap to open details", errors are announced, every touch target ≥ 48 dp |
| Images | Shows without poster show the placeholder |

Nothing is released with a failing check.

## Coverage
Kover aggregates the logic modules (`:core:{common, network, ui}`, `:core:architecture:*`, `:feature:shows:{domain, data, presentation}`, `:feature:settings:{domain, data, presentation}`) and `koverVerify` fails below **80 % line coverage**. Excluded: generated code (Hilt, Dagger, Compose), `@Module` classes and `@Composable` / `@Preview` functions (covered by screenshot and UI tests). `:core:designsystem`, the `*:testing` modules and `:app` are not measured.

## Architecture tests
The architecture rules are executable. `:architecture-tests` (pure JVM) uses **Konsist** to scan every module and fails the unit-test run when a rule is broken:
- Layers: domain imports nothing from data, presentation or Android UI; presentation never imports data, nor a domain
  `repository` package (it goes through use cases); data never imports presentation, `core.ui` or `core.designsystem`.
- Modules: `core` never references a feature package; a feature never references another feature's (`ModuleRulesTest`).
- Ports and adapters: every `*RepositoryImpl` is `internal` and implements an interface declared in a domain package.
- Inheritance: use cases implement `UseCase` (except `ObserveSettingsUseCase`, which returns a `Flow`); ViewModels extend `BaseMviViewModel`; remote data sources extend `BaseDataSource`; repository implementations extend `BaseRepository` (except `SettingsRepositoryImpl`, which has no cache and returns no `Outcome`).
- Naming and packages: cache data sources live in a `cache` package and are `@Singleton`; each MVI `State`, `Event`, `Result` and `Effect` lives in its own file.
- Visibility: every top-level presentation `*Result` is `internal` or `private` (`VisibilityRulesTest`).
- Design system: features never use `androidx.compose.material3` or Coil, imported or fully qualified; they use `Scout*` components.
- Forbidden calls: no `GlobalScope`, `runBlocking` (outside the tests listed by path) or `collectAsState`, read in code only (`ForbiddenCallsRulesTest`).
- Concurrency and errors: only `DefaultAppDispatchers` (and `ObserveEffects`, on the main thread) references `Dispatchers`, by import, member import or qualified name; use cases never catch (`try`/`catch` with or without a space, the Flow `.catch` operator, any `*Catching` (`runCatching`, `mapCatching`, `recoverCatching`), the Flow `retry` / `retryWhen`, read in code only); no `runCatching` in production code (`CancellationRulesTest`); no `!!` anywhere.
- Strings: no string literal outside a `const val`, in production, tests and build-logic.
- Locale: only `:core:designsystem`'s `locale` package chooses or reads a locale (`AppLocale`, `appPluralStringResource`): `java.util.Locale` imported or qualified, Compose's `Locale.current`, `Locale.getDefault`, a configuration's `locales`.
- Every Konsist assertion is `strict = true`, so a rule fails instead of passing on an empty scope.
- Each text-scanning rule has self-tests on samples (a use is found in each form, never in strings or comments); each
  rule on imports, parents or visibility is self-tested on sample files in `src/test/resources/samples`, parsed by
  Konsist and never compiled (one that must be reported, one that must not).
- Docs: every relative link in the README and the docs points to a file that exists; the README links the screenshots page, and that page links the screenshot-test references, so it shows the verified UI.

They run inside `./gradlew testDebugUnitTest`, so the pre-push check enforces them. Template: [test-architecture](../templates/tests/test-architecture.md).

## Rules
- ViewModels are created in `@Before`, after `MainDispatcherRule` replaced `Dispatchers.Main`; never in a property initializer.
- Every module gets the base test stack from the convention plugins: JUnit 4, `kotlin.test`, `kotlinx-coroutines-test`. Test compilations opt in to the experimental coroutine test APIs once, in build-logic. `:core:testing` adds Turbine, MockK, `MainDispatcherRule`, `TestAppDispatchers`, `TestNetworkMonitor` (with `reconnect`) and `RecordingLogger`. JSON fixtures decode with `NetworkJson`, the app's own configuration from `:core:network`.
- Assertions come from `kotlin.test` (`assertEquals`, `assertIs<T>` with smart cast, `assertNull`, `assertSame`); never `org.junit.Assert`.
- **TDD:** write the failing test first; commit `test(...)` before `feat(...)`.
- Test bodies are split with `// Given`, `// When`, `// Then` comments, matching the test name.
- **Coroutines:** `runTest` everywhere, except where real Coil threads do the work (`ImageLoaderTest`, `CoilImagePreloaderTest`, `ScoutAsyncImageTest`): there `runBlocking` waits in real time, since virtual time cannot advance threads it does not own (the only `runBlocking` allowed: `ForbiddenCallsRulesTest` lists them by path); `MainDispatcherRule(StandardTestDispatcher())` from `:core:testing` for ViewModels; advance with `advanceTimeBy` / `advanceUntilIdle`. `SearchFuzzTest` and `SearchFollowOrderTest` call `Dispatchers.setMain` themselves, once per main dispatcher they compare (queued and eager), since one rule fixes one dispatcher for the whole test.
- **Real-time exceptions**, each bounded and deterministic in its result:
  - `ShowRemoteDataSourceImplTest` read timeout: OkHttp's socket timeout runs on its own threads (200 ms), and the server never answers, so the result is always `Timeout`.
  - `ShowRemoteDataSourceImplTest` held response: the request is awaited on a real thread (`takeRequest`), since OkHttp sends it from its own threads; a latch holds the answer.
  - `InMemoryCacheTest` concurrent writers and readers: on `Dispatchers.Default`, so the `Mutex` is proven under real contention, which one virtual thread never creates.
  - `MainActivityTest`: `waitUntil` in real time while the real DataStore reads the settings on its own threads.
  - `ScoutAsyncImageTest`: `waitUntil` in real time while Coil decodes on its own threads.
  - `DeviceFrame` (`SearchScreenFuzzTest`, `SearchFieldWritesTest`): the snapshot apply is sent from a real thread, joined before the frame, so the ViewModel resumes as a posted main-thread task, as on a device.
  - `NetworkModuleTest`: one real OkHttp call to a `MockWebServer`, read back with `takeRequest`; the response is queued first, so it returns at once.
- **Clock:** `TestTimeSource` for TTL tests (`timeSource += 5.minutes`); MUST NOT use `Thread.sleep` or real `delay`.
- **Fakes over mocks** for stateful collaborators. MockK only to verify interactions: in the use-case tests (the brief asks for mocked repositories), every behavior (the result, the ranking, a failure returned unchanged) runs on `FakeShowRepository`, and each MockK test verifies the calls with `coVerify(exactly = 1)` and `confirmVerified` (asked once, with that argument, nothing else; once also on failure and on cancellation, whose throw only a mock can stub).
- **Where fakes live:** generic helpers in `:core:testing`; `FakeShowRepository` and `Show` fixtures (`aShow(...)`) in `:feature:shows:testing`; `FakeShowRemoteDataSource` in the data module's `src/test`. Shared Compose assertions and screenshot helpers (`assertTouchTargetIsAtLeast`, `captureScout`) live in `:core:designsystem` test fixtures.
- **Assertions over `Outcome`** values and `State`, not over log output or message text.
- **ViewModel state:** start collection with `backgroundScope.launch { viewModel.state.collect {} }` (state starts lazily); use Turbine for effects.
- **E2E:** instrumented on the connected phone; `@HiltAndroidTest` + `@TestInstallIn` replaces `BaseUrlModule` with a `MockWebServer`; `MockWebServerRule` installs one recording dispatcher before the activity starts (the start screen's request is always answered and recorded) and each test waits for that request before typing; JSON fixtures in `src/androidTest/assets`; nodes found by test tags (`SearchTestTags`, `DetailTestTags`); never call the live API. The JVM Hilt tests of `:app` (`MainActivityTest`, `AppGraphTest`) do the same with their own `TestBaseUrlModule`.
- **Coil:** its image loader is a process-wide singleton; every test that touches it resets it (`SingletonImageLoader.reset()`) before and after: the `:app` tests and `ScoutAsyncImageTest` in `@Before` / `@After`, every screenshot capture after it (`captureScout`; its poster loader replaces any earlier one first), so the order of tests never matters.
- **Coverage (Kover):** at least 80 % overall, enforced by `koverVerify`. Coverage is a signal, not the goal: every requirement above must have a named test.

## Pitfalls
- Forgetting to collect `state`: `onInitialize()` never runs and the test sees only the initial state.
- `UnconfinedTestDispatcher` hides ordering bugs in the pipeline; prefer `StandardTestDispatcher`.
- Asserting behavior on a MockK `ShowRepository` instead of `FakeShowRepository` couples the test to stubs; a MockK test checks only the calls.
- Testing the repository with a fake cache hides TTL bugs; use the real cache data sources with `TestTimeSource`.
- E2E with `Thread.sleep`: use `waitUntilExactlyOneExists` / `waitUntil`.
- E2E waiting for a row below the first few: a lazy list does not compose rows off screen, so on a small screen it never appears. Wait for the first rows, which fit even a 320×640 dp screen.
- Verify the MockWebServer API against the OkHttp version in the catalog.

## Related
Templates: [fake](../templates/tests/fake.md) · [test-use-case](../templates/tests/test-use-case.md) · [test-cache](../templates/tests/test-cache.md) · [test-repository](../templates/tests/test-repository.md) · [test-viewmodel](../templates/tests/test-viewmodel.md) · [test-e2e](../templates/tests/test-e2e.md) · [testing module](../templates/modules/testing-module.md) · [git-workflow](git-workflow.md)
