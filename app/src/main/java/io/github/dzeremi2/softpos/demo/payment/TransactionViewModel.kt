package io.github.dzeremi2.softpos.demo.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TransactionViewModel(
    private val session: TerminalSession,
    val operation: TransactionOperation,
    val amountMinor: Long?,
    initialReference: String?,
) : ViewModel() {
    val uiState: StateFlow<TerminalUiState> = session.uiState

    private val _started = MutableStateFlow(false)
    val started: StateFlow<Boolean> = _started.asStateFlow()

    private val _referenceText = MutableStateFlow(initialReference.orEmpty())
    val referenceText: StateFlow<String> = _referenceText.asStateFlow()

    private val _validationError = MutableStateFlow<String?>(null)
    val validationError: StateFlow<String?> = _validationError.asStateFlow()

    init {
        if (!operation.needsReference) {
            start(referenceId = null)
        }
    }

    fun onReferenceChange(value: String) {
        if (_started.value) return
        _referenceText.value = value
        _validationError.value = null
    }

    fun continueToPayment() {
        if (_started.value) return
        val reference = _referenceText.value.trim()
        if (operation.needsReference && reference.isBlank()) {
            _validationError.value = "Enter or choose a transaction ID."
            return
        }
        start(reference.takeIf { operation.needsReference })
    }

    fun submitPin(pin: String) = session.submitPin(pin)

    fun cancelTransaction() = session.cancelTransaction()

    fun clearPinError() = session.clearPinError()

    fun simulateTag() = session.simulateTag()

    fun clearMessage() = session.clearMessage()

    private fun start(referenceId: String?) {
        if (_started.value) return
        _started.value = true
        session.start(
            TransactionRequest(
                operation = operation,
                amountMinor = amountMinor,
                referenceId = referenceId,
            ),
        )
    }

    companion object {
        fun factory(
            session: TerminalSession,
            operation: TransactionOperation,
            amountMinor: Long?,
            reference: String?,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TransactionViewModel(session, operation, amountMinor, reference) as T
        }
    }
}
