# Layer — data (`:feature:shows:data`)

Implements the domain contracts and isolates infrastructure. DTOs never leave this module.

| Package | Contents |
|---|---|
| `remote` | `TvMazeApi`, `ShowRemoteDataSource` (+ impl extends `BaseDataSource`) |
| `remote.dto` | `@Serializable` DTOs (all fields nullable) |
| `remote.mapper` | `ShowDto.toDomain()`; HTML stripped from the summary |
| `cache` | `ShowSearchCacheDataSource`, `ShowDetailCacheDataSource` (over `InMemoryCache`) |
| `repository` | `ShowRepositoryImpl` (extends `BaseRepository`, uses `cacheFirst`) |
| `di` | `ShowDataModule` (Hilt bindings, `TvMazeApi` from Retrofit) |

Endpoints: `GET search/shows?q={query}` (max 10 results, no paging) · `GET shows/{id}`.

Templates: [dto](../templates/classes/dto.md) · [mapper](../templates/classes/mapper.md) · [api](../templates/classes/api.md) · [remote data source](../templates/classes/remote-data-source.md) · [cache data source](../templates/classes/cache-data-source.md) · [repository](../templates/classes/repository.md) · [di module](../templates/classes/di-module.md)
