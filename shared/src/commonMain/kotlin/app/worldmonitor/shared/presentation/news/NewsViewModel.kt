package app.worldmonitor.shared.presentation.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.worldmonitor.shared.domain.model.NewsItem
import app.worldmonitor.shared.domain.model.WorldMonitorError
import app.worldmonitor.shared.domain.usecase.GetTopStoriesUseCase
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock

sealed class NewsUiState {
    data object Loading : NewsUiState()
    data class Success(
        val items: List<NewsItem>,
        val lastUpdated: Long,
        val isOffline: Boolean = false
    ) : NewsUiState()
    data class Error(val error: WorldMonitorError) : NewsUiState()
}

sealed class NewsUiIntent {
    data class LoadCategory(val category: String) : NewsUiIntent()
    data object Refresh : NewsUiIntent()
}

class NewsViewModel(
    private val getTopStoriesUseCase: GetTopStoriesUseCase
) : ViewModel() {

    private val log = Logger.withTag("WM/NewsViewModel")
    private val _uiState = MutableStateFlow<NewsUiState>(NewsUiState.Loading)
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    private var currentCategory = "all"

    init {
        loadNews(currentCategory)
    }

    fun dispatch(intent: NewsUiIntent) {
        when (intent) {
            is NewsUiIntent.LoadCategory -> {
                currentCategory = intent.category
                loadNews(intent.category)
            }
            NewsUiIntent.Refresh -> loadNews(currentCategory)
        }
    }

    private fun loadNews(category: String) {
        viewModelScope.launch {
            _uiState.value = NewsUiState.Loading
            getTopStoriesUseCase(category)
                .catch { e ->
                    log.e(e) { "NewsViewModel flow error" }
                    _uiState.value = NewsUiState.Error(WorldMonitorError.NetworkError(e))
                }
                .collect { result ->
                    result.fold(
                        onSuccess = { items ->
                            log.i { "loaded ${items.size} news items" }
                            _uiState.value = NewsUiState.Success(
                                items = items,
                                lastUpdated = Clock.System.now().toEpochMilliseconds()
                            )
                        },
                        onFailure = { e ->
                            log.e(e) { "news fetch error" }
                            _uiState.value = NewsUiState.Error(WorldMonitorError.NetworkError(e))
                        }
                    )
                }
        }
    }
}
