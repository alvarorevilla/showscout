# Module — directory layout

Package base: `com.alvarorevilla.showscout`.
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
app/                            showscout/{App,MainActivity,HiltTestRunner}
```
