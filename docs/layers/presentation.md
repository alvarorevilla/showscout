# Layer — presentation (`:feature:shows:presentation`)

MVI with a reducer on top of `BaseMviViewModel`. No domain logic in composables.

| Package | Contents |
|---|---|
| `search` | `SearchState`, `SearchContent`, `SearchEvent`, `SearchEffect`, `SearchViewModel`, `SearchScreen` |
| `detail` | `DetailState`, `DetailEvent`, `DetailEffect`, `DetailViewModel` (assisted injection), `DetailScreen` |
| `model` | `ShowUiModel` + `Show.toUiModel()` |
| `navigation` | `SearchKey`, `DetailKey`, `showsEntries(...)` |

Rules
- One type per file: `XState.kt`, `XEvent.kt`, `XEffect.kt`.
- The UI calls `onEvent(event)`; state changes only through `reduce(state, event)`; one-off actions are `Effect`s (navigation).
- Stateful route (`XRoute`) owns the ViewModel; stateless `XScreen(state, onEvent)` is previewed once per state.
- `collectAsStateWithLifecycle`; `LazyColumn` items keyed by id; Coil `AsyncImage` with placeholder/error.

Templates: [state](../templates/classes/state.md) · [event](../templates/classes/event.md) · [effect](../templates/classes/effect.md) · [viewmodel](../templates/classes/viewmodel.md) · [screen](../templates/classes/screen.md) · [navigation entries](../templates/classes/navigation-entries.md) · [ui model](../templates/classes/ui-model.md)
