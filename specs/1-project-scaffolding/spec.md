# Spec — ISSUE-1 Project scaffolding

> Superseded by #62: no dynamic color, the brand palette on every Android version (R7); the splash shows the "ShowScout" wordmark, not the app icon (R6).

| | |
|---|---|
| Issue | [#1](https://github.com/alvarorevilla/showscout/issues/1) |
| Milestone | v0.2.0 |
| Status | Approved |

## Context
Every later task plugs into this structure, so it must compile and run from day one: modules split by feature ×
layer, one place for build configuration (convention plugins), one place for versions (version catalog), and an
app that launches with its own theme, icon and splash screen.

## Scope
- Gradle wrapper 9.9.3 pinned with its SHA-256 checksum; Gradle daemon pinned to JDK 21.
- Version catalog with the latest stable versions of what this task uses.
- `build-logic` convention plugins: `showscout.android.application`, `.application.compose`, `.android.library`,
  `.android.library.compose`, `.android.feature`, `.hilt`, `.jvm.library`.
- The 13 production modules with their build files and project dependencies (`:architecture-tests` arrives in #2).
- `:app`: Hilt application, `MainActivity` with edge-to-edge, splash screen, adaptive launcher icon with a monochrome
  layer, and a placeholder screen showing the app name inside `ScoutTheme`.
- `:core:designsystem`: minimal `ScoutTheme` (Material 3, dynamic color with a fallback palette, light and dark).

## Out of scope
Feature code, networking, quality tooling (#2), navigation (#14).

## Requirements
| Id | Requirement |
|---|---|
| R1 | The project builds with `./gradlew assembleDebug` using only the wrapper (no local Gradle install). |
| R2 | compileSdk / targetSdk 37, minSdk 26, JVM 17 bytecode, Kotlin warnings are errors, in every module. |
| R3 | Module dependencies follow [dependency-rules](../../docs/templates/modules/dependency-rules.md); no module declares its own repositories. |
| R4 | The app launches and shows the app name on a themed screen. |
| R5 | The launcher icon is adaptive and has a monochrome layer (themed icons on Android 13+). |
| R6 | The splash screen shows the app icon on the brand background on every supported Android version. |
| R7 | `ScoutTheme` uses dynamic color on Android 12+ and a fixed brand palette below; it follows the system light/dark setting. |
| R8 | `versionName` is `0.2.0` and `versionCode` is derived from it: `major × 10000 + minor × 100 + patch` = `200`. |

## Acceptance scenarios
| Id | Scenario | Proven by |
|---|---|---|
| A1 | **GIVEN** a clean clone **WHEN** `./gradlew assembleDebug` runs **THEN** the build succeeds | Command, run before every push |
| A2 | **GIVEN** the app is installed **WHEN** `MainActivity` starts **THEN** the app name is displayed | `MainActivityTest` (Robolectric) |
| A3 | **GIVEN** a device **WHEN** the app is launched from the launcher **THEN** the splash screen shows the icon and the placeholder screen follows | Manual check on the phone |
| A4 | **GIVEN** themed icons enabled (Android 13+) **WHEN** looking at the launcher **THEN** the icon uses the monochrome layer | Manual check on the phone |
| A5 | **GIVEN** system dark mode **WHEN** the app is open **THEN** the screen uses the dark color scheme | Manual check on the phone |
| A6 | **GIVEN** the debug APK **WHEN** its manifest is inspected **THEN** `versionName=0.2.0`, `versionCode=200` | `apkanalyzer manifest version-name / version-code` |

## Decisions
Recorded in [decisions](../../docs/architecture/decisions.md): SDK 37, JDK 21 daemon, wrapper checksum, warnings as
errors, configuration cache, Hilt and `ScoutTheme` from the first task, adaptive icon with monochrome layer,
`core-splashscreen`, `versionCode` derived from `versionName`.
