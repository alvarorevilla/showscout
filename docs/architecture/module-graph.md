# Architecture — module graph

```
:app
 ├─ :feature:shows:presentation ─┐
 ├─ :feature:shows:data ─────────┤→ :feature:shows:domain
 ├─ :core:network                │
 ├─ :core:designsystem           │
 ├─ :core:ui ────────────────────┘
 └─ :core:common  (pure Kotlin/JVM)
```

Dependencies point inward. `:app` is the composition root and the only module that sees everything. No feature depends on another feature.
