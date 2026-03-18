package app.worldmonitor.shared.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.worldmonitor.shared.data.local.WorldMonitorDatabase
import app.worldmonitor.shared.data.remote.WorldMonitorApiClient
import app.worldmonitor.shared.data.remote.WorldMonitorWebSocketClient
import app.worldmonitor.shared.data.repository.base.NetworkBoundResource
import app.worldmonitor.shared.data.repository.mapper.toAssetType
import app.worldmonitor.shared.data.repository.mapper.toDomain
import app.worldmonitor.shared.domain.model.AssetType
import app.worldmonitor.shared.domain.model.MarketTicker
import app.worldmonitor.shared.domain.model.WorldMonitorError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

class MarketsRepository(
    private val apiClient: WorldMonitorApiClient,
    private val wsClient: WorldMonitorWebSocketClient,
    private val db: WorldMonitorDatabase
) {
    private val queries get() = db.worldMonitorDatabaseQueries

    fun getMarketTickers(): Flow<Result<List<MarketTicker>>> {
        return object : NetworkBoundResource<List<MarketTicker>>() {
            override val ttlMs: Long = 60 * 1_000L // 1 minute

            override suspend fun fetch(): Result<List<MarketTicker>> =
                apiClient.fetchMarkets().map { response ->
                    response.tickers.map { it.toDomain() }
                }

            override suspend fun save(data: List<MarketTicker>) {
                val now = currentTimeMs()
                data.forEach { ticker ->
                    queries.insertOrReplaceTicker(
                        symbol = ticker.symbol,
                        exchange = ticker.exchange,
                        price = ticker.price,
                        change_pct = ticker.changePct,
                        asset_type = ticker.assetType.name,
                        updated_at = ticker.updatedAt
                    )
                }
            }

            override fun load(): Flow<List<MarketTicker>?> =
                queries.selectAllTickers().asFlow().mapToList(Dispatchers.Default).map { rows ->
                    rows.map { row ->
                        MarketTicker(
                            symbol = row.symbol,
                            exchange = row.exchange,
                            price = row.price,
                            changePct = row.change_pct,
                            assetType = row.asset_type.toAssetType(),
                            updatedAt = row.updated_at
                        )
                    }.ifEmpty { null }
                }

            override fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

            override suspend fun lastFetchedAt(): Long? =
                queries.selectLatestTickerUpdatedAt().executeAsOneOrNull()?.MAX
        }.asFlow().map { state ->
            when {
                state.error != null && state.data == null ->
                    Result.failure(Exception(state.error.userMessage()))
                state.data != null ->
                    Result.success(state.data)
                else ->
                    Result.success(emptyList())
            }
        }
    }

    /** Live WebSocket stream — sampled at 300ms inside the WS client. */
    fun liveMarketStream(): Flow<MarketTicker> =
        wsClient.subscribeMarkets().map { it.toDomain() }
}
