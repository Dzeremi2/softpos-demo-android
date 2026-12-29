package io.github.dzeremi2.softpos.demo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.dzeremi2.softpos.demo.ui.HistoryScreen
import io.github.dzeremi2.softpos.demo.ui.theme.SoftPosDemoTheme

class HistoryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = (application as SoftPosApplication).session
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SoftPosDemoTheme(darkTheme = true) {
                val uiState by session.uiState.collectAsState()
                HistoryScreen(
                    transactions = uiState.approvedHistory,
                    onBack = { finish() },
                )
            }
        }
    }
}
