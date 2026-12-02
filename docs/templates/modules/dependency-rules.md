# Dependency rules

Enforced by review (optionally by a lint / architecture test).

- `domain` depends on nothing but `:core:common` (+ DI annotations).
- `data` depends on `domain`, `:core:network`, `:core:common`.
- `presentation` depends on `domain`, `:core:ui`, `:core:designsystem`, `:core:common`.
- `:app` may depend on everything (composition root).
- No feature depends on another feature.
