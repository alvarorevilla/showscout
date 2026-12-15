# Spec — ISSUE-107 Short README, the statement's points first

> Superseded in part by #112 (README layout): the README is now about 80 lines and has no future-improvements section.

| | |
|---|---|
| Issue | [#107](https://github.com/alvarorevilla/showscout/issues/107) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
The statement asks for "a short README with: the API used, how to run the project, and the decisions taken on cache,
cancellation and architecture". Ours is 113 lines and shows those points only after a GIF and eight screenshots, so
the reviewer scrolls past the extras to reach what the statement asks for.

## Scope
- `README.md` rewritten to about 60 lines: title, one-line pitch and the demo GIF; API; how to run; the cancellation,
  cache and architecture decisions (3–4 points each); then, shorter, tests, screenshots, beyond the statement, future
  improvements and license.
- The eight-screenshot table moves to `docs/screenshots.md`, with the extras the README no longer lists one by one;
  the README shows two of the images and links the page.
- `DocsLinksTest` checks the eight references on the screenshots page and that the README links that page.
- `CLAUDE.md` loses the stale "Verify on first Gradle sync" section; the decision "README shape" and `docs/README.md`
  describe the new shape.

## Out of scope
- Any code change. Specs of closed issues stay as historical records.

## Requirements
| Id | Requirement |
|---|---|
| R1 | The README is about 60 lines (at most 70): pitch with the GIF, then API, how to run, and the cancellation, cache and architecture decisions, 3–4 points each. |
| R2 | Tests, screenshots, "Beyond the statement" (with the English-only reason), future improvements and license come after, shorter, linking to `docs/` for the detail. |
| R3 | Every concrete claim matches the code: SDK platform 37.2, the *normalized* text, `elapsedRealtimeNanos`, when an expired query is fetched again. |
| R4 | `CLAUDE.md` no longer has the "Verify on first Gradle sync" section. |
| R5 | The eight screenshot-test references (start, results, detail, error; light and dark) stay one link away from the README. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** the README and the docs **WHEN** their links are resolved **THEN** every link and image resolves (R1, R2) | `DocsLinksTest` "GIVEN the README and the docs WHEN their links are resolved THEN every target exists" |
| A2 | **GIVEN** the screenshots page **WHEN** its images are read **THEN** search, detail, error, light and dark; and the README links the page (R5) | `DocsLinksTest` |
| A3 | **GIVEN** the README **WHEN** its lines are counted **THEN** at most 70 (R1) | command (`wc -l README.md`) |

## Decisions
- [README shape](../../docs/architecture/decisions.md) (updated); [README screenshots](../../docs/architecture/decisions.md)
  (updated: the table lives in `docs/screenshots.md`).
