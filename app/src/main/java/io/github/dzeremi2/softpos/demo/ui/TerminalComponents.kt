package io.github.dzeremi2.softpos.demo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.state.TransactionState
import io.github.dzeremi2.softpos.demo.payment.AmountParser
import io.github.dzeremi2.softpos.demo.payment.ApprovedTransaction
import io.github.dzeremi2.softpos.demo.payment.StateEvent
import io.github.dzeremi2.softpos.demo.payment.TransactionOperation
import io.github.dzeremi2.softpos.demo.payment.eventText
import io.github.dzeremi2.softpos.demo.ui.theme.BrandNavy
import io.github.dzeremi2.softpos.demo.ui.theme.BrandTeal
import io.github.dzeremi2.softpos.demo.ui.theme.TerminalSuccess
import io.github.dzeremi2.softpos.demo.ui.theme.TerminalWarning
import kotlinx.coroutines.delay

@Composable
fun ContactlessGlyph(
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
fun OperationGlyph(
    operation: TransactionOperation,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = size.minDimension
        val stroke = s * 0.085f
        val style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (operation) {
            TransactionOperation.Sale -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.06f, h * 0.22f),
                    size = Size(w * 0.88f, h * 0.56f),
                    cornerRadius = CornerRadius(s * 0.12f),
                    style = style,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.08f, h * 0.4f),
                    end = Offset(w * 0.92f, h * 0.4f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.22f, h * 0.63f),
                    end = Offset(w * 0.48f, h * 0.63f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            TransactionOperation.PreAuth -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.24f, h * 0.44f),
                    size = Size(w * 0.52f, h * 0.42f),
                    cornerRadius = CornerRadius(s * 0.09f),
                    style = style,
                )
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.32f, h * 0.14f),
                    size = Size(w * 0.36f, h * 0.52f),
                    style = style,
                )
                drawCircle(
                    color = color,
                    radius = stroke * 0.55f,
                    center = Offset(w * 0.5f, h * 0.65f),
                )
            }
            TransactionOperation.Capture -> {
                drawCircle(
                    color = color,
                    radius = s * 0.4f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = style,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.31f, h * 0.52f),
                    end = Offset(w * 0.44f, h * 0.65f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.44f, h * 0.65f),
                    end = Offset(w * 0.7f, h * 0.36f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            TransactionOperation.Refund -> {
                drawLine(
                    color = color,
                    start = Offset(w * 0.8f, h * 0.5f),
                    end = Offset(w * 0.22f, h * 0.5f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.22f, h * 0.5f),
                    end = Offset(w * 0.42f, h * 0.3f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.22f, h * 0.5f),
                    end = Offset(w * 0.42f, h * 0.7f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            TransactionOperation.Reverse -> {
                drawArc(
                    color = color,
                    startAngle = -60f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(w * 0.16f, h * 0.16f),
                    size = Size(w * 0.68f, h * 0.68f),
                    style = style,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.7f, h * 0.16f),
                    end = Offset(w * 0.52f, h * 0.28f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.7f, h * 0.16f),
                    end = Offset(w * 0.82f, h * 0.38f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun SelectablePill(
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
fun BackPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val arrowColor = MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = arrowColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(modifier = Modifier.size(10.dp)) {
                val stroke = size.minDimension * 0.16f
                drawLine(
                    color = arrowColor,
                    start = Offset(size.width * 0.78f, size.height * 0.1f),
                    end = Offset(size.width * 0.22f, size.height * 0.5f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = arrowColor,
                    start = Offset(size.width * 0.22f, size.height * 0.5f),
                    end = Offset(size.width * 0.78f, size.height * 0.9f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            Spacer(Modifier.width(6.dp))
            Text("Back", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun DemoBadge(modifier: Modifier = Modifier) {
    Text(
        text = "DEMO",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
fun StatusPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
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
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 4.dp),
    )
}

@Composable
fun OperationTile(
    operation: TransactionOperation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    featured: Boolean = false,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(if (featured) 24.dp else 20.dp)
    val background = if (featured) {
        Modifier.background(Brush.linearGradient(listOf(BrandTeal, BrandNavy)))
    } else {
        Modifier.background(MaterialTheme.colorScheme.surface)
    }
    val contentColor = if (featured) Color.White else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .then(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(if (featured) 20.dp else 14.dp),
    ) {
        if (featured) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    OperationGlyph(
                        operation = operation,
                        modifier = Modifier.size(30.dp),
                        color = Color.White,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = operation.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = contentColor,
                    )
                    Text(
                        text = operation.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
                Canvas(modifier = Modifier.size(18.dp)) {
                    val stroke = size.minDimension * 0.13f
                    val w = size.width
                    val h = size.height
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.3f, h * 0.08f),
                        end = Offset(w * 0.66f, h * 0.5f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.66f, h * 0.5f),
                        end = Offset(w * 0.3f, h * 0.92f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    OperationGlyph(
                        operation = operation,
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = operation.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                )
                Text(
                    text = operation.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun ApprovedTransactionRow(
    transaction: ApprovedTransaction,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            OperationGlyph(
                operation = transaction.operation,
                modifier = Modifier.size(21.dp),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.operation.label,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = transaction.id,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            val amount = transaction.amountMinor?.let(AmountParser::format)
            Text(
                text = amount?.let { "$it CZK" } ?: "—",
                style = MaterialTheme.typography.titleSmall,
                color = TerminalSuccess,
            )
            Text(
                text = transaction.recordedAt.take(8),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun StateTimelineCard(
    events: List<StateEvent>,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    Card(
        modifier = modifier.fillMaxWidth(),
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
                        .heightIn(max = 180.dp)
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
fun ErrorDetailRows(error: TransactionError) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DetailRow("code", error.code.name)
        DetailRow("severity", error.severity.name)
        DetailRow("recovery", error.recovery.name)
    }
}

@Composable
fun DetailRow(label: String, value: String) {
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
fun PresentCardAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "present-card")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "present-card-pulse",
    )
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val min = size.minDimension
            for (index in 0..2) {
                val p = (phase + index / 3f) % 1f
                val radius = min * (0.22f + 0.24f * p)
                drawCircle(
                    color = accent.copy(alpha = (1f - p) * 0.32f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = min * 0.012f),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.linearGradient(listOf(BrandNavy, BrandTeal))),
            contentAlignment = Alignment.Center,
        ) {
            ContactlessGlyph(modifier = Modifier.size(64.dp))
        }
    }
}

@Composable
fun ResultBadge(
    state: TransactionState,
    modifier: Modifier = Modifier,
) {
    val accent = stateAccent(state)
    val progress = remember { Animatable(0f) }
    LaunchedEffect(state) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
    }
    val value = progress.value
    Canvas(modifier = modifier) {
        val min = size.minDimension
        val center = Offset(size.width / 2f, size.height / 2f)
        val enter = (value / 0.3f).coerceIn(0f, 1f)
        val scale = 0.72f + 0.28f * enter
        val radius = min * 0.36f * scale
        drawCircle(
            color = accent.copy(alpha = 0.16f),
            radius = radius * 1.28f,
            center = center,
        )
        drawCircle(color = accent, radius = radius, center = center)
        val glyphProgress = ((value - 0.28f) / 0.72f).coerceIn(0f, 1f)
        val stroke = min * 0.085f
        val glyphColor = Color.White
        when (state) {
            TransactionState.Approved -> {
                val a = Offset(center.x - radius * 0.45f, center.y + radius * 0.02f)
                val b = Offset(center.x - radius * 0.12f, center.y + radius * 0.34f)
                val c = Offset(center.x + radius * 0.48f, center.y - radius * 0.30f)
                val first = (glyphProgress / 0.42f).coerceIn(0f, 1f)
                if (first > 0f) {
                    drawLine(
                        color = glyphColor,
                        start = a,
                        end = interpolate(a, b, first),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
                val second = ((glyphProgress - 0.42f) / 0.58f).coerceIn(0f, 1f)
                if (second > 0f) {
                    drawLine(
                        color = glyphColor,
                        start = b,
                        end = interpolate(b, c, second),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
            is TransactionState.Declined, is TransactionState.TechnicalError -> {
                val inset = radius * 0.4f
                val topLeft = Offset(center.x - inset, center.y - inset)
                val bottomRight = Offset(center.x + inset, center.y + inset)
                val topRight = Offset(center.x + inset, center.y - inset)
                val bottomLeft = Offset(center.x - inset, center.y + inset)
                if (glyphProgress > 0f) {
                    drawLine(
                        color = glyphColor,
                        start = topLeft,
                        end = interpolate(topLeft, bottomRight, glyphProgress),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
                val second = ((glyphProgress - 0.25f) / 0.75f).coerceIn(0f, 1f)
                if (second > 0f) {
                    drawLine(
                        color = glyphColor,
                        start = topRight,
                        end = interpolate(topRight, bottomLeft, second),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
            TransactionState.Cancelled -> {
                val half = radius * 0.4f * glyphProgress
                drawLine(
                    color = glyphColor,
                    start = Offset(center.x - half, center.y),
                    end = Offset(center.x + half, center.y),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            else -> Unit
        }
    }
}

private fun interpolate(start: Offset, end: Offset, fraction: Float): Offset = Offset(
    x = start.x + (end.x - start.x) * fraction,
    y = start.y + (end.y - start.y) * fraction,
)

@Composable
fun stateAccent(state: TransactionState): Color = when (state) {
    TransactionState.Approved -> TerminalSuccess
    is TransactionState.Declined -> MaterialTheme.colorScheme.error
    is TransactionState.TechnicalError -> TerminalWarning
    TransactionState.Cancelled,
    TransactionState.Idle,
    -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun FooterNote(modifier: Modifier = Modifier) {
    Text(
        text = "Demo only — no EMV processing, no acquirer call. NFC read returns only the tag UID.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    )
}
