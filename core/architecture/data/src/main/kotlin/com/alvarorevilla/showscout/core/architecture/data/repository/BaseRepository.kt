package com.alvarorevilla.showscout.core.architecture.data.repository

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.result.onSuccess

abstract class BaseRepository {

    /** A cached value if valid, else [fetch]; only a success is stored. */
    protected suspend fun <K : Any, V : Any> cacheFirst(
        key: K,
        read: suspend (K) -> V?,
        write: suspend (K, V) -> Unit,
        fetch: suspend () -> Outcome<V, DataError>
    ): Outcome<V, DataError> {
        read(key)?.let { return Outcome.Success(it) }
        return fetch().onSuccess { fresh -> write(key, fresh) }
    }
}
