package app.worldmonitor.shared.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.worldmonitor.shared.data.local.WorldMonitorDatabase
import app.worldmonitor.shared.data.remote.WorldMonitorApiClient
import app.worldmonitor.shared.data.repository.base.NetworkBoundResource
import app.worldmonitor.shared.data.repository.mapper.toDomain
import app.worldmonitor.shared.domain.model.ConflictEvent
import app.worldmonitor.shared.domain.model.Severity
import app.worldmonitor.shared.domain.model.WorldMonitorError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ConflictRepository(
    private val apiClient: WorldMonitorApiClient,
    private val db: WorldMonitorDatabase
) {
    private val queries get() = db.worldMonitorDatabaseQueries
    private val json = Json { ignoreUnknownKeys = true }

    fun getConflictEvents(country: String? = null): Flow<Result<List<ConflictEvent>>> {
        return object : NetworkBoundResource<List<ConflictEvent>>() {
            override val ttlMs: Long = 15 * 60 * 1_000L // 15 minutes

            override suspend fun fetch(): Result<List<ConflictEvent>> =
                apiClient.fetchConflicts(country = country).map { response ->
                    response.events.map { it.toDomain() }
                }

            override suspend fun save(data: List<ConflictEvent>) {
                val now = currentTimeMs()
                data.forEach { event ->
                    queries.insertOrReplaceConflict(
                        id = event.id,
                        lat = event.lat,
                        lon = event.lon,
                        event_type = event.eventType,
                        fatalities = event.fatalities.toLong(),
                        country = event.country,
                        date = event.date,
                        source = event.source,
                        actors_json = json.encodeToString(event.actors),
                        fetched_at = now
                    )
                }
                // Purge events older than 30 days
                queries.deleteConflictsOlderThan(now - 30L * 24 * 60 * 60 * 1_000L)
            }

            override fun load(): Flow<List<ConflictEvent>?> {
                val query = if (country != null) {
                    queries.selectConflictsByCountry(country)
                } else {
                    queries.selectAllConflicts()
                }
                return query.asFlow().mapToList(Dispatchers.Default).map { rows ->
                    rows.map { row ->
                        val actors = runCatching {
                            json.decodeFromString<List<String>>(row.actors_json)
                        }.getOrDefault(emptyList())
                        val fatalities = row.fatalities.toInt()
                        ConflictEvent(
                            id = row.id,
                            lat = row.lat,
                            lon = row.lon,
                            eventType = row.event_type,
                            fatalities = fatalities,
                            country = row.country,
                            date = row.date,
                            source = row.source,
                            actors = actors,
                            severity = when {
                                fatalities >= 100 -> Severity.CRITICAL
                                fatalities >= 25  -> Severity.HIGH
                                fatalities >= 1   -> Severity.NORMAL
                                else              -> Severity.LOW
                            }
                        )
                    }.ifEmpty { null }
                }
            }

            override fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

            override suspend fun lastFetchedAt(): Long? =
                queries.selectLatestConflictFetchedAt().executeAsOneOrNull()?.MAX
        }.asFlow().map { state ->
            when {
                state.error != null && state.data == null ->
                    Result.failure(Exception(state.error.userMessage()))
                state.data != null ->
                    Result.success(state.data)
                else ->
                    Result.success(emptyList())
            }
        }
    }
}
