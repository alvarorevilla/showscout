# Spec — ISSUE-131 Minimal visibility, one name per concept, test shape

> Superseded by #132: no explicit API mode; `public` is never written instead (`PublicModifierRulesTest`).

| | |
|---|---|
| Issue | [#131](https://github.com/alvarorevilla/showscout/issues/131) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
Part 3 of 4 of the strict-review follow-up. The code works, but some declarations are wider than their callers need,
one concept goes by several names (title and name, trimmed and normalized, top rated and highly rated), some KDoc
no longer matches the code, a few user-facing strings are inconsistent or untrue (the offline message shows while
the device is online), and some tests check several behaviors at once or duplicate each other.

## Scope
- Visibility: one public entry point for settings presentation; `internal constructor` with
  `@ConsistentCopyVisibility` where a public `copy()` could break an invariant; a declaration only a test of its
  own module reads is `internal`, with no `@VisibleForTesting` (decision "Visibility for tests"); test doubles expose `List`; narrower extensions; dead code removed.
- Naming: `name` across navigation, "normalized", past-tense events (`RetryClicked`), `DisplayMessage`, "Highly
  rated", aligned API names, US spelling, one "Rejected" style, lines ≤ 100 columns, consistent constants, booleans,
  log tags and content-description keys.
- KDoc that matches the code.
- Strings: "Data from TVMaze", typographic quotes, consistent final periods, a network message true while online,
  one Back label.
- Tests: one behavior per test, Given/When/Then in order, shared helpers in `:core:testing`, no duplicate tests,
  the missing cases (absent links, implausible rating, empty search list, empty index not cached).
- Small Kotlin fixes: platform types, `remember` keys, formatters built once, duplicate ids dropped before the lazy
  list, `@Query("page")`, scoped opt-ins, `invoke()` for unit-input use cases.

## Out of scope
Explicit API mode, Compose stability configuration, typed detekt and new Konsist rules (#132).

## Requirements
| Id | Requirement |
|---|---|
| R1 | Minimal visibility: settings presentation exposes one entry point and the rest is internal (no effect type); `ErrorUi` and `SettingsState` are built only by their module; a declaration only a test of its own module reads is `internal`, not `@VisibleForTesting` (decision "Visibility for tests"); test doubles expose read-only lists; extensions on wide receivers are narrowed; `ScoutTextButton` (no production caller) is removed. |
| R2 | One name per concept: `name` across navigation, "normalized", events as past-tense facts (`RetryClicked`), `DisplayMessage`, "Highly rated" in code and resources, `searchShows` / `getShowIndex` / `getShowById` in the API and the data source, US spelling, `*Rejected:*`, lines ≤ 100 columns, one style per kind of constant, boolean and log tag. |
| R3 | KDoc and comments match the code. |
| R4 | Strings: "Data from TVMaze"; typographic quotes; consistent final periods; the network error text is true whether or not the device is online; one Back label; docs equal `strings.xml`. |
| R5 | Every test checks one behavior, with Given, When and Then in that order; shared helpers live in `:core:testing`; no behavior is tested twice; absent links, an implausible rating, an empty search list and an empty index page are tested. |
| R6 | No platform-type dereference; `remember` keys cover what the block reads; formatters are built once; a show id is never used twice as a lazy-list key; the index page is a `@Query`; opt-ins are scoped with a reason; a unit-input use case is invoked without `Unit`; an empty index page is not cached. |
| R7 | The automatic-retry note and the offline icon show only while the network monitor reports offline; a network error while online shows the same message, the generic error icon and Retry only; a monitor that cannot follow the network (no `ConnectivityManager`, a refused callback) reports online. |
| R8 | Docs and templates follow the code: the empty-index exception to "only `Success` is stored", every template code block equal to its source, the decision rows without contradictions. |
| R9 | Use-case tests: behavior on the fake, MockK only to verify calls (`coVerify` + `confirmVerified`); one stop timeout for derived state; one name for the theme switch; a NaN rating has no rating. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** an empty index page **WHEN** the index is loaded twice **THEN** the remote is called twice | `ShowRepositoryImplTest` |
| A2 | **GIVEN** a search answer or an index page `[A, B, A']` (A' has A's id and other fields) **WHEN** the data source reads it **THEN** `[A, B]` with A's fields | `ShowRemoteDataSourceImplTest` |
| A3 | **GIVEN** a rating below 0 or above 10 **WHEN** it is mapped **THEN** the show has no rating | `ShowMapperTest` |
| A4 | **GIVEN** a show with no official site and no IMDb id **WHEN** the detail is shown **THEN** no link buttons appear | `DetailScreenTest` |
| A5 | **GIVEN** an empty search answer **WHEN** the data source searches **THEN** it returns an empty list | `ShowRemoteDataSourceImplTest` |
| A6 | **GIVEN** a network error while online **WHEN** it is shown **THEN** nothing on screen says the device is offline: the message "Can’t reach the network. Check your connection." and the generic error icon | `ScoutErrorTest`, screenshots `scout_error_network_online_*` |
| A9 | **GIVEN** a network error while offline **WHEN** it is shown **THEN** the offline icon and the automatic-retry note show; **GIVEN** one while online, or after the monitor's flow completed **THEN** only the generic error icon, the message and Retry (R7) | `ScoutErrorTest`, `SearchScreenTest`, `DetailScreenTest`, `SearchReconnectionTest`, `DetailViewModelTest`, screenshots `scout_error_network_online_*` |
| A10 | **GIVEN** the theme settings **WHEN** observed **THEN** `null` until the store is read, then the stored settings, a pending choice on top (R9) | `ThemeSettingsTest` |
| A11 | **GIVEN** a NaN rating **WHEN** it is mapped **THEN** the show has no rating (R9) | `ShowMapperTest` |
| A7 | **GIVEN** the start screen **WHEN** it is shown **THEN** the credit reads "Data from TVMaze" | screenshots `search_highly_rated_*` |
| A8 | **GIVEN** the code **WHEN** the pre-push check runs **THEN** it is green and no unused declaration remains | pre-push check, grep |

## Decisions
The "Internal results" row of [decisions](../../docs/architecture/decisions.md) no longer names a settings exception.
