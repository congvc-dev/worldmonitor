package app.worldmonitor.shared.presentation.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.worldmonitor.shared.domain.model.ConflictEvent
import app.worldmonitor.shared.domain.model.Severity
import app.worldmonitor.shared.domain.model.WorldMonitorError
import app.worldmonitor.shared.domain.usecase.GetConflictEventsUseCase
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private const val MAP_FEATURE_CEILING = 2000

sealed class MapUiState {
    data object Loading : MapUiState()
    data class Success(
        val features: List<ConflictEvent>,
        val wasTruncated: Boolean = false,
        val totalRaw: Int = 0
    ) : MapUiState()
    data class Error(val error: WorldMonitorError) : MapUiState()
}

class MapViewModel(
    private val getConflictEventsUseCase: GetConflictEventsUseCase,
    private val analyticsLogger: ((String, Map<String, Any>) -> Unit)? = null
) : ViewModel() {

    private val log = Logger.withTag("WM/MapViewModel")
    private val _uiState = MutableStateFlow<MapUiState>(MapUiState.Loading)
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    init {
        loadMapFeatures()
    }

    fun refresh() = loadMapFeatures()

    private fun loadMapFeatures() {
        viewModelScope.launch {
            getConflictEventsUseCase()
                .catch { e ->
                    log.e(e) { "MapViewModel flow error" }
                    _uiState.value = MapUiState.Error(WorldMonitorError.NetworkError(e))
                }
                .collect { result ->
                    result.fold(
                        onSuccess = { events ->
                            val totalRaw = events.size
                            // Enforce 2000-feature ceiling — sorted by severity descending
                            val sorted = events.sortedByDescending { it.severity.ordinal }
                            val capped = sorted.take(MAP_FEATURE_CEILING)
                            val wasTruncated = totalRaw > MAP_FEATURE_CEILING

                            if (wasTruncated) {
                                log.w { "map_feature_truncated: raw=$totalRaw capped=$MAP_FEATURE_CEILING" }
                                analyticsLogger?.invoke(
                                    "map_feature_truncated",
                                    mapOf("raw_count" to totalRaw, "cap" to MAP_FEATURE_CEILING)
                                )
                            }

                            log.i { "map features: capped=${capped.size} truncated=$wasTruncated" }
                            _uiState.value = MapUiState.Success(
                                features = capped,
                                wasTruncated = wasTruncated,
                                totalRaw = totalRaw
                            )
                        },
                        onFailure = { e ->
                            _uiState.value = MapUiState.Error(WorldMonitorError.NetworkError(e))
                        }
                    )
                }
        }
    }
}
