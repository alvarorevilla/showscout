package com.alvarorevilla.showscout.core.architecture.data.repository

import com.alvarorevilla.showscout.core.architecture.domain.error.DataError
import com.alvarorevilla.showscout.core.architecture.domain.result.Outcome
import com.alvarorevilla.showscout.core.architecture.domain.result.onSuccess

/** Base for repository implementations; provides the shared cache-first read policy. */
public abstract class BaseRepository {

    /**
     * Returns a valid cached value without touching the network; otherwise fetches and stores the
     * result only when it is a success, so a transient failure is never served from cache.
     *
     * @param key already-normalized cache key.
     * @param read the cached value, or `null` if missing or expired (TTL is the cache's concern).
     * @param write stores a fresh successful value.
     * @param fetch remote call, already wrapped in `safeCall`.
     */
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
