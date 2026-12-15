# Spec — ISSUE-6 BaseMviViewModel

> Superseded by #100 (UI boundary): `BaseMviViewModel` now has four type parameters, `<S, E, R, F>`.

| | |
|---|---|
| Issue | [#6](https://github.com/alvarorevilla/showscout/issues/6) |
| Milestone | v0.3.0 |
| Status | Approved |

## Context
Base class for every ViewModel: one immutable state, a pure reducer, one-off effects and screen work that starts
lazily on first observation. Every screen extends it (enforced by `InheritanceRulesTest`).

## Scope
`:core:architecture:presentation`: `BaseMviViewModel<S, E, F>` with `state`, `effect`, `onEvent`, `reduce`,
`dispatch`, `sendEffect`, `currentState`, `onInitialize`.

## Out of scope
Concrete ViewModels (#12, #13); `ObserveEffects` (#11).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `dispatch(event)` applies `reduce(state, event)` atomically; the UI only calls `onEvent`. |
| R2 | `onInitialize()` does not run at construction; it runs once, when `state` is first collected, and never again on re-subscription (even after the upstream stops). |
| R3 | `state` is a read-only `StateFlow` that keeps its upstream alive 5 s after the last collector (`WhileSubscribed(5_000)`); `effect` is a read-only `Flow` with exactly one expected collector (the route). |
| R4 | Each effect is delivered exactly once, in order; effects sent while nobody collects are kept and delivered later; sending is synchronous (`trySend` on an unlimited channel). |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a ViewModel **WHEN** an event is sent **THEN** the state is reduced | `BaseMviViewModelTest` |
| A2 | **GIVEN** a new ViewModel **WHEN** nothing observes it **THEN** `onInitialize` has not run (counted by the test, so a call during construction would show) | `BaseMviViewModelTest`; mutation calling it in `init` fails |
| A3 | **GIVEN** a collected state **WHEN** it is collected again after the upstream stopped **THEN** `onInitialize` ran only once | `BaseMviViewModelTest` |
| A4 | **GIVEN** two effects **WHEN** collected **THEN** each arrives once and in order | `BaseMviViewModelTest` (Turbine) |
| A5 | **GIVEN** an effect sent with no collector **WHEN** collection starts **THEN** it is delivered | `BaseMviViewModelTest` |
| A6 | **GIVEN** the exposed `state` and `effect` **THEN** they are not a `MutableStateFlow` / `SendChannel` | `BaseMviViewModelTest` |
| A7 | **GIVEN** the phone **THEN** the app still launches with no crash | `device-check` |
| A8 | **GIVEN** a reduced state **WHEN** a side effect reads `currentState` **THEN** it sees the latest state | `BaseMviViewModelTest` |
| A9 | **GIVEN** a ViewModel that does not override `onInitialize` **WHEN** collected **THEN** it exposes its initial state | `BaseMviViewModelTest` |
| A10 | **GIVEN** no collector for 4 s **WHEN** an event is sent **THEN** `state` still follows it | `BaseMviViewModelTest`; mutation `WhileSubscribed(0)` fails |
| A11 | **GIVEN** no collector for 6 s **WHEN** an event is sent **THEN** `state` keeps its last value until collected again | `BaseMviViewModelTest`; mutation `Eagerly` fails |
