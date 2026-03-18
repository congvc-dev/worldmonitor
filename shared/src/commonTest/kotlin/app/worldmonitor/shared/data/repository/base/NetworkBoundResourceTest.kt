package app.worldmonitor.shared.data.repository.base

import app.cash.turbine.test
import app.worldmonitor.shared.domain.model.WorldMonitorError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NetworkBoundResourceTest {

    // ---------------------------------------------------------------
    // Helpers — aligned with actual NetworkBoundResource contract:
    //   isStale() calls lastFetchedAt(); no isStale(cached) override.
    // ---------------------------------------------------------------

    /**
     * Build a test resource.
     * @param fetchResult the Result returned by fetch()
     * @param cached      pre-populated value in the "DB" (null = empty cache)
     * @param lastFetched timestamp returned by lastFetchedAt() (null = cache empty → always stale)
     * @param ttlMs       cache TTL — set to 0 to force stale, Long.MAX_VALUE for always-fresh
     */
    private fun resource(
        fetchResult: Result<String>,
        cached: String? = null,
        lastFetched: Long? = null,
        ttlMs: Long = 0L,          // 0 = always stale by default
        onSave: (String) -> Unit = {}
    ): NetworkBoundResource<String> = object : NetworkBoundResource<String>() {
        override val ttlMs: Long = ttlMs
        private var savedData: String? = cached

        override fun currentTimeMs() = 1_700_000_000_000L  // fixed time for determinism
        override suspend fun fetch(): Result<String> = fetchResult
        override suspend fun save(data: String) {
            savedData = data
            onSave(data)
        }
        override fun load(): Flow<String?> = flowOf(savedData)
        override suspend fun lastFetchedAt(): Long? = lastFetched
    }

    // ---------------------------------------------------------------
    // Test: empty cache, successful fetch → Loading then Success
    // ---------------------------------------------------------------

    @Test
    fun `empty cache successful fetch emits loading then data`() = runTest {
        val r = resource(
            fetchResult = Result.success("fetched_value"),
            cached = null,
            lastFetched = null   // null → isStale returns true
        )
        r.asFlow().test {
            // First emission: no cache → isLoading = true
            val loading = awaitItem()
            assertTrue(loading.isLoading)
            assertNull(loading.data)

            // After fetch + save → DB re-emits the saved value
            val success = awaitItem()
            assertEquals("fetched_value", success.data)
            assertNull(success.error)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---------------------------------------------------------------
    // Test: stale cache → immediate cache → then fresh fetch
    // ---------------------------------------------------------------

    @Test
    fun `stale cache emits cached data first then fresh`() = runTest {
        val r = resource(
            fetchResult = Result.success("fresh_value"),
            cached = "cached_value",
            lastFetched = 0L,    // very old → isStale = true
            ttlMs = 60_000L
        )
        r.asFlow().test {
            // Step 1: cached data emitted immediately (isLoading = false)
            val cachedItem = awaitItem()
            assertEquals("cached_value", cachedItem.data)
            assertNull(cachedItem.error)

            // Step 2: after fetch + save, DB emits updated value
            val freshItem = awaitItem()
            assertEquals("fresh_value", freshItem.data)
            assertNull(freshItem.error)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---------------------------------------------------------------
    // Test: network failure with cache → serve stale with OfflineError
    // ---------------------------------------------------------------

    @Test
    fun `network failure with cache emits stale data with OfflineError`() = runTest {
        val r = resource(
            fetchResult = Result.failure(java.io.IOException("no network")),
            cached = "cached_value",
            lastFetched = 0L,    // old → stale
            ttlMs = 60_000L
        )
        r.asFlow().test {
            // Cached data first
            awaitItem()

            // After failed fetch → stale cache served with error flag
            val offlineItem = awaitItem()
            assertEquals("cached_value", offlineItem.data)
            assertIs<WorldMonitorError.NetworkError>(offlineItem.error)
            assertTrue(offlineItem.isStale)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---------------------------------------------------------------
    // Test: network failure with no cache → NetworkError state
    // ---------------------------------------------------------------

    @Test
    fun `network failure no cache emits NetworkError state`() = runTest {
        val r = resource(
            fetchResult = Result.failure(java.io.IOException("no network")),
            cached = null,
            lastFetched = null
        )
        r.asFlow().test {
            // Loading first
            awaitItem()

            // Terminal error
            val errorItem = awaitItem()
            assertNull(errorItem.data)
            assertIs<WorldMonitorError.NetworkError>(errorItem.error)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---------------------------------------------------------------
    // Test: fresh cache (within TTL) → no network call, serve cache
    // ---------------------------------------------------------------

    @Test
    fun `fresh cache within ttl skips network and streams db`() = runTest {
        val now = 1_700_000_000_000L
        val r = resource(
            fetchResult = Result.success("should_not_appear"),
            cached = "cached_value",
            lastFetched = now,         // fetched right now
            ttlMs = Long.MAX_VALUE     // TTL = max → cache is always fresh
        )
        r.asFlow().test {
            val item = awaitItem()
            assertEquals("cached_value", item.data)
            assertNull(item.error)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
