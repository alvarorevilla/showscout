# Module — directory layout

## Layout
Package base: `com.alvarorevilla.showscout`. Left column: module directory. Right column: packages inside it.
```
core/common/                    core/common/dispatchers
core/architecture/domain/       core/architecture/domain/{result,error,usecase}
core/architecture/data/         core/architecture/data/{datasource,repository,cache,di}
core/architecture/presentation/ core/architecture/presentation
core/network/                   core/network/di
core/designsystem/              core/designsystem/theme
core/ui/                        core/ui/{components,error}
core/testing/                   core/testing/{rules,time}
feature/shows/domain/           .../domain/{model,repository,usecase,error}
feature/shows/data/             .../data/{remote/{dto,mapper},cache,repository,di}
feature/shows/presentation/     .../presentation/{search,detail,model,navigation}
feature/shows/testing/          .../testing/{fakes,fixtures}
architecture-tests/             showscout/architecture/{LayerRulesTest,NamingRulesTest,InheritanceRulesTest}
app/                            showscout/{App,MainActivity,HiltTestRunner}
```

## Why
- **Feature × layer modules.** Each feature is split into `domain`, `data`, `presentation` and `testing`. The
  module boundary enforces the layer boundary at compile time: a composable cannot import a DTO because the
  presentation module does not depend on data. Package conventions alone cannot guarantee that.
- **`core/architecture` mirrors the feature layers.** Each base class lives in the module of the layer that uses
  it, so a feature layer sees only its own base (`data` sees `BaseRepository`, never `BaseMviViewModel`).
- **Other `core` modules by concern.** Network, design system, shared UI and testing change for different
  reasons and are consumed by different layers, so they are separate modules rather than one large `core`.
- **Packages follow the module path.** The package name tells where a class lives and which layer it belongs to,
  which keeps imports self-explanatory and matches each module's `namespace`.
- **Packages by role inside a module** (`remote`, `cache`, `repository`, `di`; `search`, `detail`, `navigation`).
  Related classes sit together and each template in [classes](../classes) maps to one predictable location.
- **`app/` stays minimal.** It only contains the application class, the activity and the test runner: it is the
  composition root, not a place for features.

## Notes
- A new feature copies the `feature/shows/` structure (`feature/<name>/{domain,data,presentation,testing}`) and is
  registered in `settings.gradle.kts` ([settings-and-conventions](settings-and-conventions.md)).
- One public type per file; the file name matches the type (`SearchState.kt`, `SearchEvent.kt`, `SearchEffect.kt`).
- Dependency rules between these modules: [dependency-rules](dependency-rules.md).
