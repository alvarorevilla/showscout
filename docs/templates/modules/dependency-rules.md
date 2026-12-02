# Module — dependency rules

- Feature `domain` → only `:core:architecture:domain`.
- Feature `data` → feature `domain`, `:core:architecture:data`, `:core:network`, `:core:common`.
- Feature `presentation` → feature `domain`, `:core:architecture:presentation`, `:core:ui`, `:core:designsystem`.
- `:core:architecture:data` → `:core:architecture:domain`, `:core:common`.
- `*:testing` modules are only consumed from test source sets.
- `:app` may depend on everything (composition root). No feature depends on another feature. `core` never depends on a feature.
