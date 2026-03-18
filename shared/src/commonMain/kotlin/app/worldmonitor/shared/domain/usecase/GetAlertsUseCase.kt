package app.worldmonitor.shared.domain.usecase

import app.worldmonitor.shared.data.repository.AlertsRepository
import app.worldmonitor.shared.domain.model.AlertRule
import app.worldmonitor.shared.domain.model.AlertRuleType
import kotlinx.coroutines.flow.Flow

class GetAlertsUseCase(private val alertsRepository: AlertsRepository) {
    fun getAlertRules(): Flow<List<AlertRule>> = alertsRepository.getAlertRules()

    suspend fun createRule(type: AlertRuleType, name: String, configJson: String): AlertRule =
        alertsRepository.createAlertRule(type, name, configJson)

    suspend fun toggleRule(id: String, enabled: Boolean) =
        alertsRepository.toggleAlertRule(id, enabled)

    suspend fun deleteRule(id: String) = alertsRepository.deleteAlertRule(id)
}
