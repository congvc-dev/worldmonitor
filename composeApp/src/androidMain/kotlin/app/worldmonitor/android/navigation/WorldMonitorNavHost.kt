package app.worldmonitor.android.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import app.worldmonitor.android.screens.alerts.AlertsScreen
import app.worldmonitor.android.screens.conflicts.ConflictsScreen
import app.worldmonitor.android.screens.map.MapScreen
import app.worldmonitor.android.screens.markets.MarketsScreen
import app.worldmonitor.android.screens.news.NewsScreen

// ── Top-level route descriptors ──────────────────────────────────────────────

data class TopLevelRoute(
    val label: String,
    val route: NavKey,
    val icon: @Composable () -> Unit
)

private val topLevelRoutes = listOf(
    TopLevelRoute("Map",       MapRoute,       { Icon(Icons.Default.Map,           contentDescription = "Map") }),
    TopLevelRoute("News",      NewsRoute,      { Icon(Icons.Default.Newspaper,     contentDescription = "News") }),
    TopLevelRoute("Markets",   MarketsRoute,   { Icon(Icons.Default.ShowChart,     contentDescription = "Markets") }),
    TopLevelRoute("Conflicts", ConflictsRoute, { Icon(Icons.Default.Warning,       contentDescription = "Conflicts") }),
    TopLevelRoute("Alerts",    AlertsRoute,    { Icon(Icons.Default.Notifications, contentDescription = "Alerts") }),
)

// ── NavHost ───────────────────────────────────────────────────────────────────

@Composable
fun WorldMonitorNavHost() {
    // Navigation3: one back stack per top-level tab — each persists across config changes
    val newsStack      = rememberNavBackStack(NewsRoute)
    val marketsStack   = rememberNavBackStack(MarketsRoute)
    val mapStack       = rememberNavBackStack(MapRoute)
    val conflictsStack = rememberNavBackStack(ConflictsRoute)
    val alertsStack    = rememberNavBackStack(AlertsRoute)

    var selectedTab by remember { mutableStateOf<NavKey>(NewsRoute) }

    val activeStack = when (selectedTab) {
        is MapRoute       -> mapStack
        is NewsRoute      -> newsStack
        is MarketsRoute   -> marketsStack
        is ConflictsRoute -> conflictsStack
        is AlertsRoute    -> alertsStack
        else              -> newsStack
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                topLevelRoutes.forEach { topRoute ->
                    NavigationBarItem(
                        icon     = topRoute.icon,
                        label    = { Text(topRoute.label) },
                        selected = selectedTab::class == topRoute.route::class,
                        onClick  = {
                            selectedTab = topRoute.route
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack     = activeStack,
            modifier      = Modifier.padding(innerPadding),
            entryProvider = entryProvider {
                // ── Top-level tabs ─────────────────────────────────────────
                entry<NewsRoute> {
                    NewsScreen(
                        onItemClick = { itemId ->
                            newsStack.add(NewsDetailRoute(itemId))
                        }
                    )
                }
                entry<MarketsRoute> {
                    MarketsScreen(
                        onTickerClick = { symbol ->
                            marketsStack.add(MarketDetailRoute(symbol))
                        }
                    )
                }
                entry<MapRoute> {
                    MapScreen(
                        onCountryClick = { iso ->
                            mapStack.add(CountryDetailRoute(iso))
                        }
                    )
                }
                entry<ConflictsRoute> {
                    ConflictsScreen(
                        onEventClick = { eventId ->
                            conflictsStack.add(ConflictDetailRoute(eventId))
                        }
                    )
                }
                entry<AlertsRoute> {
                    AlertsScreen()
                }

                // ── Detail destinations ────────────────────────────────────
                entry<NewsDetailRoute> { route ->
                    // Phase 2: full detail screen; for now reuse list with same ViewModel
                    NewsScreen(onItemClick = {})
                }
                entry<MarketDetailRoute> { route ->
                    MarketsScreen(onTickerClick = {})
                }
                entry<ConflictDetailRoute> { route ->
                    ConflictsScreen(onEventClick = {})
                }
                entry<CountryDetailRoute> { route ->
                    // Phase 2: CountryDetailScreen — risk score + headlines + conflict events
                    ConflictsScreen(onEventClick = {})
                }
            }
        )
    }
}
