package app.worldmonitor.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.worldmonitor.shared.domain.model.Severity

@Composable
fun SeverityIndicator(severity: Severity) {
    val color = when (severity) {
        Severity.CRITICAL -> Color(0xFFEF4444)
        Severity.HIGH     -> Color(0xFFF97316)
        Severity.NORMAL   -> Color(0xFF3B82F6)
        Severity.LOW      -> Color(0xFF6B7280)
    }
    Box(
        modifier = Modifier
            .width(4.dp)
            .height(48.dp)
            .background(color, RoundedCornerShape(2.dp))
    )
}
