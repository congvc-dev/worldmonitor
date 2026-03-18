package app.worldmonitor.shared.data.remote

import app.worldmonitor.shared.data.model.ConflictsResponse
import app.worldmonitor.shared.data.model.MarketsResponse
import app.worldmonitor.shared.data.model.NewsResponse
import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class WorldMonitorApiClient {

    private val log = Logger.withTag("WM/ApiClient")

    private val httpClient = HttpClient {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
        install(HttpRequestRetry) {
            maxRetries = 3
            exponentialDelay()
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
        }
        install(Logging) {
            level = LogLevel.HEADERS
            logger = object : io.ktor.client.plugins.logging.Logger {
                override fun log(message: String) { log.d { message } }
            }
        }
        defaultRequest {
            url("https://worldmonitor.app")
        }
    }

    suspend fun fetchNews(
        category: String = "all",
        limit: Int = 50
    ): Result<NewsResponse> = runCatching {
        log.i { "fetchNews category=$category limit=$limit" }
        httpClient.get("/api/news") {
            parameter("category", category)
            parameter("limit", limit)
        }.body<NewsResponse>()
    }.onFailure { e -> log.e(e) { "fetchNews failed" } }

    suspend fun fetchMarkets(): Result<MarketsResponse> = runCatching {
        log.i { "fetchMarkets" }
        httpClient.get("/api/markets").body<MarketsResponse>()
    }.onFailure { e -> log.e(e) { "fetchMarkets failed" } }

    suspend fun fetchConflicts(
        limit: Int = 200,
        country: String? = null
    ): Result<ConflictsResponse> = runCatching {
        log.i { "fetchConflicts limit=$limit country=$country" }
        httpClient.get("/api/conflicts") {
            parameter("limit", limit)
            country?.let { parameter("country", it) }
        }.body<ConflictsResponse>()
    }.onFailure { e -> log.e(e) { "fetchConflicts failed" } }
}
