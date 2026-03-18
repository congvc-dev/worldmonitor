package app.worldmonitor.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ConflictEventDto(
    @SerialName("id") val id: String,
    @SerialName("lat") val lat: Double,
    @SerialName("lon") val lon: Double,
    @SerialName("eventType") val eventType: String,
    @SerialName("fatalities") val fatalities: Int = 0,
    @SerialName("country") val country: String,
    @SerialName("date") val date: Long,
    @SerialName("source") val source: String,
    @SerialName("actors") val actors: List<String> = emptyList()
)

@Serializable
data class ConflictsResponse(
    @SerialName("events") val events: List<ConflictEventDto>,
    @SerialName("total") val total: Int = 0
)
