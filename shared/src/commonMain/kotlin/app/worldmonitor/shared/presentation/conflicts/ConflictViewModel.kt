package app.worldmonitor.shared.presentation.conflicts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.worldmonitor.shared.domain.model.ConflictEvent
import app.worldmonitor.shared.domain.model.WorldMonitorError
import app.worldmonitor.shared.domain.usecase.GetConflictEventsUseCase
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

sealed class ConflictsUiState {
    data object Loading : ConflictsUiState()
    data class Success(
        val events: List<ConflictEvent>,
        val lastUpdated: Long
    ) : ConflictsUiState()
    data class Error(val error: WorldMonitorError) : ConflictsUiState()
}

class ConflictsViewModel(
    private val getConflictEventsUseCase: GetConflictEventsUseCase
) : ViewModel() {

    private val log = Logger.withTag("WM/ConflictViewModel")
    private val _uiState = MutableStateFlow<ConflictsUiState>(ConflictsUiState.Loading)
    val uiState: StateFlow<ConflictsUiState> = _uiState.asStateFlow()

    init {
        loadConflicts()
    }

    fun refresh() = loadConflicts()

    private fun loadConflicts() {
        viewModelScope.launch {
            _uiState.value = ConflictsUiState.Loading
            getConflictEventsUseCase()
                .catch { e ->
                    log.e(e) { "ConflictViewModel flow error" }
                    _uiState.value = ConflictsUiState.Error(WorldMonitorError.NetworkError(e))
                }
                .collect { result ->
                    result.fold(
                        onSuccess = { events ->
                            log.i { "loaded ${events.size} conflict events" }
                            _uiState.value = ConflictsUiState.Success(
                                events = events,
                                lastUpdated = Clock.System.now().toEpochMilliseconds()
                            )
                        },
                        onFailure = { e ->
                            _uiState.value = ConflictsUiState.Error(WorldMonitorError.NetworkError(e))
                        }
                    )
                }
        }
    }
}
