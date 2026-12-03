# Spec — ISSUE-7 Core network

| | |
|---|---|
| Issue | [#7](https://github.com/alvarorevilla/showscout/issues/7) |
| Milestone | v0.3.0 |
| Status | Approved |

## Context
One HTTP stack for every feature (OkHttp, `Json`, Retrofit), a base URL that tests can replace, and the Android
implementation of `NetworkMonitor` used for automatic retry.

## Scope
`:core:network` (android-library + Hilt):
- `NetworkModule`: one `Json` (unknown keys ignored), one `OkHttpClient` (OkHttp default timeouts; `HttpLoggingInterceptor`
  at `BASIC` in debug builds only), one `Retrofit` with the kotlinx-serialization converter.
- `@BaseUrl` qualifier and `BaseUrlModule` (`https://api.tvmaze.com/`), replaceable with `@TestInstallIn` in E2E.
- `ConnectivityManagerNetworkMonitor` bound to `NetworkMonitor`; `ACCESS_NETWORK_STATE` declared by the module.
- OkHttp 5 (explicit; Retrofit 3.0.0 brings 4.12).

## Out of scope
`TvMazeApi` and DTOs (#9); Coil sharing the client (#11); the `Logger` binding (#14).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Retrofit calls the injected base URL and decodes JSON with the shared `Json`, ignoring unknown fields. |
| R2 | The HTTP logging interceptor is present at `BASIC` only in debug; release has no interceptor. |
| R3 | Timeouts are OkHttp's defaults (owner decision). |
| R4 | `NetworkMonitor.isOnline` starts with the current state, then follows the callback arguments (never querying `ConnectivityManager` inside callbacks, whose answer can be stale), emits on validated-network changes, never repeats a value and unregisters its callback when collection stops. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a server returning JSON with an unknown field **WHEN** a Retrofit service built by the module calls it **THEN** the request hits the base URL and the body decodes | `NetworkModuleTest` (MockWebServer) |
| A2 | **GIVEN** a debug / release build **WHEN** the client is built **THEN** it has / has no `BASIC` logging interceptor | `NetworkModuleTest` |
| A3 | **GIVEN** no validated network **WHEN** collecting `isOnline` **THEN** `false` | `ConnectivityManagerNetworkMonitorTest` (Robolectric) |
| A4 | **GIVEN** collection **WHEN** a validated network becomes available, then is lost while the system still reports it active **THEN** `true`, then `false` | `ConnectivityManagerNetworkMonitorTest`; mutation querying the system in `onLost` fails |
| A4b | **GIVEN** online **WHEN** the same state is reported again **THEN** nothing is emitted | `ConnectivityManagerNetworkMonitorTest`; mutation without `distinctUntilChanged` fails |
| A4c | **GIVEN** the client **THEN** OkHttp default timeouts (10 s connect/read/write, no call timeout) | `NetworkModuleTest` |
| A5 | **GIVEN** collection **WHEN** it stops **THEN** the network callback is unregistered | `ConnectivityManagerNetworkMonitorTest` |
| A6 | **GIVEN** the phone **THEN** the app still launches with no crash | `device-check` |
