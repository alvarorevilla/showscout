# Spec — ISSUE-15 E2E search → detail

> Superseded by #90, #139: the fixtures are FROM (`search_from.json`, `show_54723.json`) (#90); one recording dispatcher in `MockWebServerRule` answers the start screen and records every request (#139).

| | |
|---|---|
| Issue | [#15](https://github.com/alvarorevilla/showscout/issues/15) |
| Milestone | v0.5.0 |
| Status | Approved |

## Context
Proves the whole app end to end on the connected phone, deterministically: everything real (Hilt graph, Retrofit,
DTOs, mappers, cache, ViewModels, navigation, Compose) except the server, which is a MockWebServer serving real
TVMaze responses, and the image loader (the test application replaces `ShowScoutApplication`; the fixtures have no
posters). The real API and its rate limit never take part.

## Scope
`:app/src/androidTest`:
- `HiltTestRunner` (swaps the application for `HiltTestApplication`), `MockWebServerRule`, `TestBaseUrlModule`
  (`@TestInstallIn` replacing only `BaseUrlModule`).
- Fixtures in `assets`: real TVMaze responses (`girls`, `lost` searches; show 139), posters removed so nothing reaches
  the internet.
- `SearchToDetailTest`.

`:app/src/debug`: `network_security_config` allowing cleartext **only to localhost**, only in debug builds (owner
decision): MockWebServer runs on the phone over http; release stays HTTPS only.

`SearchTestTags` / `DetailTestTags` become public: the E2E test in `:app` reads them.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Searching shows the results of the search response; tapping one opens its detail (request `GET /shows/{id}`); Back returns to the results. |
| R2 | A server error shows the error with Retry; Retry repeats the same request and shows the results. |
| R3 | A slow search is cancelled by a newer query: only the newer results are shown, also after the slow answer arrives. |
| R4 | `./gradlew connectedDebugAndroidTest` passes on the phone. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** results **WHEN** the user searches and taps a show **THEN** its detail is shown, and Back returns to the list | `SearchToDetailTest` |
| A2 | **GIVEN** a server error **WHEN** Retry **THEN** the same request again and the results | same |
| A3 | **GIVEN** a "girls" search held by the server **WHEN** the user types "lost" **THEN** "lost" results while "girls" is held, and never "girls" results after it is released (latch, deterministic) | same |
| A4 | **GIVEN** the phone **WHEN** `connectedDebugAndroidTest` runs **THEN** green | Command |
| A5 | **GIVEN** a release build **THEN** no cleartext exception | APK manifest check |
