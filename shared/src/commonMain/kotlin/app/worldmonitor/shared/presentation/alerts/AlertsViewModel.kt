package app.worldmonitor.shared.presentation.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.worldmonitor.shared.domain.model.AlertRule
import app.worldmonitor.shared.domain.model.AlertRuleType
import app.worldmonitor.shared.domain.model.WorldMonitorError
import app.worldmonitor.shared.domain.usecase.GetAlertsUseCase
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed class AlertsUiState {
    data object Loading : AlertsUiState()
    data class Success(val rules: List<AlertRule>) : AlertsUiState()
    data class Error(val error: WorldMonitorError) : AlertsUiState()
}

sealed class AlertsUiIntent {
    data class CreateRule(
        val type: AlertRuleType,
        val name: String,
        val configJson: String
    ) : AlertsUiIntent()
    data class ToggleRule(val id: String, val enabled: Boolean) : AlertsUiIntent()
    data class DeleteRule(val id: String) : AlertsUiIntent()
}

class AlertsViewModel(
    private val getAlertsUseCase: GetAlertsUseCase
) : ViewModel() {

    private val log = Logger.withTag("WM/AlertsViewModel")
    private val _uiState = MutableStateFlow<AlertsUiState>(AlertsUiState.Loading)
    val uiState: StateFlow<AlertsUiState> = _uiState.asStateFlow()

    init {
        observeRules()
    }

    fun dispatch(intent: AlertsUiIntent) {
        when (intent) {
            is AlertsUiIntent.CreateRule -> createRule(intent.type, intent.name, intent.configJson)
            is AlertsUiIntent.ToggleRule -> toggleRule(intent.id, intent.enabled)
            is AlertsUiIntent.DeleteRule -> deleteRule(intent.id)
        }
    }

    private fun observeRules() {
        viewModelScope.launch {
            getAlertsUseCase.getAlertRules()
                .catch { e ->
                    log.e(e) { "AlertsViewModel observe error" }
                    _uiState.value = AlertsUiState.Error(WorldMonitorError.CacheError(e))
                }
                .collect { rules ->
                    log.i { "alert rules updated count=${rules.size}" }
                    _uiState.value = AlertsUiState.Success(rules)
                }
        }
    }

    private fun createRule(type: AlertRuleType, name: String, configJson: String) {
        viewModelScope.launch {
            runCatching { getAlertsUseCase.createRule(type, name, configJson) }
                .onFailure { e ->
                    log.e(e) { "createRule failed" }
                    _uiState.value = AlertsUiState.Error(WorldMonitorError.CacheError(e))
                }
        }
    }

    private fun toggleRule(id: String, enabled: Boolean) {
        viewModelScope.launch {
            runCatching { getAlertsUseCase.toggleRule(id, enabled) }
                .onFailure { e -> log.e(e) { "toggleRule failed id=$id" } }
        }
    }

    private fun deleteRule(id: String) {
        viewModelScope.launch {
            runCatching { getAlertsUseCase.deleteRule(id) }
                .onFailure { e -> log.e(e) { "deleteRule failed id=$id" } }
        }
    }
}
