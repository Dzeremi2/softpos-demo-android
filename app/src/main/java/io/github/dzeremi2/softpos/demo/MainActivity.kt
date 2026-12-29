package io.github.dzeremi2.softpos.demo

import android.content.Intent
import android.graphics.Color
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.dzeremi2.softpos.demo.payment.AmountParser
import io.github.dzeremi2.softpos.demo.ui.TerminalHomeScreen
import io.github.dzeremi2.softpos.demo.ui.theme.SoftPosDemoTheme

class MainActivity : ComponentActivity() {
    private val session
        get() = (application as SoftPosApplication).session

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SoftPosDemoTheme(darkTheme = true) {
                val uiState by session.uiState.collectAsState()
                var amountText by rememberSaveable { mutableStateOf("250,00") }
                var amountError by rememberSaveable { mutableStateOf<String?>(null) }
                TerminalHomeScreen(
                    uiState = uiState,
                    amountText = amountText,
                    amountError = amountError,
                    onAmountChange = { value ->
                        amountText = value
                        amountError = null
                    },
                    onOperationClick = { operation ->
                        val amount = if (operation.needsAmount) AmountParser.parse(amountText) else null
                        if (operation.needsAmount && amount == null) {
                            amountError = "Enter a valid positive amount, for example 250,00."
                        } else {
                            amountError = null
                            startActivity(
                                TransactionActivity.intent(
                                    context = this@MainActivity,
                                    operation = operation,
                                    amountMinor = amount?.minorUnits,
                                    reference = session.preferredReference(operation),
                                ),
                            )
                        }
                    },
                    onAuthScenarioSelected = session::setAuthScenario,
                    onPinRequiredChange = session::setPinRequired,
                    onHistoryClick = {
                        startActivity(Intent(this@MainActivity, HistoryActivity::class.java))
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        session.onNfcAvailabilityChanged(nfcAdapter != null && nfcAdapter.isEnabled)
    }
}
