# Spec — ISSUE-145 Final audit fixes

| | |
|---|---|
| Issue | [#145](https://github.com/alvarorevilla/showscout/issues/145) |
| Milestone | v1.0.1 |
| Status | Approved |

## Context
The final audit of `develop` at b15c662 found tests whose names claim more than they assert, declarations wider
than their use, style and wording slips, docs that no longer match the code, a `.gitignore` not ready for a public
repository and a detail skeleton that TalkBack does not announce. The brief asks for simple, clear code: each fix is
small and local, and only the detail skeleton changes what the user gets.

## Scope
- Tests prove their names: the fuzz `QUOTE` is the typographic `“`; names that claim more are renamed or get the
  missing assertion; unused test constants are removed; a stale `Failed` that arrives late is tested;
  `assertTouchTargetIsAtLeast` has a self-test.
- Visibility: `DetailViewModel.reducedStates` kept (read through `state`, the interleaving test misses reductions, since `stateIn` delivers one task later; decision "Visibility for tests"); `MainActivity` internal; `ShowRow` and `MAX_SHOWS` private;
  `LOADING_DELAY_MS` and `NetworkJson` checked against their test-only uses.
- Code style: lines of at most 100 columns, US spelling, quoted strings that match `strings.xml`, KDoc in the
  present tense trimmed to its reason.
- Docs: README, decisions, data flow, requirements, templates and `CLAUDE.md` match the code; history wording
  becomes reasons.
- Public readiness: `.gitignore` covers keystores, `.env`, `google-services.json`, APK/AAB and local tool
  settings; the README says the debug APK logs requests to Logcat.
- TalkBack: the detail skeleton is a polite live region, like the search one.

## Out of scope
Removing features, rewriting the search pipeline (owner decision: explain, do not simplify) and moving files between
modules.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Every test asserts what its name claims; the fuzz "no results" check runs. |
| R2 | No declaration is wider than its use, apart from those a test in another module needs. |
| R3 | Lines ≤ 100 columns, US spelling, quoted strings exact, KDoc in the present tense. |
| R4 | Every doc statement named by the audit matches the code. |
| R5 | `.gitignore` covers secrets and build outputs; the README names the debug logging. |
| R6 | The detail skeleton is announced politely by TalkBack. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a stale "no results" text drawn **WHEN** the fuzz runs **THEN** it fails | `SearchScreenFuzzTest` |
| A2 | **GIVEN** a stale `Failed` that arrives late **WHEN** a newer query is on screen **THEN** it is never shown | `SearchCancellationTest` |
| A3 | **GIVEN** a node smaller than the target **WHEN** `assertTouchTargetIsAtLeast` runs **THEN** it fails | `ScoutTouchTargetsTest` |
| A4 | **GIVEN** the detail is loading **WHEN** TalkBack is on **THEN** the loading state is announced | `DetailScreenTest` |
| A5 | **GIVEN** the full check **WHEN** run **THEN** it is green, with no screenshot changes | pre-push check, `compileDebugAndroidTestKotlin` |

## Decisions
No new decision; the rows named by the audit in [decisions](../../docs/architecture/decisions.md) are corrected.
