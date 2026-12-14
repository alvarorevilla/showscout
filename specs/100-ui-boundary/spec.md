# Spec — ISSUE-100 UI model boundary, private results and announced states

| | |
|---|---|
| Issue | [#100](https://github.com/alvarorevilla/showscout/issues/100) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Two independent whole-project reviews pointed at three places where the presentation boundary is weaker than the
rules say: the detail UI model holds the domain `Schedule`; the screens' event types mix what the user does with the
pipeline's results (which carry domain types and can be sent by anyone holding `onEvent`); and TalkBack announces
errors but not the "No results" message nor the "type at least 2 characters" hint, which also replace the content.

## Scope
- `ShowDetailUiModel` holds the schedule as presentation values (`scheduleDays`, `airTime`), mapped in
  `toDetailUiModel()`; `DetailFormatting` formats them.
- `BaseMviViewModel<S, E, R, F>`: `onEvent(E)` takes user events only; `reduce(state, R)` and `dispatch(R)` take
  results only. `SearchEvent` / `DetailEvent` / `SettingsEvent` hold user events; `SearchResult` / `DetailResult` /
  `SettingsResult` hold what the ViewModel produces. The shows ViewModels, their results and their routes are
  `internal`.
- A Konsist rule: a UI model's properties hold no domain model type; results types in their own files.
- `ScoutEmpty` and the search hints are polite live regions.
- Templates, `presentation.md`, `archetype.md`, `ux.md` and a `decisions.md` row ("Internal results").

## Out of scope
- Any visible change: screenshots stay identical.
- Settings' state keeps the domain `AppSettings` (read by `MainActivity` to theme the app).

## Requirements
| Id | Requirement |
|---|---|
| R1 | No domain type in a UI model: `ShowDetailUiModel` holds the schedule's days and air time as presentation values, not the domain `Schedule`; the formatted text is unchanged. |
| R2 | The UI can only send user actions: `SearchEvent` and `DetailEvent` hold only what the screen sends; pipeline results (query changed, top rated, loading, loaded, failed) are an internal type that only the ViewModel dispatches and reduces, so no public signature carries domain types. One reducer; behaviour unchanged. |
| R3 | TalkBack announces "No results" (`ScoutEmpty`) and the "type at least 2 characters" hint as polite live regions, like errors. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a show with a schedule **WHEN** mapped to the detail UI model **THEN** it holds the days and the time, and the formatted text is unchanged (R1) | `ShowDetailUiModelTest` "GIVEN a show with a schedule WHEN mapped THEN its days and air time", "GIVEN no schedule WHEN mapped THEN no days and no time"; `LayerRulesTest` "GIVEN UI models WHEN inspecting their properties THEN no domain model type"; `DetailScreenTest`, `DetailFormattingTest`, screenshots verified |
| A2 | **GIVEN** the screen **WHEN** it sends events **THEN** only user actions compile (enforced by the type; ViewModel tests drive results through the fake repository) (R2) | `SearchViewModelTest`, `SearchCancellationTest` "GIVEN a new text WHEN an older result arrives THEN the reducer drops it", `DetailViewModelTest`, `SettingsViewModelTest`, `BaseMviViewModelTest` |
| A3 | **GIVEN** a search with no results **WHEN** shown **THEN** the message is a polite live region (R3) | `SearchScreenTest` "GIVEN no results WHEN read by TalkBack THEN the message is a polite live region" |
| A4 | **GIVEN** a one-character query **WHEN** shown **THEN** the hint is a polite live region (R3) | `SearchScreenTest` "GIVEN one character WHEN read by TalkBack THEN the hint is a polite live region" |
| A5 | Everything else: no behaviour change; the full check and the E2E compile stay green | `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport :app:compileDebugAndroidTestKotlin` |

## Decisions
- [Internal results](../../docs/architecture/decisions.md) (new).
- [Async results](../../docs/architecture/decisions.md) (reworded: results are their own type).
