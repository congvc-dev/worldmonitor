package app.worldmonitor.shared.presentation.markets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.worldmonitor.shared.domain.model.MarketTicker
import app.worldmonitor.shared.domain.model.WorldMonitorError
import app.worldmonitor.shared.domain.usecase.GetMarketTickersUseCase
import app.worldmonitor.shared.domain.usecase.SubscribeLiveDataUseCase
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

sealed class MarketsUiState {
    data object Loading : MarketsUiState()
    data class Success(
        val tickers: List<MarketTicker>,
        val lastUpdated: Long,
        val isLive: Boolean = false
    ) : MarketsUiState()
    data class Error(val error: WorldMonitorError) : MarketsUiState()
}

class MarketsViewModel(
    private val getMarketTickersUseCase: GetMarketTickersUseCase,
    private val subscribeLiveDataUseCase: SubscribeLiveDataUseCase
) : ViewModel() {

    private val log = Logger.withTag("WM/MarketsViewModel")
    private val _uiState = MutableStateFlow<MarketsUiState>(MarketsUiState.Loading)
    val uiState: StateFlow<MarketsUiState> = _uiState.asStateFlow()

    init {
        loadMarkets()
        subscribeLiveMarkets()
    }

    fun refresh() = loadMarkets()

    private fun loadMarkets() {
        viewModelScope.launch {
            getMarketTickersUseCase()
                .catch { e ->
                    log.e(e) { "MarketsViewModel flow error" }
                    _uiState.value = MarketsUiState.Error(WorldMonitorError.NetworkError(e))
                }
                .collect { result ->
                    result.fold(
                        onSuccess = { tickers ->
                            log.i { "loaded ${tickers.size} tickers" }
                            _uiState.value = MarketsUiState.Success(
                                tickers = tickers,
                                lastUpdated = Clock.System.now().toEpochMilliseconds()
                            )
                        },
                        onFailure = { e ->
                            _uiState.value = MarketsUiState.Error(WorldMonitorError.NetworkError(e))
                        }
                    )
                }
        }
    }

    private fun subscribeLiveMarkets() {
        viewModelScope.launch {
            subscribeLiveDataUseCase.liveMarkets()
                .catch { e -> log.w(e) { "live markets stream error" } }
                .collect { ticker ->
                    val current = _uiState.value
                    if (current is MarketsUiState.Success) {
                        val updated = current.tickers.map {
                            if (it.symbol == ticker.symbol) ticker else it
                        }
                        _uiState.value = current.copy(
                            tickers = updated,
                            lastUpdated = Clock.System.now().toEpochMilliseconds(),
                            isLive = true
                        )
                    }
                }
        }
    }
}
