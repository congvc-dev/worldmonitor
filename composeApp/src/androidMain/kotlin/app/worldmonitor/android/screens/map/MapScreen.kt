package app.worldmonitor.android.screens.map

import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.worldmonitor.shared.domain.model.ConflictEvent
import app.worldmonitor.shared.presentation.map.MapUiState
import app.worldmonitor.shared.presentation.map.MapViewModel
import org.koin.androidx.compose.koinViewModel
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.annotations.MarkerOptions

// WorldMonitor tile style — mirrors the web app visual language
private const val TILE_STYLE_URL =
    "https://worldmonitor.app/tiles/style.json"

// Fallback: OpenFreeMap Liberty style (OSS, no API key)
private const val TILE_STYLE_FALLBACK =
    "https://tiles.openfreemap.org/styles/liberty"

@Composable
fun MapScreen(
    onCountryClick: (String) -> Unit,
    viewModel: MapViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        is MapUiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is MapUiState.Error -> {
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

        is MapUiState.Success -> {
            Box(Modifier.fillMaxSize()) {
                MapLibreView(
                    events         = state.features,
                    onCountryClick = onCountryClick,
                    modifier       = Modifier.fillMaxSize()
                )
                // Truncation banner — shown when 2000-feature ceiling was hit
                if (state.wasTruncated) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp),
                        color  = MaterialTheme.colorScheme.tertiaryContainer,
                        shape  = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text     = "Showing 2,000 of ${state.totalRaw} events",
                            style    = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapLibreView(
    events: List<ConflictEvent>,
    onCountryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory  = { context ->
            // Initialize MapLibre — idempotent, safe to call multiple times
            MapLibre.getInstance(context)
            MapView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                onCreate(null)
                getMapAsync { map ->
                    map.setStyle(TILE_STYLE_FALLBACK) { style ->
                        // Style loaded — initial camera
                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(20.0, 0.0))
                            .zoom(2.0)
                            .build()
                    }
                    map.uiSettings.isAttributionEnabled = true
                    map.uiSettings.isLogoEnabled = false
                }
            }
        },
        update = { mapView ->
            mapView.getMapAsync { map ->
                // Remove old markers
                map.clear()

                // Add one marker per conflict event
                // MapLibre GeoJSON clustering is activated in Phase 2 via a GeoJsonSource
                events.forEach { event ->
                    val snippet = buildString {
                        append(event.country)
                        if (event.fatalities > 0) append(" · ${event.fatalities} fatalities")
                        append(" · ${event.eventType}")
                    }
                    map.addMarker(
                        MarkerOptions()
                            .position(LatLng(event.lat, event.lon))
                            .title(event.eventType)
                            .snippet(snippet)
                    )
                }

                // Tap on info window → country detail
                map.setOnInfoWindowClickListener { marker ->
                    // Extract ISO from snippet prefix (country name used as proxy in Phase 1)
                    // Phase 2: enrich ConflictEvent with countryIso field
                    val countryName = marker.snippet?.substringBefore(" ·")?.trim() ?: return@setOnInfoWindowClickListener false
                    onCountryClick(countryName)
                    true
                }
            }
        }
    )
}

// Phase 2: replace with GeoJsonSource + SymbolLayer per severity level
// Marker colour palette kept here for reference:
//   CRITICAL → #FF0000  HIGH → #FF8C00  NORMAL → #FFD700  LOW → #4CAF50
