package app.worldmonitor.shared.domain.model

data class MarketTicker(
    val symbol: String,
    val exchange: String,
    val price: Double,
    val changePct: Double,
    val assetType: AssetType,
    val updatedAt: Long
)

enum class AssetType { INDEX, CRYPTO, COMMODITY, FOREX, STOCK }
