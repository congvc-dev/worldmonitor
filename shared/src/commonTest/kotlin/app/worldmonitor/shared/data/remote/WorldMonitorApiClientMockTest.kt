package app.worldmonitor.shared.data.remote

import app.worldmonitor.shared.data.model.NewsResponse
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WorldMonitorApiClientMockTest {

    private val sampleNewsJson = """
        {
          "items": [
            {
              "id": "item-1",
              "title": "Test Headline",
              "summary": "Test summary body",
              "source": "AP",
              "category": "breaking",
              "publishedAt": 1700000000000,
              "severity": "HIGH"
            }
          ],
          "total": 1
        }
    """.trimIndent()

    private val sampleMarketsJson = """
        {
          "tickers": [
            {
              "symbol": "BTC-USD",
              "exchange": "Crypto",
              "price": 65000.0,
              "changePct": 2.5,
              "assetType": "CRYPTO",
              "updatedAt": 1700000000000
            }
          ]
        }
    """.trimIndent()

    // Validate that our DTOs deserialize correctly from expected API shapes
    @Test
    fun `NewsResponse deserializes from JSON`() {
        val response = Json { ignoreUnknownKeys = true }.decodeFromString<NewsResponse>(sampleNewsJson)
        assertEquals(1, response.items.size)
        assertEquals("item-1", response.items.first().id)
        assertEquals("Test Headline", response.items.first().title)
        assertEquals("HIGH", response.items.first().severity)
    }

    @Test
    fun `MarketsResponse deserializes from JSON`() {
        val response = Json { ignoreUnknownKeys = true }
            .decodeFromString<app.worldmonitor.shared.data.model.MarketsResponse>(sampleMarketsJson)
        assertEquals(1, response.tickers.size)
        assertEquals("BTC-USD", response.tickers.first().symbol)
        assertEquals(65000.0, response.tickers.first().price)
        assertEquals(2.5, response.tickers.first().changePct)
    }

    @Test
    fun `ConflictsResponse deserializes from JSON`() {
        val json = """
            {
              "events": [
                {
                  "id": "evt-1",
                  "lat": 48.5,
                  "lon": 32.1,
                  "eventType": "BATTLE",
                  "fatalities": 5,
                  "country": "Ukraine",
                  "date": 1700000000000,
                  "source": "GDELT",
                  "actors": ["Armed Forces of Ukraine", "Russia - Military Forces"]
                }
              ],
              "total": 1
            }
        """.trimIndent()

        val response = Json { ignoreUnknownKeys = true }
            .decodeFromString<app.worldmonitor.shared.data.model.ConflictsResponse>(json)
        assertEquals(1, response.events.size)
        val event = response.events.first()
        assertEquals("evt-1", event.id)
        assertEquals(48.5, event.lat)
        assertEquals(5, event.fatalities)
        assertEquals(2, event.actors.size)
    }

    @Test
    fun `WsMarketMessage deserializes from JSON`() {
        val json = """
            {
              "type": "market",
              "data": {
                "symbol": "SPY",
                "exchange": "NYSE",
                "price": 480.25,
                "changePct": 0.75,
                "assetType": "INDEX",
                "updatedAt": 1700000000000
              }
            }
        """.trimIndent()

        val msg = Json { ignoreUnknownKeys = true }
            .decodeFromString<app.worldmonitor.shared.data.model.WsMarketMessage>(json)
        assertEquals("market", msg.type)
        assertEquals("SPY", msg.data?.symbol)
    }

    @Test
    fun `WsAlertMessage deserializes from JSON`() {
        val json = """
            {
              "type": "MILITARY_ESCALATION",
              "ruleId": "rule-123",
              "title": "Russia launches ICBM test",
              "body": "Russian military confirms ballistic missile test over Arctic",
              "severity": "CRITICAL"
            }
        """.trimIndent()

        val msg = Json { ignoreUnknownKeys = true }
            .decodeFromString<app.worldmonitor.shared.data.model.WsAlertMessage>(json)
        assertEquals("MILITARY_ESCALATION", msg.type)
        assertEquals("CRITICAL", msg.severity)
        assertEquals("rule-123", msg.ruleId)
    }
}
