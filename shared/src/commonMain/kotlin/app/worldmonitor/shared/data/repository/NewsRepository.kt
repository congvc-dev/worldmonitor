package app.worldmonitor.shared.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.worldmonitor.shared.data.local.WorldMonitorDatabase
import app.worldmonitor.shared.data.remote.WorldMonitorApiClient
import app.worldmonitor.shared.data.repository.base.NetworkBoundResource
import app.worldmonitor.shared.data.repository.mapper.toDomain
import app.worldmonitor.shared.domain.model.NewsItem
import app.worldmonitor.shared.domain.model.WorldMonitorError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

class NewsRepository(
    private val apiClient: WorldMonitorApiClient,
    private val db: WorldMonitorDatabase
) {
    private val queries get() = db.worldMonitorDatabaseQueries

    fun getTopStories(category: String = "all"): Flow<Result<List<NewsItem>>> {
        return object : NetworkBoundResource<List<NewsItem>>() {
            override val ttlMs: Long = 5 * 60 * 1_000L // 5 minutes

            override suspend fun fetch(): Result<List<NewsItem>> =
                apiClient.fetchNews(category = category).map { response ->
                    response.items.map { it.toDomain() }
                }

            override suspend fun save(data: List<NewsItem>) {
                val now = currentTimeMs()
                data.forEach { item ->
                    queries.insertOrReplaceNews(
                        id = item.id,
                        title = item.title,
                        summary = item.summary,
                        source = item.source,
                        category = item.category,
                        published_at = item.publishedAt,
                        country_iso = item.countryIso,
                        image_url = item.imageUrl,
                        severity = item.severity.name,
                        fetched_at = now
                    )
                }
                // Purge items older than 24 hours
                queries.deleteNewsOlderThan(now - 24 * 60 * 60 * 1_000L)
            }

            override fun load(): Flow<List<NewsItem>?> {
                val query = if (category == "all") {
                    queries.selectAllNews()
                } else {
                    queries.selectNewsByCategory(category)
                }
                return query.asFlow().mapToList(Dispatchers.Default).map { rows ->
                    rows.map { row ->
                        NewsItem(
                            id = row.id,
                            title = row.title,
                            summary = row.summary,
                            source = row.source,
                            category = row.category,
                            publishedAt = row.published_at,
                            countryIso = row.country_iso,
                            imageUrl = row.image_url,
                            severity = row.severity.toSeverityEnum()
                        )
                    }.ifEmpty { null }
                }
            }

            override fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

            override suspend fun lastFetchedAt(): Long? =
                queries.selectLatestNewsFetchedAt().executeAsOneOrNull()?.MAX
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

private fun String.toSeverityEnum() =
    app.worldmonitor.shared.domain.model.Severity.entries
        .firstOrNull { it.name == this }
        ?: app.worldmonitor.shared.domain.model.Severity.NORMAL
