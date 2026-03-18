package app.worldmonitor.android.screens.markets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.worldmonitor.shared.domain.model.AssetType
import app.worldmonitor.shared.domain.model.MarketTicker
import app.worldmonitor.shared.presentation.markets.MarketsUiState
import app.worldmonitor.shared.presentation.markets.MarketsViewModel
import org.koin.androidx.compose.koinViewModel
import kotlin.math.abs

@Composable
fun MarketsScreen(
    onTickerClick: (String) -> Unit,
    viewModel: MarketsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is MarketsUiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is MarketsUiState.Error -> {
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
                Button(onClick = { viewModel.refresh() }) { Text("Retry") }
            }
        }

        is MarketsUiState.Success -> {
            PullToRefreshBox(
                isRefreshing = false,
                onRefresh    = { viewModel.refresh() }
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Group by asset type
                    val grouped = state.tickers.groupBy { it.assetType }
                    AssetType.values().forEach { type ->
                        val tickers = grouped[type] ?: return@forEach
                        item {
                            Text(
                                text     = type.name,
                                style    = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color    = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(tickers, key = { it.symbol }) { ticker ->
                            TickerRow(ticker = ticker, onClick = { onTickerClick(ticker.symbol) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TickerRow(ticker: MarketTicker, onClick: () -> Unit) {
    val changeColor = if (ticker.changePct >= 0) Color(0xFF22C55E) else Color(0xFFEF4444)
    val bgColor = changeColor.copy(
        alpha = (abs(ticker.changePct) / 100.0).coerceIn(0.0, 0.15).toFloat()
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = ticker.symbol, style = MaterialTheme.typography.titleSmall)
                Text(
                    text  = ticker.exchange,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text  = "%.4f".format(ticker.price),
                    style = MaterialTheme.typography.titleSmall
                )
                Surface(
                    color = bgColor,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text     = "%+.2f%%".format(ticker.changePct),
                        style    = MaterialTheme.typography.labelSmall,
                        color    = changeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
