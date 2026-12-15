# Spec — ISSUE-97 Final audit fixes against the statement

> Superseded by #129, #131: the cap lives in `SearchQuery`, not `SearchShowsUseCase` (#129); `TopRated` names are `HighlyRated` (#131). Page 0 of the index holds up to 250 shows, a count that changes as TVMaze adds shows.

| | |
|---|---|
| Issue | [#97](https://github.com/alvarorevilla/showscout/issues/97) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Strict final audit against the statement before v1.0.0. Every requirement is met and proven; these are the
objective gaps a strict reader would catch: domain tests with mocked repositories only in one use case, a query
limit the use case documents but does not apply, declarations after their use, and comments that tell the history
of a decision instead of its reason.

## Scope
- MockK-based tests in `GetShowUseCaseTest` and `GetTopRatedShowsUseCaseTest` (the fake-based ones stay).
- `SearchShowsUseCase` applies `cap` to the normalized query; KDocs of `SearchShowsUseCase` and `SearchQueryCap`.
- Declaration order in `SearchViewModel`, `DetailViewModel` and `SearchShowsUseCase.kt`; one figure for the index
  page size in `TvMazeApi` and `GetTopRatedShowsUseCase`.
- Production KDoc and comments: rationale instead of process.
- Templates and `docs/requirements.md` that copy or cite the changed code.

## Out of scope
- Any other behaviour change: the search field already caps while typing, so the app behaves the same.
- `docs/architecture/decisions.md`: the decisions stay recorded there unchanged.

## Requirements
| Id | Requirement |
|---|---|
| R1 | "Domain tests using mocked repositories", literally: every use-case test has at least one MockK-based test (delegation once with the right argument, failure propagated unchanged), not only `SearchShowsUseCaseTest`. |
| R2 | `SearchShowsUseCase` enforces `MAX_QUERY_LENGTH`: it applies its own `cap` to the normalized query (blank and one-character queries still return an empty success without calling the repository), so its KDoc "keeps requests bounded" is true and `cap` is no longer test-only; `SearchQueryCap`'s KDoc names the domain rule correctly (same limit and emoji rule, applied to the inserted range). |
| R3 | Property declarations before their use in `SearchViewModel` and `DetailViewModel`; the `SearchShowsUseCase` class KDoc sits on the class; one figure for the index page size (at most 250 per page; page 0 has 240 today). |
| R4 | Production code states rationale, not process ("(owner decision)", "found on the phone"); decisions stay in `docs/architecture/decisions.md`. No behaviour change. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a mocked repository **WHEN** each use case runs **THEN** it delegates once and returns the repository's failure unchanged (R1) | `GetShowUseCaseTest`, `GetTopRatedShowsUseCaseTest` |
| A2 | **GIVEN** a 101-character query **WHEN** searched **THEN** the repository receives the first 100 (R2) | `SearchQueryTest` "GIVEN 101 characters WHEN parsed THEN the first 100, the search limit" |
| A3 | **GIVEN** a long query whose cut ends on a space **WHEN** searched **THEN** no trailing space reaches the repository (R2) | `SearchQueryTest` "GIVEN a long text cut on a space WHEN parsed THEN no trailing space" |

R3 and R4 change no behaviour: the pre-push check (`spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify`) stays green, and `grep -rn "owner decision\|owner request\|found on the phone\|(owner"` over `src/main` finds nothing.

## Decisions
None new: the existing rows in docs/architecture/decisions.md stay the record.
