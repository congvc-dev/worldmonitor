package app.worldmonitor.android.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// Top-level tab routes — each implements NavKey for Navigation3 rememberNavBackStack
@Serializable data object NewsRoute      : NavKey
@Serializable data object MarketsRoute   : NavKey
@Serializable data object MapRoute       : NavKey
@Serializable data object ConflictsRoute : NavKey
@Serializable data object AlertsRoute    : NavKey

// Detail routes — pushed onto the active tab's back stack
@Serializable data class NewsDetailRoute(val itemId: String)      : NavKey
@Serializable data class MarketDetailRoute(val symbol: String)    : NavKey
@Serializable data class ConflictDetailRoute(val eventId: String) : NavKey
@Serializable data class CountryDetailRoute(val isoCode: String)  : NavKey
