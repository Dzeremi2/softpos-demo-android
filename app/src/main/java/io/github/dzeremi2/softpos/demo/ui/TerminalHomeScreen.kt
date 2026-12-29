package io.github.dzeremi2.softpos.demo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dzeremi2.softpos.demo.payment.AuthScenario
import io.github.dzeremi2.softpos.demo.payment.TerminalUiState
import io.github.dzeremi2.softpos.demo.payment.TransactionOperation
import io.github.dzeremi2.softpos.demo.ui.theme.BrandNavy
import io.github.dzeremi2.softpos.demo.ui.theme.BrandTeal
import io.github.dzeremi2.softpos.demo.ui.theme.TerminalSuccess
import io.github.dzeremi2.softpos.demo.ui.theme.TerminalWarning

@Composable
fun TerminalHomeScreen(
    uiState: TerminalUiState,
    amountText: String,
    amountError: String?,
    onAmountChange: (String) -> Unit,
    onOperationClick: (TransactionOperation) -> Unit,
    onAuthScenarioSelected: (AuthScenario) -> Unit,
    onPinRequiredChange: (Boolean) -> Unit,
    onHistoryClick: () -> Unit,
) {
    Scaffold(containerColor = Color.Transparent) { innerPadding ->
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
                )
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item { HomeHeader(uiState, onHistoryClick) }
                item { AmountPanel(amountText, amountError, onAmountChange) }
                item { OperationGrid(uiState, onOperationClick) }
                item { DemoControlsCard(uiState, onAuthScenarioSelected, onPinRequiredChange) }
                if (uiState.approvedHistory.isNotEmpty()) {
                    item { RecentTransactionsCard(uiState, onHistoryClick) }
                }
                item { FooterNote() }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    uiState: TerminalUiState,
    onHistoryClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(BrandNavy, BrandTeal))),
            contentAlignment = Alignment.Center,
        ) {
            ContactlessGlyph(modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SoftPOS", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(8.dp))
                DemoBadge()
            }
            Text(
                text = "Terminal demo · authorization simulated",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onHistoryClick),
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("History", style = MaterialTheme.typography.labelMedium)
                if (uiState.approvedHistory.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = uiState.approvedHistory.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AmountPanel(
    amountText: String,
    amountError: String?,
    onAmountChange: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(BrandNavy, BrandTeal)))
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AMOUNT TO CHARGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "CZK",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    BasicTextField(
                        value = amountText,
                        onValueChange = onAmountChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            Box {
                                if (amountText.isEmpty()) {
                                    Text(
                                        text = "0,00",
                                        style = TextStyle(
                                            color = Color.White.copy(alpha = 0.45f),
                                            fontSize = 44.sp,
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
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Tap to edit · decimal comma for CZK",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
                if (amountError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = amountError,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFECACA),
                    )
                }
            }
        }
    }
}

@Composable
private fun OperationGrid(
    uiState: TerminalUiState,
    onOperationClick: (TransactionOperation) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("NEW TRANSACTION")
        OperationTile(
            operation = TransactionOperation.Sale,
            featured = true,
            enabled = !uiState.locked,
            onClick = { onOperationClick(TransactionOperation.Sale) },
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OperationTile(
                operation = TransactionOperation.PreAuth,
                enabled = !uiState.locked,
                onClick = { onOperationClick(TransactionOperation.PreAuth) },
                modifier = Modifier
                    .weight(1f)
                    .height(118.dp),
            )
            OperationTile(
                operation = TransactionOperation.Capture,
                enabled = !uiState.locked,
                onClick = { onOperationClick(TransactionOperation.Capture) },
                modifier = Modifier
                    .weight(1f)
                    .height(118.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OperationTile(
                operation = TransactionOperation.Refund,
                enabled = !uiState.locked,
                onClick = { onOperationClick(TransactionOperation.Refund) },
                modifier = Modifier
                    .weight(1f)
                    .height(118.dp),
            )
            OperationTile(
                operation = TransactionOperation.Reverse,
                enabled = !uiState.locked,
                onClick = { onOperationClick(TransactionOperation.Reverse) },
                modifier = Modifier
                    .weight(1f)
                    .height(118.dp),
            )
        }
        if (uiState.locked) {
            Text(
                text = "A transaction is in progress in another screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}

@Composable
private fun DemoControlsCard(
    uiState: TerminalUiState,
    onAuthScenarioSelected: (AuthScenario) -> Unit,
    onPinRequiredChange: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Demo controls", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Authorization is simulated — no acquirer is called.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = if (uiState.nfcAvailable) "NFC ready" else "NFC off",
                    accent = if (uiState.nfcAvailable) TerminalSuccess else TerminalWarning,
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "AUTHORIZATION RESULT",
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
                        onClick = { onAuthScenarioSelected(scenario) },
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
                    onCheckedChange = onPinRequiredChange,
                )
            }
        }
    }
}

@Composable
private fun RecentTransactionsCard(
    uiState: TerminalUiState,
    onHistoryClick: () -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("RECENT TRANSACTIONS", modifier = Modifier.weight(1f))
            TextButton(onClick = onHistoryClick) {
                Text("View all")
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column {
                uiState.approvedHistory.take(3).forEachIndexed { index, transaction ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        )
                    }
                    ApprovedTransactionRow(transaction)
                }
            }
        }
    }
}
