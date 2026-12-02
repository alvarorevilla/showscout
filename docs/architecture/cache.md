# Architecture — cache

`InMemoryShowCache` stores results keyed by the normalized query, with a TTL (default 3 minutes), guarded by a `Mutex`, using an injected `TimeSource` so expiry is testable without real waits.

- Only successful results are cached.
- The network call stays outside the lock.
- The repository is an app `@Singleton`, so the cache survives screen recreation.
