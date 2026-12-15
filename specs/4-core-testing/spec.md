# Spec — ISSUE-4 Core testing utilities

> Superseded by #57, #82, #130: `main` removed from `TestAppDispatchers` (#57), `default` restored for the app scope (#130); `:core:testing` is a JVM module (#82).

| | |
|---|---|
| Issue | [#4](https://github.com/alvarorevilla/showscout/issues/4) |
| Milestone | v0.3.0 |
| Status | Approved |

## Context
Every module tests coroutines, dispatchers, connectivity and logging the same way. Generic test helpers live in
`:core:testing`; feature fakes live in `:feature:shows:testing`, so `core` never depends on a feature.

## Scope
- `:core:common`: the contracts the fakes implement — `NetworkMonitor` (`isOnline: Flow<Boolean>`) and `Logger`
  (`warn`). Their Android implementations stay in #7 (`ConnectivityManagerNetworkMonitor`) and #14 (`LogcatLogger`).
- `:core:testing` (android-library): `MainDispatcherRule`, `TestAppDispatchers`, `TestNetworkMonitor`,
  `RecordingLogger`; exposes the test stack (`junit`, `kotlin-test`, `kotlinx-coroutines-test`, `turbine`, `mockk`)
  as `api`, so `testImplementation(projects.core.testing)` gives everything in one line.
- Time: `kotlin.time.TestTimeSource` from the standard library is used directly; no wrapper (nothing to add).
- `DispatchersRulesTest` ignores the test-support modules' packages (`core.testing`, `feature.<name>.testing`, matched exactly), whose job is to replace dispatchers.

## Out of scope
Android implementations of `NetworkMonitor` and `Logger`; feature fakes (#8).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `MainDispatcherRule` sets `Dispatchers.Main` to its `TestDispatcher` before each test and resets it after. |
| R2 | `TestAppDispatchers` returns one given `TestDispatcher` for `io`, `default` and `main`. |
| R3 | `TestNetworkMonitor` starts with a given state, emits every change and never repeats a value. |
| R4 | `RecordingLogger` records every warning with its message and throwable, in order. |
| R5 | `NetworkMonitor` and `Logger` are pure Kotlin in `:core:common`. |
| R6 | One line, `testImplementation(projects.core.testing)`, provides the whole test stack. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the rule **WHEN** a coroutine is launched on `Dispatchers.Main` **THEN** it runs only when the test scheduler advances | `MainDispatcherRuleTest` |
| A1b | **GIVEN** a finished test **WHEN** the rule ends **THEN** `Dispatchers.Main` is reset | `MainDispatcherRuleResetTest` |
| A2 | **GIVEN** a test dispatcher **WHEN** creating `TestAppDispatchers` **THEN** `io`, `default`, `main` are that dispatcher | `TestAppDispatchersTest` |
| A3 | **GIVEN** a monitor online **WHEN** set offline, offline again, then online **THEN** it emits online, offline, online | `TestNetworkMonitorTest` (Turbine) |
| A4 | **GIVEN** a logger **WHEN** two warnings are logged **THEN** both are recorded in order with their causes | `RecordingLoggerTest` |
| A5 | **GIVEN** a production file importing `Dispatchers` outside `DefaultAppDispatchers` and test-support packages **THEN** `DispatchersRulesTest` still fails | Temporary break, then reverted |
| A6 | **GIVEN** the phone **THEN** the app still launches with no crash | `device-check` |
