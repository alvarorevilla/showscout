# Archetype — BaseMviViewModel

`:core:architecture:presentation` · pkg `core.architecture.presentation`

```kotlin
abstract class BaseMviViewModel<S, E, F>(initialState: S) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    private var initialized = false

    /** Starts the screen once when first observed (lazy, idempotent). */
    val state: StateFlow<S> = _state
        .onStart { if (!initialized) { initialized = true; onInitialize() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initialState)

    private val _effect = Channel<F>(Channel.BUFFERED)
    val effect: Flow<F> = _effect.receiveAsFlow()

    protected val currentState: S get() = _state.value

    /** Single public entry point for the UI. */
    abstract fun onEvent(event: E)

    /** Pure: (state, event) -> new state. */
    protected abstract fun reduce(state: S, event: E): S

    protected open fun onInitialize() = Unit

    protected fun dispatch(event: E) = _state.update { reduce(it, event) }

    protected fun sendEffect(effect: F) {
        viewModelScope.launch { _effect.send(effect) }
    }

    private companion object { const val STOP_TIMEOUT_MS = 5_000L }
}
```
No work in `init {}`. Implementations: [viewmodel](../classes/viewmodel.md).
