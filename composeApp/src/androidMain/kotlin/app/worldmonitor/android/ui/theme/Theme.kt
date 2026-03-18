package app.worldmonitor.android.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// WorldMonitor dark-first color palette (mirrors web terminal aesthetic)
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF22D3EE),          // cyan-400
    onPrimary = Color(0xFF001F24),
    primaryContainer = Color(0xFF003640),
    secondary = Color(0xFF4ADE80),        // green-400
    onSecondary = Color(0xFF003910),
    tertiary = Color(0xFFF97316),         // orange-500
    background = Color(0xFF0A0E1A),       // near-black navy
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF111827),          // gray-900
    onSurface = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = Color(0xFFEF4444),
    outline = Color(0xFF475569)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0E7490),
    onPrimary = Color.White,
    secondary = Color(0xFF16A34A),
    onSecondary = Color.White,
    tertiary = Color(0xFFEA580C),
    background = Color(0xFFF8FAFC),
    surface = Color.White,
    error = Color(0xFFDC2626)
)

@Composable
fun WorldMonitorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}
