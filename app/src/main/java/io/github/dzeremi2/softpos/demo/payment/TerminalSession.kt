package io.github.dzeremi2.softpos.demo.payment

import android.os.Handler
import android.os.Looper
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
    val recordedAt: String,
)

data class TransactionRequest(
    val operation: TransactionOperation,
    val amountMinor: Long? = null,
    val referenceId: String? = null,
)

data class TerminalUiState(
    val authScenario: AuthScenario = AuthScenario.Approve,
    val pinRequired: Boolean = false,
    val currentState: TransactionState = TransactionState.Idle,
    val events: List<StateEvent> = emptyList(),
    val running: Boolean = false,
    val activeOperation: TransactionOperation? = null,
    val activeAmountMinor: Long? = null,
    val activeReferenceId: String? = null,
    val activeTransactionId: String? = null,
    val pinError: String? = null,
    val message: String? = null,
    val approvedHistory: List<ApprovedTransaction> = emptyList(),
    val nfcAvailable: Boolean = false,
) {
    val locked: Boolean
        get() = running || currentState is TransactionState.ActiveTransaction
}

/**
 * Application-wide terminal state shared by the activities.
 *
 * The SDK core is synchronous and single-threaded. Every core call runs on the
 * single background executor and states are marshalled back to the main thread.
 */
class TerminalSession {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    private val _uiState = MutableStateFlow(TerminalUiState())
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    val nfcAdapter = AndroidNfcAdapter(pinRequired = { _uiState.value.pinRequired })

    private val core = SoftPosCore(
        nfc = nfcAdapter,
        authorization = ScenarioAuthorizationPort { _uiState.value.authScenario },
    ).apply {
        listener = StateListener { state -> onCoreState(state) }
    }

    fun setAuthScenario(scenario: AuthScenario) {
        _uiState.value = _uiState.value.copy(authScenario = scenario)
    }

    fun setPinRequired(required: Boolean) {
        _uiState.value = _uiState.value.copy(pinRequired = required)
    }

    fun onNfcAvailabilityChanged(available: Boolean) {
        if (_uiState.value.nfcAvailable != available) {
            _uiState.value = _uiState.value.copy(nfcAvailable = available)
        }
    }

    fun clearPinError() {
        if (_uiState.value.pinError != null) {
            _uiState.value = _uiState.value.copy(pinError = null)
        }
    }

    fun clearMessage() {
        if (_uiState.value.message != null) {
            _uiState.value = _uiState.value.copy(message = null)
        }
    }

    fun preferredReference(operation: TransactionOperation): String? {
        if (!operation.needsReference) return null
        val history = _uiState.value.approvedHistory
        return operation.preferredReferenceOperation
            ?.let { preferred -> history.firstOrNull { it.operation == preferred }?.id }
            ?: history.firstOrNull()?.id
    }

    fun start(request: TransactionRequest) {
        val state = _uiState.value
        if (state.locked) return

        _uiState.value = state.copy(
            running = true,
            currentState = TransactionState.Idle,
            events = emptyList(),
            activeOperation = request.operation,
            activeAmountMinor = request.amountMinor,
            activeReferenceId = request.referenceId,
            activeTransactionId = null,
            pinError = null,
            message = null,
        )

        executor.execute {
            try {
                val amount = request.amountMinor?.let(::Amount)
                val reference = request.referenceId?.let(::TransactionId)
                val outcome = when (request.operation) {
                    TransactionOperation.Sale -> core.startSale(requireNotNull(amount))
                    TransactionOperation.PreAuth -> core.startPreAuth(requireNotNull(amount))
                    TransactionOperation.Capture -> core.capture(requireNotNull(reference), requireNotNull(amount))
                    TransactionOperation.Refund -> core.refund(requireNotNull(reference), requireNotNull(amount))
                    TransactionOperation.Reverse -> core.reverse(requireNotNull(reference))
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
                        recordApproved(newId, request.operation, request.amountMinor)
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
                    if (stateAfter is TransactionState.AwaitingPin) {
                        _uiState.value = current.copy(
                            running = false,
                            currentState = stateAfter,
                            pinError = when (error) {
                                is PinFailed -> "Wrong PIN. Enter 1234 to continue."
                                null -> null
                                else -> "PIN could not be verified (${error.code.name})."
                            },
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
                        val operation = current.activeOperation
                        if (id != null && operation != null) {
                            recordApproved(id, operation, current.activeAmountMinor)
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
        if (_uiState.value.currentState is TransactionState.AwaitingCard) {
            nfcAdapter.simulateTag()
        }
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
        val entry = ApprovedTransaction(
            id = id,
            operation = operation,
            amountMinor = amountMinor,
            recordedAt = LocalTime.now().format(timeFormatter),
        )
        val current = _uiState.value
        _uiState.value = current.copy(
            activeTransactionId = id,
            approvedHistory = (listOf(entry) + current.approvedHistory.filterNot { it.id == id }).take(24),
        )
    }

    private fun postError(message: String) {
        mainHandler.post {
            _uiState.value = _uiState.value.copy(running = false, message = message)
        }
    }
}
