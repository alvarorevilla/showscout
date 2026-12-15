# Spec — ISSUE-3 Core domain archetype

> Superseded by #57, #125, #129: `getOrNull` and `AppDispatchers.main` removed (#57); `DataError.Timeout` added (#125); `Outcome.onSuccess` and `DataError.isConnectivity` added (#129).

| | |
|---|---|
| Issue | [#3](https://github.com/alvarorevilla/showscout/issues/3) |
| Milestone | v0.3.0 |
| Status | Approved |

## Context
Base types every feature builds on: how results and errors travel between layers (`Outcome`, `DataError`), the
shape of a use case (`UseCase`) and injectable dispatchers (`AppDispatchers`). Pure Kotlin, so domain never depends
on Android, Retrofit or Hilt.

## Scope
- `:core:architecture:domain` (pure JVM): `Outcome<T, E>` with `fold`, `map`, `getOrNull`; `DataError`
  (`Network`, `RateLimited`, `Server(code)`, `NotFound`, `Unknown`); `UseCase<P, R>`.
- `:core:common` (pure JVM): `AppDispatchers` and `DefaultAppDispatchers` (`@Inject` constructor; Hilt binding in #5).
- Tests with `kotlin.test` (owner decision).

## Out of scope
Exception → `DataError` mapping (#5), `DataError` → UI (#11), Hilt bindings (#5).

## Requirements
| Id | Requirement |
|---|---|
| R1 | `Outcome` is a sealed interface; `Success<T>` and `Failure<E>` are covariant and fit any other type parameter (`Nothing`). |
| R2 | `fold` calls exactly one branch; `map` transforms `Success` and returns the same `Failure` instance untouched; `getOrNull` returns the value or `null`. |
| R3 | `DataError` is closed: `Network`, `RateLimited`, `Server(code)`, `NotFound`, `Unknown`. |
| R4 | `UseCase<in P, out R>` exposes only `suspend operator fun invoke(params: P): R`. |
| R5 | `DefaultAppDispatchers` is the only place that references `Dispatchers.*` (Konsist rule). |
| R6 | Both modules stay pure Kotlin/JVM; every string is a named constant; 100 % coverage of `Outcome` helpers. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a `Success` **WHEN** `fold` **THEN** only `onSuccess` runs with the value | `OutcomeTest` |
| A2 | **GIVEN** a `Failure` **WHEN** `fold` **THEN** only `onFailure` runs with the error | `OutcomeTest` |
| A3 | **GIVEN** a `Success` **WHEN** `map` **THEN** the value is transformed | `OutcomeTest` |
| A4 | **GIVEN** a `Failure` **WHEN** `map` **THEN** the same failure is returned and the transform never runs | `OutcomeTest` |
| A5 | **GIVEN** a `Success` / `Failure` **WHEN** `getOrNull` **THEN** the value / `null` | `OutcomeTest` |
| A6 | **GIVEN** `DefaultAppDispatchers` **THEN** `io`, `default`, `main` are `Dispatchers.IO`, `Default`, `Main` | `DefaultAppDispatchersTest` |
| A7 | **GIVEN** the modules **THEN** no Android or Hilt dependency | `showscout.jvm.library` (no Android plugin, so Android APIs do not compile), no Hilt/Dagger dependency in their build files, Konsist `LayerRulesTest` for domain imports |
| A9 | **GIVEN** a production file other than `DefaultAppDispatchers` importing `Dispatchers` **WHEN** tests run **THEN** `DispatchersRulesTest` fails | Temporary break, then reverted |
| A8 | **GIVEN** the phone **THEN** the app still launches with no crash | `device-check` |
