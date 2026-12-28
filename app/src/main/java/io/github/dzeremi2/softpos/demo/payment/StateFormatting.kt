package io.github.dzeremi2.softpos.demo.payment

import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.state.TransactionState

fun TransactionState.eventText(): String = when (this) {
    TransactionState.Idle -> "Idle"
    TransactionState.AwaitingCard -> "AwaitingCard"
    is TransactionState.CardDetected ->
        "CardDetected(token=${cardData.token}, pinRequired=${cardData.pinRequired})"
    TransactionState.AwaitingPin -> "AwaitingPin"
    TransactionState.OnlineAuth -> "OnlineAuth"
    TransactionState.Approved -> "Approved"
    is TransactionState.Declined -> "Declined(${error.code})"
    is TransactionState.TechnicalError -> "TechnicalError(${error.code})"
    TransactionState.Cancelled -> "Cancelled"
}

fun TransactionState.shortTitle(): String = when (this) {
    TransactionState.Idle -> "Ready"
    TransactionState.AwaitingCard -> "Awaiting card"
    is TransactionState.CardDetected -> "Card detected"
    TransactionState.AwaitingPin -> "Awaiting PIN"
    TransactionState.OnlineAuth -> "Authorizing"
    TransactionState.Approved -> "Approved"
    is TransactionState.Declined -> "Declined"
    is TransactionState.TechnicalError -> "Technical error"
    TransactionState.Cancelled -> "Cancelled"
}

fun TransactionError.describe(): String =
    "code=${code.name} · severity=${severity.name} · recovery=${recovery.name}"
