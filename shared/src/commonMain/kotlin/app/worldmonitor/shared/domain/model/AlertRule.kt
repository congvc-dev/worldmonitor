package app.worldmonitor.shared.domain.model

data class AlertRule(
    val id: String,
    val type: AlertRuleType,
    val name: String,
    val configJson: String,
    val enabled: Boolean,
    val createdAt: Long,
    val lastFired: Long?
)

enum class AlertRuleType { KEYWORD_NEWS, MARKET_MOVE, CONFLICT_ESCALATION, REGION_VESSEL }
