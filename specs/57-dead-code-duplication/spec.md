# Spec — ISSUE-57 Remove dead code and shared duplication

> Superseded by #129, #130: `Outcome.map` (#129) and `AppDispatchers.default` (#130) are back; `retryWhenOnline` replaces `reconnections()` (#130).

| | |
|---|---|
| Issue | [#57](https://github.com/alvarorevilla/showscout/issues/57) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Pre-1.0.0 audit of the whole repository (owner request); the statement values code clarity above everything else.
Behaviour must not change.

## Scope (owner decisions)
**Quality gate:** detekt `UnusedImports` on (ktlint 1.8 no longer checks it; 38 leftover imports passed every check).

**Dead code:** unused imports; `ScoutIcons.OpenInNew` and its drawable; API with no production caller —
`Outcome.map` / `getOrNull`, `AppDispatchers.default` / `main`, `InMemoryCache.clear`, `ScoutAsyncImage(contentScale)`,
`ScoutButton(enabled)` — with their tests, docs and templates.

**Duplication, shared once:**
- `NetworkMonitor.reconnections()` (`:core:common`): transitions back online, used by search and detail.
- `withDelayedLoading` + `LOADING_DELAY_MS` (`:core:architecture:presentation`): "Loading only after 150 ms", used by
  both ViewModels and their tests.
- `ScoutLinkButton` (`:core:designsystem`, owner rule: used twice): opens a URL and reports a failure, never crashes.
- Screenshot-test setup (themes, paths, capture) as `:core:designsystem` **test fixtures**, used by the four
  screenshot tests.
- Separators, the 100-character cap and the cache TTL defined once; `UriHandler` test fakes shared.

**Simplification:** trivial wrappers inlined, explicit skeleton width, stale comments and docs.

MockK stays: it is the statement's "domain tests with mocked repositories".

## Requirements
| Id | Requirement |
|---|---|
| R1 | An unused import fails `detekt`. |
| R2 | No production code path changes behaviour: the full suite and the E2E stay green; reference screenshots are unchanged except where a removed element was drawn (icon set, disabled button). |
| R3 | Each new shared piece has its own test. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** an unused import **WHEN** `detekt` runs **THEN** it fails | Before the cleanup: 38 reported |
| A2 | **GIVEN** online → offline → online **THEN** `reconnections()` emits once; the initial state emits nothing | `NetworkMonitorTest` |
| A3 | **GIVEN** a block faster than 150 ms **THEN** no loading; slower **THEN** loading once, after 150 ms; cancelling the block cancels the loading | `DelayedLoadingTest` |
| A4 | **GIVEN** a `ScoutLinkButton` **WHEN** tapped **THEN** the URL opens; if no app can open it **THEN** the failure callback, no crash | `ScoutLinkButtonTest` |
| A5 | **GIVEN** the refactor **THEN** full check, screenshots (verify) and E2E green | Commands |
