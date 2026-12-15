# Spec — ISSUE-106 Code clarity

> Superseded by #130: `followField` decides the "same search" rule, not `onQueryChanged` (R3); the automatic retry is `retryConnectivityErrors`, given `isReturning` by `BaseMviViewModel.whileObserved` (R4).

| | |
|---|---|
| Issue | [#106](https://github.com/alvarorevilla/showscout/issues/106) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Three independent whole-project audits read the code as a reviewer would and found comments that no longer match
the code, names with two meanings in the search pipeline, the online-retry bookkeeping copied in two ViewModels and
small inconsistencies. None changes what the app does, but each costs a reader time or trust.

## Scope
- Comments, KDoc and test names that state the truth, without process tags.
- Clearer names and one place per rule in the search pipeline and the base ViewModel.
- `ObserveSettingsUseCase` as a plain function returning a `Flow`.
- Compose structure (no boolean layout switch, theme-derived skeleton heights, internal UI types).
- One shared file walk in `:architecture-tests`.
- Detail cancellation asserted on the fake, like search's.
- Small cleanups: locals instead of formatter-split expressions, 100 columns, duplicated tests, unused fields and
  parameters, consistent imports and test literals.
- Templates that copy code stay byte-identical to it; docs describe the result.

## Out of scope
- Any behaviour or visual change: screenshots stay identical (only the new too-short preview may add one).
- The README (another issue). Old specs: they record what was decided then.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Every comment and KDoc is true: the allowed `Dispatchers.*` users named, every endpoint returning `ShowDto` listed, Coil users stated right, genres rewritten in three spellings said so, no stale reason or language wording. |
| R2 | Tests carry no process tags (spec ids, issue numbers, "owner report", "found on the phone"); each keeps the sentence saying what it proves. |
| R3 | The search pipeline reads plainly: one meaning per name, the "same search" rule decided once (in `onQueryChanged`, carried by the result), where the query lives stated once. |
| R4 | The online-retry bookkeeping lives once, in `BaseMviViewModel`; the call site names its argument. |
| R5 | `ObserveSettingsUseCase` is `operator fun invoke(): Flow<AppSettings>`, without `suspend`. |
| R6 | No boolean layout switch in the search list; `SkeletonLine` takes one width; skeleton line heights come from the theme's type scale; `ScoutAsyncImage` picks icon and tag together; a too-short preview; no unused `id` in `ShowDetailUiModel`; UI types `internal` where no other module reads them. |
| R7 | `:architecture-tests` shares one file walk and token helper; no same-named constants with different values. |
| R8 | `FakeShowRepository` records cancelled detail ids; detail cancellation is asserted, not inferred. |
| R9 | Formatter-split expressions extracted to locals; every line within 100 columns; duplicated tests and constants removed; unused DTO field and page parameter removed; the mapper's blank rule applied to every string; one `CancellationException` import; named test literals. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a detail retry while the first load is still running **WHEN** retried **THEN** the first request is recorded as cancelled (R8) | `DetailViewModelTest` |
| A2 | Everything else: no behaviour change; the full check, the screenshots (only the new preview added) and the E2E compile stay green (R1–R7, R9) | `./gradlew spotlessCheck detekt testDebugUnitTest -Proborazzi.test.verify=true koverVerify koverHtmlReport :app:compileDebugAndroidTestKotlin` |

## Decisions
- [Settings observation](../../docs/architecture/decisions.md) (new): the one use case that returns a `Flow`.
