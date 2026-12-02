# Directory layout

```
feature/shows/
  domain/        .../feature/shows/domain/{model,repository,usecase,error}
  data/          .../data/{remote/{dto,mapper},cache,repository,di}
  presentation/  .../presentation/{search,detail}
core/
  common/        .../core/common/{result,dispatchers}
  network/       .../core/network/di
  designsystem/  .../core/designsystem/theme
  ui/            .../core/ui/components
  testing/       .../core/testing/{rules,fakes,fixtures}
app/             .../showscout/{App,MainActivity,navigation}
```
Package base: `com.alvarorevilla.showscout`.
