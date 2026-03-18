package app.worldmonitor.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MarketDto(
    @SerialName("symbol") val symbol: String,
    @SerialName("exchange") val exchange: String,
    @SerialName("price") val price: Double,
    @SerialName("changePct") val changePct: Double,
    @SerialName("assetType") val assetType: String,
    @SerialName("updatedAt") val updatedAt: Long
)

@Serializable
data class MarketsResponse(
    @SerialName("tickers") val tickers: List<MarketDto>
)

// WebSocket message wrapper
@Serializable
data class WsMarketMessage(
    @SerialName("type") val type: String,
    @SerialName("data") val data: MarketDto? = null
)
