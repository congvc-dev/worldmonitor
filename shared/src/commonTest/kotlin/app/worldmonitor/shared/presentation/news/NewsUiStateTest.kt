package app.worldmonitor.shared.presentation.news

import app.worldmonitor.shared.domain.model.NewsItem
import app.worldmonitor.shared.domain.model.Severity
import app.worldmonitor.shared.domain.model.WorldMonitorError
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NewsUiStateTest {

    private fun fakeItem(id: String) = NewsItem(
        id = id,
        title = "Headline $id",
        summary = "Summary $id",
        source = "Reuters",
        category = "all",
        publishedAt = 1700000000000L,
        countryIso = null,
        imageUrl = null,
        severity = Severity.NORMAL
    )

    @Test
    fun `Loading state is valid`() {
        val state = NewsUiState.Loading
        assertIs<NewsUiState.Loading>(state)
    }

    @Test
    fun `Success state holds items and timestamp`() {
        val items = listOf(fakeItem("1"), fakeItem("2"), fakeItem("3"))
        val state = NewsUiState.Success(items = items, lastUpdated = 1700000000000L)
        assertIs<NewsUiState.Success>(state)
        assertEquals(3, state.items.size)
        assertEquals(1700000000000L, state.lastUpdated)
        assertEquals(false, state.isOffline)
    }

    @Test
    fun `Success state with offline flag`() {
        val state = NewsUiState.Success(
            items = emptyList(),
            lastUpdated = 1700000000000L,
            isOffline = true
        )
        assertTrue(state.isOffline)
    }

    @Test
    fun `Error state holds typed WorldMonitorError`() {
        val error = WorldMonitorError.NetworkError(RuntimeException("timeout"))
        val state = NewsUiState.Error(error = error)
        assertIs<NewsUiState.Error>(state)
        assertIs<WorldMonitorError.NetworkError>(state.error)
    }

    @Test
    fun `NewsUiIntent LoadCategory carries category`() {
        val intent = NewsUiIntent.LoadCategory("military")
        assertIs<NewsUiIntent.LoadCategory>(intent)
        assertEquals("military", intent.category)
    }

    @Test
    fun `NewsUiIntent Refresh is singleton object`() {
        val intent = NewsUiIntent.Refresh
        assertIs<NewsUiIntent.Refresh>(intent)
    }

    @Test
    fun `all WorldMonitorError types have userMessage`() {
        val errors: List<WorldMonitorError> = listOf(
            WorldMonitorError.NetworkError(RuntimeException()),
            WorldMonitorError.ParseError(RuntimeException()),
            WorldMonitorError.CacheError(RuntimeException()),
            WorldMonitorError.WebSocketError(RuntimeException()),
            WorldMonitorError.OfflineError
        )
        errors.forEach { error ->
            assertTrue(
                error.userMessage().isNotBlank(),
                "userMessage should not be blank for ${error::class.simpleName}"
            )
        }
    }
}
