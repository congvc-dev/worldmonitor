package app.worldmonitor.shared.domain.model

data class NewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val category: String,
    val publishedAt: Long,
    val countryIso: String?,
    val imageUrl: String?,
    val severity: Severity
)

enum class Severity { CRITICAL, HIGH, NORMAL, LOW }
