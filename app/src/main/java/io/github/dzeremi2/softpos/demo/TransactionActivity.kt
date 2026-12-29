package io.github.dzeremi2.softpos.demo

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.dzeremi2.softpos.core.state.TransactionState
import io.github.dzeremi2.softpos.demo.payment.TransactionOperation
import io.github.dzeremi2.softpos.demo.payment.TransactionViewModel
import io.github.dzeremi2.softpos.demo.ui.TransactionScreen
import io.github.dzeremi2.softpos.demo.ui.theme.SoftPosDemoTheme
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class TransactionActivity : ComponentActivity() {
    private val session
        get() = (application as SoftPosApplication).session

    private lateinit var viewModel: TransactionViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val operation = intent.getStringExtra(EXTRA_OPERATION)
            ?.let { runCatching { TransactionOperation.valueOf(it) }.getOrNull() }
        if (operation == null) {
            finish()
            return
        }
        val amountMinor = intent.getLongExtra(EXTRA_AMOUNT_MINOR, Long.MIN_VALUE)
            .takeIf { it != Long.MIN_VALUE }
        val reference = intent.getStringExtra(EXTRA_REFERENCE)

        viewModel = ViewModelProvider(
            this,
            TransactionViewModel.factory(session, operation, amountMinor, reference),
        )[TransactionViewModel::class.java]

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SoftPosDemoTheme(darkTheme = true) {
                TransactionScreen(
                    viewModel = viewModel,
                    onFinish = { finish() },
                )
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                session.uiState
                    .map { it.currentState is TransactionState.AwaitingCard }
                    .distinctUntilChanged()
                    .collect { waitingForCard ->
                        if (waitingForCard) {
                            updateNfcAvailability()
                            session.nfcAdapter.enable(this@TransactionActivity)
                        } else {
                            session.nfcAdapter.disable(this@TransactionActivity)
                        }
                    }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateNfcAvailability()
    }

    override fun onPause() {
        session.nfcAdapter.disable(this)
        super.onPause()
    }

    private fun updateNfcAvailability() {
        val adapter = NfcAdapter.getDefaultAdapter(this)
        session.onNfcAvailabilityChanged(adapter != null && adapter.isEnabled)
    }

    companion object {
        private const val EXTRA_OPERATION = "operation"
        private const val EXTRA_AMOUNT_MINOR = "amount_minor"
        private const val EXTRA_REFERENCE = "reference"

        fun intent(
            context: Context,
            operation: TransactionOperation,
            amountMinor: Long?,
            reference: String?,
        ): Intent = Intent(context, TransactionActivity::class.java).apply {
            putExtra(EXTRA_OPERATION, operation.name)
            if (amountMinor != null) putExtra(EXTRA_AMOUNT_MINOR, amountMinor)
            if (!reference.isNullOrBlank()) putExtra(EXTRA_REFERENCE, reference)
        }
    }
}
