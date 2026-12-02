# Architecture — overview

ShowScout is a multi-module, layered Android app (Jetpack Compose) inspired by the official Android architecture guidance and the Now in Android reference app, plus a small **archetype** of base classes shared by every feature.

## Goals
- Clear separation of concerns: data / domain / presentation.
- No repeated boilerplate: base classes for ViewModels, use cases, data sources and repositories.
- Structured concurrency: an ongoing search is cancelled when a new one starts; stale results are never shown.
- Testability: pure reducers, injected clock and dispatchers, fakes, deterministic E2E.

## Read next
[modules](modules.md) · [archetype](archetype.md) · [data-flow](data-flow.md) · [cancellation](cancellation.md) · [cache](cache.md) · [errors](errors.md) · [navigation](navigation.md) · [decisions](decisions.md)
