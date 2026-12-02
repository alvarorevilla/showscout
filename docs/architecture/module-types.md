# Architecture — module types

All modules are `android-library` except `:core:common`, which is a pure Kotlin/JVM module (holding `Outcome` and `AppDispatchers`).

Keeping `data` as an android-library lets it host its own Hilt module, so there is no separate `:di` module and no feature wiring in `:app`.
