package app.worldmonitor.shared.data.repository.base

import app.worldmonitor.shared.domain.model.WorldMonitorError
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * DRY base for stale-while-revalidate pattern.
 *
 * Subclasses only override:
 *   fetch()   — network call returning T
 *   save(T)   — SQLDelight INSERT OR REPLACE
 *   load()    — SQLDelight Flow<T?>
 *   ttlMs     — cache TTL in milliseconds
 *
 * Emits:
 *   1. Cached result immediately (if any)
 *   2. If stale → fetch() → save() → re-emit fresh value
 *   3. If empty → fetch() → save() → emit or WorldMonitorError
 *   4. Network failure + cache exists → serve cache + emit offline indicator
 *   5. Network failure + no cache → emit WorldMonitorError.NetworkError
 */
abstract class NetworkBoundResource<T> {

    protected val log = Logger.withTag("WM/NetworkBoundResource")

    abstract val ttlMs: Long
    abstract suspend fun fetch(): Result<T>
    abstract suspend fun save(data: T)
    abstract fun load(): Flow<T?>
    abstract fun currentTimeMs(): Long

    data class ResourceState<T>(
        val data: T?,
        val isLoading: Boolean = false,
        val error: WorldMonitorError? = null,
        val isStale: Boolean = false
    )

    fun asFlow(): Flow<ResourceState<T>> = flow {
        // Step 1: emit cached data immediately (stale or not)
        val cached = load().first()
        if (cached != null) {
            emit(ResourceState(data = cached, isLoading = false))
        } else {
            emit(ResourceState(data = null, isLoading = true))
        }

        // Step 2: if cache is fresh, just stream DB updates — no network call
        val isStale = isStale()
        if (!isStale && cached != null) {
            // Skip the initial snapshot (already emitted above); tail the live DB Flow
            emitAll(load().map { ResourceState(data = it) })
            return@flow
        }

        // Step 3: fetch from network (cache is stale or empty)
        fetch().fold(
            onSuccess = { fresh ->
                save(fresh)
                // DB now updated — emit live stream from here
                emitAll(load().map { ResourceState(data = it) })
            },
            onFailure = { cause ->
                val error = WorldMonitorError.NetworkError(cause)
                log.e(cause) { "NetworkBoundResource fetch failed" }
                if (cached != null) {
                    // Serve stale cache with offline indicator
                    emit(ResourceState(data = cached, error = error, isStale = true))
                    emitAll(load().map { ResourceState(data = it, error = error, isStale = true) })
                } else {
                    // No cache + no network → terminal error state
                    emit(ResourceState(data = null, error = error))
                }
            }
        )
    }

    private suspend fun isStale(): Boolean {
        val lastFetch = lastFetchedAt() ?: return true
        return (currentTimeMs() - lastFetch) > ttlMs
    }

    /** Override to return the timestamp of the last successful cache write, or null if empty. */
    open suspend fun lastFetchedAt(): Long? = null
}
