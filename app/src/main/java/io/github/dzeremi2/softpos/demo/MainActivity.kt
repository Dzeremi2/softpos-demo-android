package io.github.dzeremi2.softpos.demo

import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import io.github.dzeremi2.softpos.demo.payment.DemoViewModel
import io.github.dzeremi2.softpos.demo.ui.PaymentScreen
import io.github.dzeremi2.softpos.demo.ui.theme.SoftPosDemoTheme

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: DemoViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this, DemoViewModel.Factory)[DemoViewModel::class.java]
        enableEdgeToEdge()
        setContent {
            SoftPosDemoTheme {
                PaymentScreen(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        viewModel.onNfcAvailabilityChanged(nfcAdapter != null && nfcAdapter.isEnabled)
        viewModel.nfcAdapter.enable(this)
    }

    override fun onPause() {
        viewModel.nfcAdapter.disable(this)
        super.onPause()
    }
}
