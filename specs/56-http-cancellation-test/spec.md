# Spec — ISSUE-56 The HTTP request is cancelled with the search

| | |
|---|---|
| Issue | [#56](https://github.com/alvarorevilla/showscout/issues/56) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
The statement: "the request in progress must be cancelled". Cancelling the search coroutine already discards its
results (ViewModel, repository and E2E tests); this proves the **HTTP call itself** is cut, at the network boundary.

## Requirements
| Id | Requirement |
|---|---|
| R1 | Cancelling a search while its response is pending cancels the OkHttp call and the cancellation reaches the caller. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a search whose response the server holds **WHEN** its coroutine is cancelled **THEN** OkHttp reports the call cancelled (`EventListener.canceled`) and the job ends cancelled, not with a result | `ShowRemoteDataSourceImplTest` |
| A2 | **GIVEN** the call made non-cancellable (mutation) **THEN** A1 fails | Temporary break, then reverted |
