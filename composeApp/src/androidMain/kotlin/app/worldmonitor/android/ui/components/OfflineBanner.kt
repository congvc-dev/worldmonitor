package app.worldmonitor.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun OfflineBanner(lastUpdated: Long) {
    val timeStr = remember(lastUpdated) {
        val diff = System.currentTimeMillis() - lastUpdated
        val minutes = diff / 60_000
        if (minutes < 1) "just now" else "${minutes}m ago"
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFFACC15))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Offline — Last updated $timeStr",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF713F12)
        )
    }
}
