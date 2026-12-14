# Spec — ISSUE-83 Tests cleanup after the audit

| | |
|---|---|
| Issue | [#83](https://github.com/alvarorevilla/showscout/issues/83) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Pre-v1.0.0 audit of the tests. Some findings were already solved by later issues: the 100-character cap is tested
once in the domain and once while typing (#85); cancellation is asserted on `FakeShowRepository.cancelledQueries`
(#84); the `InMemoryCacheTest` KDoc no longer mentions a `clear` that does not exist (#81). One finding was wrong:
`ShowRepositoryImplTest` "the cancellation reaches the caller" is not a test of the fake. Wrapping the repository's
fetch in a `try/catch` that turns exceptions into a `Failure` makes it fail (mutation run in this issue), so it stays,
with a comment saying what it guards.

## Scope
- One touch-target assertion (width and height ≥ 48 dp) in the design system test fixtures, used by the three tests
  that had their own copy.
- `OutcomeTest`: the unused constant goes; the KDoc names the scenarios that still exist.
- `:feature:settings:{domain,data,presentation}` are measured by Kover.
- The repository cancellation test explains what it guards.

## Out of scope
- New behaviour.

## Requirements
| Id | Requirement |
|---|---|
| R1 | No test helper is copied between test files. |
| R2 | No unused constant or stale spec reference in the tests touched by the audit. |
| R3 | The settings feature counts in the coverage report and in `koverVerify`. |
| R4 | Every test that guards a behaviour says which one. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | Full check green with settings measured, coverage still above the threshold | `koverVerify` |
| A2 | The touch-target tests still fail below 48 dp | mutation, recorded in the PR |

## Decisions
None.
