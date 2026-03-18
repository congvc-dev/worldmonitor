package app.worldmonitor.shared.domain.usecase

import app.worldmonitor.shared.data.model.WsAlertMessage
import app.worldmonitor.shared.data.repository.AlertsRepository
import app.worldmonitor.shared.data.repository.MarketsRepository
import app.worldmonitor.shared.domain.model.MarketTicker
import kotlinx.coroutines.flow.Flow

class SubscribeLiveDataUseCase(
    private val marketsRepository: MarketsRepository,
    private val alertsRepository: AlertsRepository
) {
    /** Sampled at 300ms inside WebSocket client */
    fun liveMarkets(): Flow<MarketTicker> = marketsRepository.liveMarketStream()

    /** NOT sampled — every alert must deliver */
    fun liveAlerts(): Flow<WsAlertMessage> = alertsRepository.liveAlerts()
}
