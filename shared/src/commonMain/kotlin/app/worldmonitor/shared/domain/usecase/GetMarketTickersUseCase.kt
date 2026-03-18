package app.worldmonitor.shared.domain.usecase

import app.worldmonitor.shared.data.repository.MarketsRepository
import app.worldmonitor.shared.domain.model.MarketTicker
import kotlinx.coroutines.flow.Flow

class GetMarketTickersUseCase(private val marketsRepository: MarketsRepository) {
    operator fun invoke(): Flow<Result<List<MarketTicker>>> =
        marketsRepository.getMarketTickers()
}
