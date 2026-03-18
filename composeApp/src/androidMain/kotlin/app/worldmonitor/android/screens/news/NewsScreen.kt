package app.worldmonitor.android.screens.news

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.worldmonitor.android.ui.components.OfflineBanner
import app.worldmonitor.android.ui.components.SeverityIndicator
import app.worldmonitor.shared.domain.model.NewsItem
import app.worldmonitor.shared.presentation.news.NewsUiIntent
import app.worldmonitor.shared.presentation.news.NewsUiState
import app.worldmonitor.shared.presentation.news.NewsViewModel
import org.koin.androidx.compose.koinViewModel

private val newsCategories = listOf(
    "all", "breaking", "military", "markets", "cyber", "climate",
    "aviation", "maritime", "health", "politics", "energy", "tech"
)

@Composable
fun NewsScreen(
    onItemClick: (String) -> Unit,
    viewModel: NewsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        // Category filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(newsCategories) { cat ->
                FilterChip(
                    selected = false,
                    onClick  = { viewModel.dispatch(NewsUiIntent.LoadCategory(cat)) },
                    label    = { Text(cat.replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        when (val state = uiState) {
            is NewsUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is NewsUiState.Error -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text  = state.error.userMessage(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { viewModel.dispatch(NewsUiIntent.Refresh) }) {
                        Text("Retry")
                    }
                }
            }

            is NewsUiState.Success -> {
                if (state.isOffline) {
                    OfflineBanner(lastUpdated = state.lastUpdated)
                }
                PullToRefreshBox(
                    isRefreshing = false,
                    onRefresh    = { viewModel.dispatch(NewsUiIntent.Refresh) }
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            NewsItemCard(item = item, onClick = { onItemClick(item.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewsItemCard(item: NewsItem, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SeverityIndicator(severity = item.severity)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = item.title,
                    style    = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text     = item.summary,
                    style    = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text  = item.source,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    item.countryIso?.let {
                        Text(
                            text  = it.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}
