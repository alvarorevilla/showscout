# Spec — ISSUE-109 Module review

> Superseded by #130, #131: `retryWhenOnline` takes a `ContentStatus` stream, not `shouldRetry` (#130); the screenshots are `search_highly_rated_empty_light/dark` (#131).

| | |
|---|---|
| Issue | [#109](https://github.com/alvarorevilla/showscout/issues/109) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
A class-by-class review of the 18 modules against two external review checklists found no blocker, but a few
behaviour points (a theme flash on two quick taps, a separator read aloud, a connection monitor that could stay
online after a network switch), tests that did not prove all they claimed, architecture rules that a different
import could dodge, components without a screenshot, and small nits.

## Scope
- Theme choices shown in order: a slower first write never overrides a later tap.
- The visual "·" hidden from TalkBack in the row subtitle and the detail schedule, as in the header.
- The search row skeleton with line heights from the type scale, sharing the detail's helpers (its reference re-recorded).
- The connection monitor tracks the current default network only.
- Tests that prove what they claim; harder architecture rules; the missing screenshots; nits.

## Out of scope
- Grapheme-cluster breaking in the query cap (the cap keeps surrogate pairs whole, nothing more).
- Any other visual change: besides the new screenshots, only the four intended references change (`search_loading_light/dark` for R3, `search_top_rated_empty_light/dark` for R9).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Quick taps on the theme switch (two, or dark, light, dark) never show an earlier choice after the last tap (no flash); a failed write keeps the choice for the session. |
| R2 | TalkBack never reads the visual "·" in the row subtitle or the detail schedule; the screen looks the same. |
| R3 | The search row skeleton takes its line heights from the type scale, like the detail skeleton, through one shared helper. |
| R4 | Tests that prove what they claim: `retryWhenOnline` (offline return, `shouldRetry` false, first observation); the release logger choice; the splash night-mode mapping; `MainActivityTest` without the live API; Coil tests independent of order; start-list cancellation recorded by the fake; `safeCall` lets `Error`s through; 48 dp on text buttons and the clear button; "In development" spelling; restored query asserted. |
| R5 | Architecture rules that cannot be dodged: `Dispatchers` member imports and qualified uses; Compose `Locale.current` and qualified `java.util.Locale`; `DocsLinksTest` reruns when a linked `.txt` or `LICENSE` changes. |
| R6 | Screenshots for `ScoutIconButton`, `ScoutSectionTitle`, `ScoutScaffold` and the server-error state; the only other references that change are the four of R3 and R9. |
| R7 | Nits: Given/When/Then sections in every test body; one public type per file; one JSON configuration shared by the app and the tests; a shared `reconnect()` test helper; no double padding on the no-rated hint; Unicode spaces collapsed like ASCII ones; the theme preview shows real states; stale comments; unused dependency removed; small duplications and naming. |
| R8 | The connection monitor reports offline after the default network switches (Wi-Fi to mobile data) and the new one is lost. |
| R9 | The no-rated hint is padded once, so it sits where the too-short hint does (`search_top_rated_empty_light/dark` re-recorded); the credit does not move. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a slow store **WHEN** the theme is tapped twice, or dark, light, dark **THEN** no earlier choice shows after the last tap; **GIVEN** a failing store **THEN** the choice stays (R1) | `SettingsViewModelTest` |
| A2 | **GIVEN** a row or schedule with parts **WHEN** read by TalkBack **THEN** without the "·" (R2) | `SearchScreenTest`, `DetailScreenTest` |
| A3 | **GIVEN** a return to the screen while offline **WHEN** observed **THEN** no retry until a reconnection (R4) | `NetworkMonitorTest` |
| A4 | **GIVEN** the default network switched from Wi-Fi to mobile data **WHEN** mobile data is lost **THEN** offline, and online again when a validated network comes (R8) | `ConnectivityManagerNetworkMonitorTest` |
| A5 | Everything else: the full check, the screenshots (the new ones added, the four of R3 and R9 re-recorded) and the E2E compile stay green (R3–R7, R9) | `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport :app:compileDebugAndroidTestKotlin` |

## Decisions
- [Architecture test inputs](../../docs/architecture/decisions.md) (updated): linked `.txt` files and `LICENSE` are inputs too.
