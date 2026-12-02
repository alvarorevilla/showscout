# Architecture — overview

ShowScout uses a multi-module, layered architecture inspired by the official Android app-architecture guidance and the Now in Android reference app.

## Goals
- Clear separation of concerns (data / domain / presentation).
- A domain that does not depend on the framework beyond DI annotations.
- Correct, structured concurrency: ongoing searches are cancelled; no stale results.
- Testability: fast unit tests, deterministic cache and ViewModel tests.

See the sibling docs: [module-graph](module-graph.md), [decisions](decisions.md), [data-flow](data-flow.md), [cancellation](cancellation.md), [cache](cache.md), [module-types](module-types.md).
