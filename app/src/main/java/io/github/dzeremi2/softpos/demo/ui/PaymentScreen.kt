package io.github.dzeremi2.softpos.demo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.state.TransactionState
import io.github.dzeremi2.softpos.demo.payment.AmountParser
import io.github.dzeremi2.softpos.demo.payment.AuthScenario
import io.github.dzeremi2.softpos.demo.payment.DemoUiState
import io.github.dzeremi2.softpos.demo.payment.DemoViewModel
import io.github.dzeremi2.softpos.demo.payment.StateEvent
import io.github.dzeremi2.softpos.demo.payment.TransactionOperation
import io.github.dzeremi2.softpos.demo.payment.eventText
import io.github.dzeremi2.softpos.demo.payment.shortTitle
import io.github.dzeremi2.softpos.demo.ui.theme.BrandNavy
import io.github.dzeremi2.softpos.demo.ui.theme.BrandTeal
import kotlinx.coroutines.delay

@Composable
fun PaymentScreen(viewModel: DemoViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val message = uiState.message

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        ),
                    ),
                )
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item { Header(uiState.currentState) }
                item { AmountCard(uiState, viewModel) }
                item { TransactionTypeSection(uiState, viewModel) }
                if (uiState.operation.needsReference) {
                    item { ReferenceSection(uiState, viewModel) }
                }
                item { ScenarioCard(uiState, viewModel) }
                item { ActionSection(uiState, viewModel) }
                if (uiState.currentState is TransactionState.AwaitingCard) {
                    item { WaitingForCardCard(uiState, viewModel) }
                }
                item { ResultCard(uiState) }
                item { TimelineCard(uiState.events) }
                item { FooterNote() }
            }
        }
    }

    if (uiState.currentState is TransactionState.AwaitingPin) {
        PinDialog(
            uiState = uiState,
            onSubmit = viewModel::submitPin,
            onCancel = viewModel::cancelTransaction,
        )
    }
}

@Composable
private fun Header(state: TransactionState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(BrandNavy, BrandTeal))),
            contentAlignment = Alignment.Center,
        ) {
            ContactlessGlyph(modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("SoftPOS Demo", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "NFC tag read · simulated authorization",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        StatePill(state)
    }
}

@Composable
private fun ContactlessGlyph(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.09f
        val center = Offset(size.width * 0.26f, size.height / 2f)
        val maxRadius = size.minDimension * 0.24f
        for (index in 0..2) {
            val radius = maxRadius * (0.45f + index * 0.55f)
            drawArc(
                color = color,
                startAngle = -42f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        drawCircle(
            color = color,
            radius = strokeWidth * 0.75f,
            center = Offset(size.width * 0.1f, center.y),
        )
    }
}

@Composable
private fun StatePill(state: TransactionState) {
    val accent = stateAccent(state)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = state.shortTitle(),
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun AmountCard(uiState: DemoUiState, viewModel: DemoViewModel) {
    val amountEnabled = !uiState.locked && uiState.operation.needsAmount
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(BrandNavy, BrandTeal)))
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "TRANSACTION AMOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = uiState.operation.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (uiState.operation.needsAmount) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        BasicTextField(
                            value = uiState.amountText,
                            onValueChange = viewModel::onAmountChange,
                            enabled = amountEnabled,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.weight(1f),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (uiState.amountText.isEmpty()) {
                                        Text(
                                            text = "0,00",
                                            style = TextStyle(
                                                color = Color.White.copy(alpha = 0.45f),
                                                fontSize = 40.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "CZK",
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                } else {
                    Text(
                        text = "—",
                        style = TextStyle(
                            color = Color.White,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                        text = "Amount is resolved by the issuer from the reference.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (uiState.operation.needsAmount) {
                        "Decimal comma, CZK · parsed to Amount(minorUnits)"
                    } else {
                        "reverse(id) carries no amount"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun TransactionTypeSection(uiState: DemoUiState, viewModel: DemoViewModel) {
    Column {
        Text(
            text = "TRANSACTION TYPE",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransactionOperation.entries.forEach { operation ->
                SelectablePill(
                    text = operation.label,
                    selected = operation == uiState.operation,
                    enabled = !uiState.locked,
                    onClick = { viewModel.onOperationSelected(operation) },
                )
            }
        }
    }
}

@Composable
private fun ReferenceSection(uiState: DemoUiState, viewModel: DemoViewModel) {
    val helper = when (uiState.operation) {
        TransactionOperation.Capture -> "Identifier of an approved pre-authorization."
        TransactionOperation.Refund -> "Identifier of an approved sale."
        TransactionOperation.Reverse -> "Identifier of any previous transaction."
        else -> ""
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = uiState.referenceText,
                onValueChange = viewModel::onReferenceChange,
                enabled = !uiState.locked,
                singleLine = true,
                label = { Text("Reference transaction ID") },
                placeholder = { Text("Paste or pick a transaction ID") },
                supportingText = { Text(helper) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (uiState.approvedHistory.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "LAST APPROVED",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.approvedHistory.forEach { transaction ->
                        val amount = transaction.amountMinor?.let(AmountParser::format)
                        val label = buildString {
                            append(transaction.operation.label)
                            if (amount != null) append(" $amount")
                            append(" · ${transaction.id.take(8)}")
                        }
                        SelectablePill(
                            text = label,
                            selected = uiState.referenceText.trim() == transaction.id,
                            enabled = !uiState.locked,
                            onClick = { viewModel.onReferenceChange(transaction.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScenarioCard(uiState: DemoUiState, viewModel: DemoViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Demo scenario", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "AUTHORIZATION PORT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AuthScenario.entries.forEach { scenario ->
                    SelectablePill(
                        text = scenario.label,
                        selected = uiState.authScenario == scenario,
                        onClick = { viewModel.onAuthScenarioSelected(scenario) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = uiState.authScenario.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Card asks for PIN", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Sets CardData.pinRequired supplied by the NFC adapter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = uiState.pinRequired,
                    onCheckedChange = viewModel::onPinRequiredChange,
                )
            }
        }
    }
}

@Composable
private fun ActionSection(uiState: DemoUiState, viewModel: DemoViewModel) {
    val active = uiState.running || uiState.currentState is TransactionState.ActiveTransaction
    val buttonText = when {
        uiState.currentState is TransactionState.AwaitingCard -> "Waiting for NFC tag…"
        uiState.currentState is TransactionState.AwaitingPin -> "Waiting for PIN…"
        uiState.currentState is TransactionState.OnlineAuth -> "Authorizing…"
        uiState.running -> "Starting…"
        else -> uiState.operation.buttonLabel
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = viewModel::startTransaction,
            enabled = !uiState.locked,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            if (active) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(buttonText, style = MaterialTheme.typography.labelLarge)
        }
        OutlinedButton(
            onClick = viewModel::cancelTransaction,
            enabled = uiState.currentState is TransactionState.AwaitingPin && !uiState.running,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Cancel transaction")
        }
    }
}

@Composable
private fun WaitingForCardCard(uiState: DemoUiState, viewModel: DemoViewModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Waiting for NFC tag",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (uiState.nfcAvailable) {
                        "Hold any 13.56 MHz NFC tag near the phone. Adapter timeout: 30 s."
                    } else {
                        "NFC is disabled or unavailable on this device. Use the debug action."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                )
            }
            Spacer(Modifier.width(10.dp))
            TextButton(onClick = viewModel::simulateTag) {
                Text("Simulate tag")
            }
        }
    }
}

@Composable
private fun ResultCard(uiState: DemoUiState) {
    val state = uiState.currentState
    val accent = stateAccent(state)
    val title = when (state) {
        TransactionState.Idle -> if (uiState.running) "Starting…" else "Ready"
        TransactionState.AwaitingCard -> "Awaiting card"
        is TransactionState.CardDetected -> "Card detected"
        TransactionState.AwaitingPin -> "Awaiting PIN"
        TransactionState.OnlineAuth -> "Online authorization"
        TransactionState.Approved -> "Approved"
        is TransactionState.Declined -> "Declined"
        is TransactionState.TechnicalError -> "Technical error"
        TransactionState.Cancelled -> "Cancelled"
    }
    val subtitle = when (state) {
        TransactionState.Idle -> if (uiState.running) {
            "Starting the transaction."
        } else {
            "Choose a transaction type and scenario, then continue."
        }
        TransactionState.AwaitingCard -> "Present a 13.56 MHz NFC tag to the phone."
        is TransactionState.CardDetected -> "UID read: ${state.cardData.token}"
        TransactionState.AwaitingPin -> "Enter the 4-digit PIN in the dialog."
        TransactionState.OnlineAuth -> "Waiting for the authorization decision."
        TransactionState.Approved -> "Transaction completed successfully."
        is TransactionState.Declined -> "The authorization port declined the transaction."
        is TransactionState.TechnicalError -> "The transaction ended with a technical error."
        TransactionState.Cancelled -> "The transaction was cancelled."
    }
    val error = when (state) {
        is TransactionState.Declined -> state.error
        is TransactionState.TechnicalError -> state.error
        else -> null
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.09f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state is TransactionState.Idle || state is TransactionState.Cancelled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        accent
                    },
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = accent.copy(alpha = 0.2f))
                Spacer(Modifier.height(10.dp))
                ErrorDetails(error)
            }
            val transactionId = uiState.activeTransactionId
            if (transactionId != null && state !is TransactionState.Idle) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = accent.copy(alpha = 0.2f))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "TRANSACTION ID",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = transactionId,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ErrorDetails(error: TransactionError) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DetailRow("code", error.code.name)
        DetailRow("severity", error.severity.name)
        DetailRow("recovery", error.recovery.name)
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun TimelineCard(events: List<StateEvent>) {
    val scrollState = rememberScrollState()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "State timeline",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${events.size} ${if (events.size == 1) "event" else "events"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            if (events.isEmpty()) {
                Text(
                    text = "States emitted by the SDK listener appear here with timestamps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LaunchedEffect(events.size) {
                    delay(30)
                    scrollState.animateScrollTo(scrollState.maxValue)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    events.forEach { event ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = event.timestamp,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(stateAccent(event.state)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = event.state.eventText(),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FooterNote() {
    Text(
        text = "Demo only — no EMV processing, no acquirer call. NFC read returns only the tag UID.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    )
}

@Composable
private fun PinDialog(
    uiState: DemoUiState,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    val error = uiState.pinError

    LaunchedEffect(error) {
        if (error != null) {
            pin = ""
        }
    }

    val hint = when (uiState.authScenario) {
        AuthScenario.WrongPin -> "Demo PIN: 1234. A wrong PIN keeps AwaitingPin and the dialog open."
        AuthScenario.Approve -> "Any 4 digits will be approved by the mock port."
        AuthScenario.Decline -> "Any 4 digits will be declined by the mock port."
    }

    AlertDialog(
        onDismissRequest = {},
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column {
                Text("Enter card PIN", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Card requested holder verification (pinRequired = true).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { value -> pin = value.filter(Char::isDigit).take(4) },
                enabled = !uiState.running,
                singleLine = true,
                label = { Text("4-digit PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = error != null,
                supportingText = {
                    Text(
                        text = error ?: hint,
                        color = if (error != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pin) },
                enabled = pin.length == 4 && !uiState.running,
                shape = RoundedCornerShape(12.dp),
            ) {
                if (uiState.running) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                enabled = !uiState.running,
            ) {
                Text("Cancel transaction")
            }
        },
    )
}

@Composable
private fun SelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(50)
    val background = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = shape,
        color = background,
        contentColor = content,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun stateAccent(state: TransactionState): Color {
    val success = if (isSystemInDarkTheme()) Color(0xFF4ADE80) else Color(0xFF15803D)
    return when (state) {
        TransactionState.Approved -> success
        is TransactionState.Declined,
        is TransactionState.TechnicalError,
        -> MaterialTheme.colorScheme.error
        TransactionState.Cancelled,
        TransactionState.Idle,
        -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
}
