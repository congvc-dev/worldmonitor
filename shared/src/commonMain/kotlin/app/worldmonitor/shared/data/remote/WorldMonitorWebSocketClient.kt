package app.worldmonitor.shared.data.remote

import app.worldmonitor.shared.data.model.MarketDto
import app.worldmonitor.shared.data.model.WsAlertMessage
import app.worldmonitor.shared.data.model.WsMarketMessage
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.sample
import kotlinx.serialization.json.Json

class WorldMonitorWebSocketClient(
    engine: HttpClientEngine? = null
) {
    private val log = Logger.withTag("WM/WebSocket")

    private val client = if (engine != null) {
        HttpClient(engine) { install(WebSockets) }
    } else {
        HttpClient { install(WebSockets) }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val relayUrl = "wss://relay.worldmonitor.app"

    /**
     * Market ticker stream — sampled at 300 ms to prevent back-pressure overload.
     */
    fun subscribeMarkets(): Flow<MarketDto> = flow {
        log.i { "subscribeMarkets connecting to $relayUrl" }
        client.webSocket(relayUrl) {
            send(Frame.Text("""{"subscribe":"markets"}"""))
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    // Capture text once — readText() consumes the frame
                    val text = frame.readText()
                    runCatching {
                        val msg = json.decodeFromString<WsMarketMessage>(text)
                        msg.data
                    }.onSuccess { ticker ->
                        ticker?.let { emit(it) }
                    }.onFailure { e ->
                        log.w(e) { "markets decode failed: $text" }
                    }
                }
            }
        }
    }.retryWhen { cause, attempt ->
        // Retry on any non-cancellation exception up to 10 times (reconnect loop)
        if (cause is CancellationException) {
            false
        } else {
            log.w { "markets WS disconnected attempt=$attempt: ${cause.message}" }
            attempt < 10
        }
    }.sample(300L)
     .flowOn(Dispatchers.IO)

    /**
     * Alert stream — NOT sampled; every alert must deliver without delay.
     */
    fun subscribeAlerts(): Flow<WsAlertMessage> = flow {
        log.i { "subscribeAlerts connecting to $relayUrl" }
        client.webSocket(relayUrl) {
            send(Frame.Text("""{"subscribe":"alerts"}"""))
            for (frame in incoming) {
                if (frame is Frame.Text) {
                    val text = frame.readText()
                    runCatching {
                        json.decodeFromString<WsAlertMessage>(text)
                    }.onSuccess { alert ->
                        log.i { "alert received type=${alert.type} severity=${alert.severity}" }
                        emit(alert)
                    }.onFailure { e ->
                        log.w(e) { "alerts decode failed: $text" }
                    }
                }
            }
        }
    }.retryWhen { cause, attempt ->
        if (cause is CancellationException) {
            false
        } else {
            log.w { "alerts WS disconnected attempt=$attempt: ${cause.message}" }
            attempt < 10
        }
    }.flowOn(Dispatchers.IO)
    // NO .sample() on alerts — every alert must deliver
}
