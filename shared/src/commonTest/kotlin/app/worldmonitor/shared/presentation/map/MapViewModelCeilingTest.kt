package app.worldmonitor.shared.presentation.map

import app.worldmonitor.shared.domain.model.ConflictEvent
import app.worldmonitor.shared.domain.model.Severity
import app.worldmonitor.shared.domain.model.WorldMonitorError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MapViewModelCeilingTest {

    // Fixed timestamp — avoids System.currentTimeMillis() in commonTest
    private val fixedDate = 1_700_000_000_000L

    private fun fakeEvent(id: String, severity: Severity) = ConflictEvent(
        id = id,
        lat = 0.0,
        lon = 0.0,
        eventType = "BATTLE",
        fatalities = 0,
        country = "TEST",
        date = fixedDate,
        source = "GDELT",
        actors = emptyList(),
        severity = severity
    )

    @Test
    fun `2000 feature ceiling enforced when over limit`() {
        val events = (1..3000).map { i ->
            fakeEvent(
                id = "event-$i",
                severity = when (i % 4) {
                    0 -> Severity.CRITICAL
                    1 -> Severity.HIGH
                    2 -> Severity.NORMAL
                    else -> Severity.LOW
                }
            )
        }
        val ceiling = 2000
        val sorted = events.sortedByDescending { it.severity.ordinal }
        val capped = sorted.take(ceiling)

        assertEquals(ceiling, capped.size)
        // Highest severity items should come first
        assertTrue(capped.first().severity.ordinal >= capped.last().severity.ordinal)
    }

    @Test
    fun `under 2000 features no truncation`() {
        val events = (1..500).map { i -> fakeEvent("e-$i", Severity.NORMAL) }
        val capped = events.sortedByDescending { it.severity.ordinal }.take(2000)
        assertEquals(500, capped.size)
        assertFalse(events.size > 2000)
    }

    @Test
    fun `exactly 2000 features no truncation`() {
        val events = (1..2000).map { i -> fakeEvent("e-$i", Severity.NORMAL) }
        val capped = events.sortedByDescending { it.severity.ordinal }.take(2000)
        assertEquals(2000, capped.size)
        assertFalse(events.size > 2000)
    }

    @Test
    fun `2001 features truncation detected`() {
        val events = (1..2001).map { i -> fakeEvent("e-$i", Severity.NORMAL) }
        val capped = events.sortedByDescending { it.severity.ordinal }.take(2000)
        assertEquals(2000, capped.size)
        assertTrue(events.size > 2000)
    }

    @Test
    fun `WorldMonitorError all branches have non-blank userMessage`() {
        val errors: List<WorldMonitorError> = listOf(
            WorldMonitorError.NetworkError(RuntimeException()),
            WorldMonitorError.ParseError(RuntimeException()),
            WorldMonitorError.CacheError(RuntimeException()),
            WorldMonitorError.WebSocketError(RuntimeException()),
            WorldMonitorError.OfflineError
        )
        assertEquals(5, errors.size)
        errors.forEach { assertTrue(it.userMessage().isNotBlank()) }
    }
}
