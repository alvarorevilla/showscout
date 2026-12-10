# Spec — ISSUE-82 Pure-JVM domain and testing modules

| | |
|---|---|
| Issue | [#82](https://github.com/alvarorevilla/showscout/issues/82) |
| Milestone | v1.0.0 |
| Status | Approved |

## Context
Owner decision after the pre-v1.0.0 audit. The feature domain modules were Android libraries "for build uniformity",
so only Konsist (`LayerRulesTest`) kept `android.*` out of them. As pure Kotlin/JVM modules the compiler forbids it,
and their tests run on the plain JVM. `:core:architecture:domain` and `:core:common` already are. The testing modules
follow because they only hold fakes, fixtures and coroutine rules, and no Android module may be a dependency of a JVM
one.

## Scope
- `:feature:shows:domain`, `:feature:settings:domain`, `:feature:shows:testing`, `:feature:settings:testing` and
  `:core:testing` switch from `showscout.android.library` to `showscout.jvm.library`.
- Docs say which modules are JVM: CLAUDE.md, modules, decisions, layer doc and module templates.

## Out of scope
- Navigation through lambdas (Navigation 3 modular recipe): split out of this issue, optional.
- Changing which modules Kover measures or its threshold.

## Requirements
| Id | Requirement |
|---|---|
| R1 | `:feature:{shows,settings}:{domain,testing}` and `:core:testing` use the JVM library convention. |
| R2 | Nothing else changes: same dependencies direction, all tests green, coverage still verified. |
| R3 | Docs (CLAUDE.md, modules, decisions, templates) say which modules are JVM. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** an `android.*` import in a domain module **THEN** it does not compile | module type (and `LayerRulesTest`) |
| A2 | Full check and E2E green | pre-push check, `connectedDebugAndroidTest` |
| A3 | **GIVEN** a temporary `import android.content.Context` in `:feature:shows:domain` **WHEN** it compiles **THEN** the build fails with an unresolved reference | one-off probe, reverted; result in the PR |

## Decisions
[JVM domain and testing modules](../../docs/architecture/decisions.md) (owner decision).
