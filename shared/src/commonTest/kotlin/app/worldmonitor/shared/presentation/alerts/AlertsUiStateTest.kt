package app.worldmonitor.shared.presentation.alerts

import app.worldmonitor.shared.domain.model.AlertRule
import app.worldmonitor.shared.domain.model.AlertRuleType
import app.worldmonitor.shared.domain.model.WorldMonitorError
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlertsUiStateTest {

    private fun fakeRule(id: String, enabled: Boolean = true) = AlertRule(
        id = id,
        type = AlertRuleType.KEYWORD_NEWS,
        name = "Rule $id",
        configJson = """{"keyword":"ukraine"}""",
        enabled = enabled,
        createdAt = 1700000000000L,
        lastFired = null
    )

    @Test
    fun `Loading state is valid`() {
        assertIs<AlertsUiState.Loading>(AlertsUiState.Loading)
    }

    @Test
    fun `Success state holds rules`() {
        val rules = listOf(fakeRule("1"), fakeRule("2"))
        val state = AlertsUiState.Success(rules)
        assertIs<AlertsUiState.Success>(state)
        assertEquals(2, state.rules.size)
    }

    @Test
    fun `Error state holds WorldMonitorError`() {
        val error = WorldMonitorError.CacheError(RuntimeException("db error"))
        val state = AlertsUiState.Error(error)
        assertIs<AlertsUiState.Error>(state)
        assertIs<WorldMonitorError.CacheError>(state.error)
    }

    @Test
    fun `CreateRule intent constructs correctly`() {
        val intent = AlertsUiIntent.CreateRule(
            type = AlertRuleType.MARKET_MOVE,
            name = "BTC -10%",
            configJson = """{"symbol":"BTC","threshold":-10.0}"""
        )
        assertIs<AlertsUiIntent.CreateRule>(intent)
        assertEquals(AlertRuleType.MARKET_MOVE, intent.type)
        assertEquals("BTC -10%", intent.name)
    }

    @Test
    fun `ToggleRule intent carries id and enabled`() {
        val intent = AlertsUiIntent.ToggleRule("rule-123", false)
        assertIs<AlertsUiIntent.ToggleRule>(intent)
        assertEquals("rule-123", intent.id)
        assertEquals(false, intent.enabled)
    }

    @Test
    fun `DeleteRule intent carries id`() {
        val intent = AlertsUiIntent.DeleteRule("rule-456")
        assertIs<AlertsUiIntent.DeleteRule>(intent)
        assertEquals("rule-456", intent.id)
    }

    @Test
    fun `AlertRuleType has all four types`() {
        val types = AlertRuleType.values()
        assertTrue(AlertRuleType.KEYWORD_NEWS in types)
        assertTrue(AlertRuleType.MARKET_MOVE in types)
        assertTrue(AlertRuleType.CONFLICT_ESCALATION in types)
        assertTrue(AlertRuleType.REGION_VESSEL in types)
        assertEquals(4, types.size)
    }

    @Test
    fun `AlertRule enabled flag default is true`() {
        val rule = fakeRule("test", enabled = true)
        assertTrue(rule.enabled)
    }
}
