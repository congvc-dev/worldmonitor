package app.worldmonitor.shared.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.worldmonitor.shared.data.local.WorldMonitorDatabase
import app.worldmonitor.shared.data.model.WsAlertMessage
import app.worldmonitor.shared.data.remote.WorldMonitorWebSocketClient
import app.worldmonitor.shared.domain.model.AlertRule
import app.worldmonitor.shared.domain.model.AlertRuleType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlin.random.Random

class AlertsRepository(
    private val wsClient: WorldMonitorWebSocketClient,
    private val db: WorldMonitorDatabase,
) {
    private val queries get() = db.worldMonitorDatabaseQueries

    fun getAlertRules(): Flow<List<AlertRule>> =
        queries.selectAllAlertRules().asFlow().mapToList(Dispatchers.Default).map { rows ->
            rows.map { row ->
                AlertRule(
                    id = row.id,
                    type = row.type.toAlertRuleType(),
                    name = row.name,
                    configJson = row.config_json,
                    enabled = row.enabled == 1L,
                    createdAt = row.created_at,
                    lastFired = row.last_fired
                )
            }
        }

    suspend fun createAlertRule(
        type: AlertRuleType,
        name: String,
        configJson: String,
    ): AlertRule {
        val id = generateKmpUuid()
        val now = Clock.System.now().toEpochMilliseconds()
        queries.insertAlertRule(
            id = id,
            type = type.name,
            name = name,
            config_json = configJson,
            enabled = 1L,
            created_at = now,
            last_fired = null
        )
        return AlertRule(
            id = id,
            type = type,
            name = name,
            configJson = configJson,
            enabled = true,
            createdAt = now,
            lastFired = null
        )
    }

    suspend fun toggleAlertRule(id: String, enabled: Boolean) {
        queries.updateAlertRuleEnabled(enabled = if (enabled) 1L else 0L, id = id)
    }

    suspend fun deleteAlertRule(id: String) {
        queries.deleteAlertRule(id)
    }

    suspend fun recordAlertFired(id: String) {
        queries.updateAlertRuleLastFired(
            last_fired = Clock.System.now().toEpochMilliseconds(),
            id = id
        )
    }

    /** Live alert stream from WebSocket relay — NOT sampled. */
    fun liveAlerts(): Flow<WsAlertMessage> = wsClient.subscribeAlerts()
}

private fun String.toAlertRuleType(): AlertRuleType =
    AlertRuleType.entries.firstOrNull { it.name == this } ?: AlertRuleType.KEYWORD_NEWS

/** KMP-compatible UUID v4 generation (no java.util.UUID dependency) */
private fun generateKmpUuid(): String {
    val bytes = Random.nextBytes(16)
    bytes[6] = (bytes[6].toInt() and 0x0f or 0x40).toByte()  // version 4
    bytes[8] = (bytes[8].toInt() and 0x3f or 0x80).toByte()  // variant
    return buildString {
        bytes.forEachIndexed { i, byte ->
            if (i in listOf(4, 6, 8, 10)) append('-')
            append(byte.toInt().and(0xff).toString(16).padStart(2, '0'))
        }
    }
}
