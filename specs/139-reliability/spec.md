# Spec — ISSUE-139 Reliability

| | |
|---|---|
| Issue | [#139](https://github.com/alvarorevilla/showscout/issues/139) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
The final audit found mutations of working code that no test catches, an E2E race (the start screen's request can
reach the server before the test installs its answers), rules that `code-style.md` states but nothing enforces, and
tests that can never fail. The brief asks for simple, clear code: only tests, docs and small local changes.

## Scope
- Tests that fail on each surviving mutation: the search load identity, `SettingsViewModel.settled()`, the network
  vs web channel precedence, `InMemoryCache`'s size check, a network losing its validation.
- One recording dispatcher in `MockWebServerRule`, installed before the activity starts; tests wait for the start
  screen's request before typing.
- A text rule in `:architecture-tests` for `GlobalScope`, `runBlocking` (outside an allowlist of tests) and
  `collectAsState`.
- The corrupt-DataStore test proves the handler is wired; Coil's singleton is reset around every test that touches it;
  the tests that could never fail are fixed; the real-time tests are documented as exceptions.

## Out of scope
The two concurrency edge cases (a manual Retry during a reconnection; `isOffline` stale for a few frames after a
return), moving the theme write to the application scope, and `-Xjdk-release=17` (owner decision on simplicity).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Each listed mutation fails at least one test. |
| R2 | The E2E start-screen request is always answered and recorded; typing waits for it. |
| R5 | `GlobalScope`, `runBlocking` (outside the documented tests) and `collectAsState` fail the check. |
| R6 | The corrupt-file test fails without the corruption handler; Coil's singleton never leaks between tests; no test can pass whatever the code does; every real-time test is a documented exception. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a server error across a reconnection **WHEN** Retry fails with a network error while online **THEN** two requests, no automatic retry | `SearchReconnectionTest` |
| A2 | **GIVEN** a confirmed theme **WHEN** the store changes from outside **THEN** the screen follows it | `SettingsViewModelTest` |
| A3 | **GIVEN** both a network and a web channel **WHEN** mapped **THEN** the network names it | `ShowMapperTest` |
| A4 | **GIVEN** a size of 0 **WHEN** a cache is created **THEN** rejected | `InMemoryCacheTest` |
| A5 | **GIVEN** a validated network **WHEN** the same network loses its validation **THEN** offline | `ConnectivityManagerNetworkMonitorTest` |
| A6 | **GIVEN** the app launching **WHEN** the start screen asks for the index **THEN** answered and recorded before any test answer is set | `SearchToDetailTest`, `ThemeSwitchTest` (E2E on the phone) |
| A7 | **GIVEN** a forbidden call in code **WHEN** the architecture tests run **THEN** reported; not in strings, comments, `collectAsStateWithLifecycle` or an allowlisted test | `ForbiddenCallsRulesTest` |
| A8 | **GIVEN** a corrupt settings file **WHEN** Dark is stored **THEN** read back as Dark, nothing logged | `DataStoreThemeSourceTest` |
| A9 | **GIVEN** an unobserved ViewModel **WHEN** time passes and it is then observed **THEN** nothing was read or loaded before | `SettingsViewModelTest`, `DetailViewModelTest` |
| A10 | **GIVEN** a test using Coil's singleton **WHEN** it ends **THEN** the singleton is reset | `ScoutAsyncImageTest`, `captureScout`, the `:app` tests |

## Decisions
None: tests and docs only.
