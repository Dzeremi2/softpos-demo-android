package io.github.dzeremi2.softpos.demo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.state.TransactionState
import io.github.dzeremi2.softpos.demo.payment.AmountParser
import io.github.dzeremi2.softpos.demo.payment.ApprovedTransaction
import io.github.dzeremi2.softpos.demo.payment.AuthScenario
import io.github.dzeremi2.softpos.demo.payment.TerminalUiState
import io.github.dzeremi2.softpos.demo.payment.TransactionOperation
import io.github.dzeremi2.softpos.demo.payment.TransactionViewModel
import io.github.dzeremi2.softpos.demo.payment.reasonDetail
import io.github.dzeremi2.softpos.demo.payment.reasonTitle
import io.github.dzeremi2.softpos.demo.payment.shortTitle
import io.github.dzeremi2.softpos.demo.ui.theme.BrandNavy
import io.github.dzeremi2.softpos.demo.ui.theme.BrandTeal
import io.github.dzeremi2.softpos.demo.ui.theme.TerminalWarning

private sealed interface TransactionStage {
    data object Setup : TransactionStage
    data object WaitingForCard : TransactionStage
    data object Processing : TransactionStage
    data object Pin : TransactionStage
    data class Result(val state: TransactionState) : TransactionStage
    data class Failure(val message: String) : TransactionStage
}

private fun stageOf(started: Boolean, uiState: TerminalUiState): TransactionStage {
    if (!started) return TransactionStage.Setup
    return when (val state = uiState.currentState) {
        TransactionState.Idle -> when {
            uiState.message != null && !uiState.running ->
                TransactionStage.Failure(uiState.message)
            else -> TransactionStage.Processing
        }
        TransactionState.AwaitingCard -> TransactionStage.WaitingForCard
        is TransactionState.CardDetected -> TransactionStage.Processing
        TransactionState.AwaitingPin -> TransactionStage.Pin
        TransactionState.OnlineAuth -> TransactionStage.Processing
        TransactionState.Approved,
        is TransactionState.Declined,
        is TransactionState.TechnicalError,
        TransactionState.Cancelled,
        -> TransactionStage.Result(state)
    }
}

@Composable
fun TransactionScreen(
    viewModel: TransactionViewModel,
    onFinish: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val started by viewModel.started.collectAsState()
    val referenceText by viewModel.referenceText.collectAsState()
    val validationError by viewModel.validationError.collectAsState()
    val stage = stageOf(started, uiState)
    val active = uiState.locked
    val displayAmount = if (started) uiState.activeAmountMinor else viewModel.amountMinor

    BackHandler(enabled = active) { }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    ),
                ),
            ),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TransactionTopBar(
                    operation = viewModel.operation,
                    started = started,
                    uiState = uiState,
                    amountMinor = displayAmount,
                    canNavigateBack = !active,
                    onBack = onFinish,
                )
            },
        ) { innerPadding ->
            Crossfade(
                targetState = stage,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                animationSpec = tween(durationMillis = 260),
                label = "transaction-stage",
            ) { current ->
                when (current) {
                    TransactionStage.Setup -> SetupContent(
                        operation = viewModel.operation,
                        amountMinor = viewModel.amountMinor,
                        referenceText = referenceText,
                        validationError = validationError,
                        history = uiState.approvedHistory,
                        onReferenceChange = viewModel::onReferenceChange,
                        onContinue = viewModel::continueToPayment,
                    )
                    TransactionStage.WaitingForCard -> WaitingContent(
                        nfcAvailable = uiState.nfcAvailable,
                        onSimulateTag = viewModel::simulateTag,
                    )
                    TransactionStage.Processing -> ProcessingContent(uiState.currentState)
                    TransactionStage.Pin -> PinContent(
                        uiState = uiState,
                        onSubmit = viewModel::submitPin,
                        onCancel = viewModel::cancelTransaction,
                        onClearError = viewModel::clearPinError,
                    )
                    is TransactionStage.Result -> ResultContent(
                        state = current.state,
                        uiState = uiState,
                        onDone = {
                            viewModel.clearMessage()
                            onFinish()
                        },
                    )
                    is TransactionStage.Failure -> FailureContent(
                        message = current.message,
                        onDone = {
                            viewModel.clearMessage()
                            onFinish()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TransactionTopBar(
    operation: TransactionOperation,
    started: Boolean,
    uiState: TerminalUiState,
    amountMinor: Long?,
    canNavigateBack: Boolean,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canNavigateBack) {
            BackPill(onClick = onBack)
            Spacer(Modifier.width(12.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.linearGradient(listOf(BrandNavy, BrandTeal))),
                contentAlignment = Alignment.Center,
            ) {
                ContactlessGlyph(modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(operation.label, style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (!started) "Transaction details" else uiState.currentState.shortTitle(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (amountMinor != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = "${AmountParser.format(amountMinor)} CZK",
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
private fun SetupContent(
    operation: TransactionOperation,
    amountMinor: Long?,
    referenceText: String,
    validationError: String?,
    history: List<ApprovedTransaction>,
    onReferenceChange: (String) -> Unit,
    onContinue: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(operation.label, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = operation.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                if (operation.needsAmount) {
                    Text(
                        text = "AMOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${AmountParser.format(amountMinor ?: 0L)} CZK",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Change the amount on the terminal home screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "NO AMOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Reversal",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "reverse(id) voids the referenced transaction without an amount.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                OutlinedTextField(
                    value = referenceText,
                    onValueChange = onReferenceChange,
                    singleLine = true,
                    label = { Text("Reference transaction ID") },
                    placeholder = { Text("Paste or pick a transaction ID") },
                    isError = validationError != null,
                    supportingText = {
                        Text(validationError ?: referenceHelper(operation))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (history.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "APPROVED TRANSACTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        history.forEach { transaction ->
                            val amount = transaction.amountMinor?.let(AmountParser::format)
                            val label = buildString {
                                append(transaction.operation.label)
                                if (amount != null) append(" $amount")
                                append(" · ${transaction.id.take(8)}")
                            }
                            SelectablePill(
                                text = label,
                                selected = referenceText.trim() == transaction.id,
                                onClick = { onReferenceChange(transaction.id) },
                            )
                        }
                    }
                }
            }
        }
        Button(
            onClick = onContinue,
            enabled = referenceText.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("Continue")
        }
        Text(
            text = "Next: present the card to the terminal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun referenceHelper(operation: TransactionOperation): String = when (operation) {
    TransactionOperation.Capture -> "Identifier of an approved pre-authorization."
    TransactionOperation.Refund -> "Identifier of an approved sale."
    TransactionOperation.Reverse -> "Identifier of any previous transaction."
    else -> ""
}

@Composable
private fun WaitingContent(
    nfcAvailable: Boolean,
    onSimulateTag: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PresentCardAnimation(modifier = Modifier.size(230.dp))
        Spacer(Modifier.height(18.dp))
        Text("Present card", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Hold a card or NFC tag flat against the back of the phone.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (nfcAvailable) {
                "Waiting for a 13.56 MHz tag · 30 s timeout"
            } else {
                "NFC is disabled or unavailable on this device."
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (nfcAvailable) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                TerminalWarning
            },
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        OutlinedButton(
            onClick = onSimulateTag,
            modifier = Modifier.height(48.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Simulate NFC tag (debug)")
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Debug action for emulators without NFC",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ProcessingContent(state: TransactionState) {
    val cardDetected = state as? TransactionState.CardDetected
    val title = when (state) {
        is TransactionState.CardDetected -> "Card detected"
        TransactionState.OnlineAuth -> "Authorizing"
        else -> "Starting transaction"
    }
    val subtitle = when {
        cardDetected != null -> "Card UID ${cardDetected.cardData.token}"
        state is TransactionState.OnlineAuth -> "Waiting for the authorization decision."
        else -> "Opening the SDK transaction."
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(120.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(96.dp),
                strokeWidth = 5.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            ContactlessGlyph(
                modifier = Modifier.size(40.dp),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PinContent(
    uiState: TerminalUiState,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
    onClearError: () -> Unit,
) {
    var pin by rememberSaveable { mutableStateOf("") }
    val error = uiState.pinError

    LaunchedEffect(error) {
        if (error != null) pin = ""
    }

    val hint = when (uiState.authScenario) {
        AuthScenario.WrongPin ->
            "Demo PIN: 1234. Any other PIN shows PinFailed and keeps this screen open."
        AuthScenario.Approve -> "Any 4 digits are approved by the mock port."
        AuthScenario.Decline -> "Any 4 digits are declined by the mock port."
    }
    val enabled = !uiState.running

    fun addDigit(digit: String) {
        if (!enabled) return
        if (pin.length < 4) {
            pin += digit
            onClearError()
        }
    }

    fun backspace() {
        if (!enabled) return
        pin = pin.dropLast(1)
        onClearError()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(4.dp))
        Text("Enter PIN", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Card requested holder verification (pinRequired = true).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { index ->
                val filled = index < pin.length
                val dotColor = when {
                    error != null -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (filled) dotColor else Color.Transparent)
                        .border(2.dp, dotColor, CircleShape),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = error ?: hint,
            style = MaterialTheme.typography.bodySmall,
            color = if (error != null) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            fontWeight = if (error != null) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        KeypadRow(listOf("1", "2", "3"), { digit -> addDigit(digit) }, enabled)
        Spacer(Modifier.height(10.dp))
        KeypadRow(listOf("4", "5", "6"), { digit -> addDigit(digit) }, enabled)
        Spacer(Modifier.height(10.dp))
        KeypadRow(listOf("7", "8", "9"), { digit -> addDigit(digit) }, enabled)
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KeypadTextButton(
                label = "Clear",
                onClick = {
                    if (enabled) {
                        pin = ""
                        onClearError()
                    }
                },
                enabled = enabled && pin.isNotEmpty(),
            )
            KeypadButton(label = "0", onClick = { addDigit("0") }, enabled = enabled)
            KeypadTextButton(
                label = "Del",
                onClick = { backspace() },
                enabled = enabled && pin.isNotEmpty(),
            )
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onSubmit(pin) },
            enabled = pin.length == 4 && !uiState.running,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            if (uiState.running) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text("Confirm PIN")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onCancel,
            enabled = !uiState.running,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Cancel transaction")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun KeypadRow(
    digits: List<String>,
    onDigit: (String) -> Unit,
    enabled: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        digits.forEach { digit ->
            KeypadButton(label = digit, onClick = { onDigit(digit) }, enabled = enabled)
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
) {
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun KeypadTextButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .width(80.dp)
            .height(56.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ResultContent(
    state: TransactionState,
    uiState: TerminalUiState,
    onDone: () -> Unit,
) {
    val error = when (state) {
        is TransactionState.Declined -> state.error
        is TransactionState.TechnicalError -> state.error
        else -> null
    }
    val accent = stateAccent(state)
    val title = when (state) {
        TransactionState.Approved -> "Approved"
        is TransactionState.Declined -> "Declined"
        is TransactionState.TechnicalError -> "Technical error"
        TransactionState.Cancelled -> "Cancelled"
        else -> ""
    }
    val summary = buildList {
        uiState.activeOperation?.let { add(it.label) }
        uiState.activeAmountMinor?.let { add("${AmountParser.format(it)} CZK") }
    }.joinToString(" · ")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(8.dp))
        ResultBadge(state = state, modifier = Modifier.size(150.dp))
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = if (state is TransactionState.Cancelled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                accent
            },
        )
        if (summary.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(12.dp))
        when (state) {
            TransactionState.Approved -> {
                Text(
                    text = "Transaction completed successfully.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                val id = uiState.activeTransactionId
                if (id != null) {
                    Spacer(Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        ) {
                            Text(
                                text = "TRANSACTION ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = id,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            is TransactionState.Declined -> {
                if (error != null) {
                    ErrorReasonCard(error = error, label = "WHY IT WAS DECLINED", accent = accent)
                }
            }
            is TransactionState.TechnicalError -> {
                if (error != null) {
                    ErrorReasonCard(error = error, label = "WHAT HAPPENED", accent = accent)
                }
            }
            TransactionState.Cancelled -> {
                Text(
                    text = "The transaction was cancelled while waiting for PIN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            else -> Unit
        }
        Spacer(Modifier.height(16.dp))
        StateTimelineCard(events = uiState.events)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("Done")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ErrorReasonCard(
    error: TransactionError,
    label: String,
    accent: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.09f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = error.reasonTitle(),
                style = MaterialTheme.typography.titleLarge,
                color = accent,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = error.reasonDetail(),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = accent.copy(alpha = 0.2f))
            Spacer(Modifier.height(10.dp))
            ErrorDetailRows(error)
        }
    }
}

@Composable
private fun FailureContent(
    message: String,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Something went wrong", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onDone,
            shape = RoundedCornerShape(16.dp),
        ) {
            Text("Done")
        }
    }
}
