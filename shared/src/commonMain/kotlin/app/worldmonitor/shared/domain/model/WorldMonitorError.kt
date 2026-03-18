package app.worldmonitor.shared.domain.model

sealed class WorldMonitorError {
    data class NetworkError(val cause: Throwable) : WorldMonitorError()
    data class ParseError(val cause: Throwable) : WorldMonitorError()
    data class CacheError(val cause: Throwable) : WorldMonitorError()
    data class WebSocketError(val cause: Throwable) : WorldMonitorError()
    data object OfflineError : WorldMonitorError()

    fun userMessage(): String = when (this) {
        is NetworkError -> "Network error. Please check your connection."
        is ParseError -> "Data format error. Please try again."
        is CacheError -> "Storage error. Please restart the app."
        is WebSocketError -> "Live data connection lost. Reconnecting…"
        OfflineError -> "You're offline. Showing cached data."
    }
}
