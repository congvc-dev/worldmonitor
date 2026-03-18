package app.worldmonitor.shared.domain.model

data class ConflictEvent(
    val id: String,
    val lat: Double,
    val lon: Double,
    val eventType: String,
    val fatalities: Int,
    val country: String,
    val date: Long,
    val source: String,
    val actors: List<String>,
    val severity: Severity
)
