# Module — dependency rules

## Rules
- Feature `domain` → only `:core:architecture:domain`.
- Feature `data` → feature `domain`, `:core:architecture:data`, `:core:network`, `:core:common`.
- Feature `presentation` → feature `domain`, `:core:architecture:{domain, presentation}`, `:core:ui`, `:core:designsystem`, `:core:common` (`NetworkMonitor`).
- `:core:architecture:data` → `:core:architecture:domain`, `:core:common`.
- `*:testing` modules are only consumed from test source sets.
- `:architecture-tests` depends on no production module; it reads the sources with Konsist and enforces these rules in tests.
- `:app` may depend on everything (composition root). No feature depends on another feature. `core` never depends on a feature.

```
:app ──► :feature:shows:{presentation, data}, :feature:settings:{presentation, data, domain}, :core:*
:feature:shows:presentation ──► domain, :core:architecture:{domain, presentation}, :core:ui, :core:designsystem, :core:common
:feature:shows:data ─────────► domain, :core:architecture:data, :core:network, :core:common
:feature:shows:domain ───────► :core:architecture:domain
:core:architecture:data ─────► :core:architecture:domain, :core:common
```

## Why
- **Dependencies point inward.** Domain is the most stable part (business rules and contracts); data and
  presentation are details that change more often. Making the details depend on domain, never the reverse,
  means replacing Retrofit or redesigning a screen does not touch business rules. This follows the layering
  of the official Android architecture guidance.
- **Presentation does not depend on data.** The UI sees only domain interfaces (`ShowRepository`, use cases), so
  DTOs and HTTP types cannot leak into composables, and ViewModels are tested with fakes instead of a network.
- **`:app` is the composition root.** Someone must know both the interface and its implementation to wire them;
  doing it in one module (through the Hilt graph) keeps every other module ignorant of concrete classes.
- **`core` never depends on a feature.** Core is shared infrastructure; if it depended on a feature, every feature
  would transitively depend on that feature, creating cycles and coupling all features together.
- **No feature depends on another.** Features stay independently buildable and removable; shared needs move to
  `core`, cross-feature navigation goes through `NavKey`s hosted by `:app`.
- **Testing modules only in test source sets.** Fakes and test libraries never reach the shipped APK.

## Notes
- Use `implementation` for project dependencies; `api` would re-export a layer and silently widen the graph. `api` only
  where the module's public API exposes the other module's types (`Outcome` and `UseCase` in a domain module, the test
  stack in testing modules).
- When a new dependency seems to break a rule, the type usually belongs in a lower module (domain or core).
- Module types: [jvm-library](jvm-library.md) · [android-library](android-library.md) ·
  [android-library-compose](android-library-compose.md) · [android-feature](android-feature.md) ·
  [testing-module](testing-module.md) · [android-application](android-application.md).
- Architecture overview: [modules](../../architecture/modules.md).
