package app.worldmonitor.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NewsDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("summary") val summary: String,
    @SerialName("source") val source: String,
    @SerialName("category") val category: String,
    @SerialName("publishedAt") val publishedAt: Long,
    @SerialName("countryIso") val countryIso: String? = null,
    @SerialName("imageUrl") val imageUrl: String? = null,
    @SerialName("severity") val severity: String = "NORMAL"
)

@Serializable
data class NewsResponse(
    @SerialName("items") val items: List<NewsDto>,
    @SerialName("total") val total: Int = 0
)
