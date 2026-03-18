package app.worldmonitor.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.worldmonitor.android.navigation.WorldMonitorNavHost
import app.worldmonitor.android.ui.theme.WorldMonitorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorldMonitorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    WorldMonitorNavHost()
                }
            }
        }
    }
}
