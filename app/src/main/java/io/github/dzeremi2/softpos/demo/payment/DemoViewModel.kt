package io.github.dzeremi2.softpos.demo.payment

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.dzeremi2.softpos.core.Amount
import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.SoftPosCore
import io.github.dzeremi2.softpos.core.StateListener
import io.github.dzeremi2.softpos.core.TransactionId
import io.github.dzeremi2.softpos.core.error.PinFailed
import io.github.dzeremi2.softpos.core.state.TransactionState
import io.github.dzeremi2.softpos.demo.nfc.AndroidNfcAdapter
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StateEvent(
    val timestamp: String,
    val state: TransactionState,
)

data class ApprovedTransaction(
    val id: String,
    val operation: TransactionOperation,
    val amountMinor: Long?,
)

data class DemoUiState(
    val amountText: String = "250,00",
    val operation: TransactionOperation = TransactionOperation.Sale,
    val referenceText: String = "",
    val authScenario: AuthScenario = AuthScenario.Approve,
    val pinRequired: Boolean = false,
    val currentState: TransactionState = TransactionState.Idle,
    val events: List<StateEvent> = emptyList(),
    val running: Boolean = false,
    val activeTransactionId: String? = null,
    val pinError: String? = null,
    val message: String? = null,
    val approvedHistory: List<ApprovedTransaction> = emptyList(),
    val nfcAvailable: Boolean = false,
) {
    val locked: Boolean
        get() = running || currentState is TransactionState.ActiveTransaction
}

class DemoViewModel : ViewModel() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    private val _uiState = MutableStateFlow(DemoUiState())
    val uiState: StateFlow<DemoUiState> = _uiState.asStateFlow()

    val nfcAdapter = AndroidNfcAdapter(pinRequired = { _uiState.value.pinRequired })

    private val core = SoftPosCore(
        nfc = nfcAdapter,
        authorization = ScenarioAuthorizationPort { _uiState.value.authScenario },
    ).apply {
        listener = StateListener { state -> onCoreState(state) }
    }

    fun onAmountChange(value: String) {
        if (_uiState.value.locked) return
        _uiState.value = _uiState.value.copy(amountText = value)
    }

    fun onReferenceChange(value: String) {
        if (_uiState.value.locked) return
        _uiState.value = _uiState.value.copy(referenceText = value)
    }

    fun onOperationSelected(operation: TransactionOperation) {
        val state = _uiState.value
        if (state.locked) return
        val preferredReference = operation.preferredReferenceOperation
            ?.let { preferred -> state.approvedHistory.firstOrNull { it.operation == preferred }?.id }
            ?: state.approvedHistory.firstOrNull()?.id
        val reference = when {
            !operation.needsReference -> state.referenceText
            preferredReference != null -> preferredReference
            else -> ""
        }
        _uiState.value = state.copy(operation = operation, referenceText = reference)
    }

    fun onAuthScenarioSelected(scenario: AuthScenario) {
        _uiState.value = _uiState.value.copy(authScenario = scenario)
    }

    fun onPinRequiredChange(required: Boolean) {
        _uiState.value = _uiState.value.copy(pinRequired = required)
    }

    fun onNfcAvailabilityChanged(available: Boolean) {
        if (_uiState.value.nfcAvailable != available) {
            _uiState.value = _uiState.value.copy(nfcAvailable = available)
        }
    }

    fun clearMessage() {
        if (_uiState.value.message != null) {
            _uiState.value = _uiState.value.copy(message = null)
        }
    }

    fun startTransaction() {
        val state = _uiState.value
        if (state.locked) return

        val operation = state.operation
        val amount: Amount? = if (operation.needsAmount) {
            val parsed = AmountParser.parse(state.amountText)
            if (parsed == null) {
                _uiState.value = state.copy(
                    message = "Enter a valid positive amount, for example 250,00.",
                )
                return
            }
            parsed
        } else {
            null
        }

        val reference: TransactionId? = if (operation.needsReference) {
            val raw = state.referenceText.trim()
            if (raw.isBlank()) {
                _uiState.value = state.copy(
                    message = "Enter the reference transaction ID.",
                )
                return
            }
            TransactionId(raw)
        } else {
            null
        }

        _uiState.value = state.copy(
            running = true,
            currentState = TransactionState.Idle,
            events = emptyList(),
            activeTransactionId = null,
            pinError = null,
            message = null,
        )

        executor.execute {
            try {
                val outcome = when (operation) {
                    TransactionOperation.Sale -> core.startSale(amount!!)
                    TransactionOperation.PreAuth -> core.startPreAuth(amount!!)
                    TransactionOperation.Capture -> core.capture(reference!!, amount!!)
                    TransactionOperation.Refund -> core.refund(reference!!, amount!!)
                    TransactionOperation.Reverse -> core.reverse(reference!!)
                }
                val stateAfter = core.state
                val newId = (outcome as? Outcome.Success)?.value?.value
                mainHandler.post {
                    val current = _uiState.value
                    _uiState.value = current.copy(
                        running = false,
                        currentState = stateAfter,
                        activeTransactionId = newId ?: current.activeTransactionId,
                    )
                    if (stateAfter is TransactionState.Approved && newId != null) {
                        recordApproved(newId, operation, amount?.minorUnits)
                    }
                }
            } catch (e: IllegalArgumentException) {
                postError("Invalid transaction arguments: ${e.message}")
            } catch (e: IllegalStateException) {
                postError("Unexpected SDK state: ${e.message}")
            } catch (e: Exception) {
                postError("Transaction failed: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    fun submitPin(pin: String) {
        val state = _uiState.value
        if (state.currentState !is TransactionState.AwaitingPin || state.running) return
        if (pin.length != 4) {
            _uiState.value = state.copy(pinError = "Enter a 4-digit PIN.")
            return
        }
        _uiState.value = state.copy(running = true, pinError = null)

        executor.execute {
            try {
                val outcome = core.submitPin(pin)
                val stateAfter = core.state
                val error = (outcome as? Outcome.Failure)?.error
                mainHandler.post {
                    val current = _uiState.value
                    if (error is PinFailed && stateAfter is TransactionState.AwaitingPin) {
                        _uiState.value = current.copy(
                            running = false,
                            currentState = stateAfter,
                            pinError = "Wrong PIN. Enter 1234 to continue.",
                        )
                        return@post
                    }
                    _uiState.value = current.copy(
                        running = false,
                        currentState = stateAfter,
                        pinError = null,
                    )
                    if (outcome is Outcome.Success && stateAfter is TransactionState.Approved) {
                        val id = current.activeTransactionId
                        if (id != null) {
                            val amountMinor = if (current.operation.needsAmount) {
                                AmountParser.parse(current.amountText)?.minorUnits
                            } else {
                                null
                            }
                            recordApproved(id, current.operation, amountMinor)
                        }
                    }
                }
            } catch (e: IllegalStateException) {
                postError("Unexpected SDK state: ${e.message}")
            } catch (e: Exception) {
                postError("PIN submission failed: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    fun cancelTransaction() {
        val state = _uiState.value
        if (state.currentState !is TransactionState.AwaitingPin || state.running) return
        _uiState.value = state.copy(running = true, pinError = null)

        executor.execute {
            try {
                core.cancel()
                val stateAfter = core.state
                mainHandler.post {
                    _uiState.value = _uiState.value.copy(
                        running = false,
                        currentState = stateAfter,
                        pinError = null,
                    )
                }
            } catch (e: IllegalStateException) {
                postError("Cancel failed: ${e.message}")
            }
        }
    }

    fun simulateTag() {
        nfcAdapter.simulateTag()
    }

    private fun onCoreState(state: TransactionState) {
        val timestamp = LocalTime.now().format(timeFormatter)
        mainHandler.post {
            val current = _uiState.value
            _uiState.value = current.copy(
                currentState = state,
                events = current.events + StateEvent(timestamp, state),
            )
        }
    }

    private fun recordApproved(id: String, operation: TransactionOperation, amountMinor: Long?) {
        val entry = ApprovedTransaction(id = id, operation = operation, amountMinor = amountMinor)
        val current = _uiState.value
        _uiState.value = current.copy(
            activeTransactionId = id,
            approvedHistory = (listOf(entry) + current.approvedHistory.filterNot { it.id == id }).take(8),
        )
    }

    private fun postError(message: String) {
        mainHandler.post {
            _uiState.value = _uiState.value.copy(running = false, message = message)
        }
    }

    override fun onCleared() {
        core.listener = null
        nfcAdapter.cancelPendingRead()
        executor.shutdownNow()
        mainHandler.removeCallbacksAndMessages(null)
        super.onCleared()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = DemoViewModel() as T
        }
    }
}
