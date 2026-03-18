package app.worldmonitor.shared.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AlertRuleDto(
    @SerialName("id") val id: String,
    @SerialName("type") val type: String,
    @SerialName("name") val name: String,
    @SerialName("configJson") val configJson: String,
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("createdAt") val createdAt: Long,
    @SerialName("lastFired") val lastFired: Long? = null
)

@Serializable
data class WsAlertMessage(
    @SerialName("type") val type: String,
    @SerialName("ruleId") val ruleId: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("body") val body: String? = null,
    @SerialName("severity") val severity: String = "NORMAL"
)
