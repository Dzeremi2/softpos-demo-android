package io.github.dzeremi2.softpos.demo.payment

import io.github.dzeremi2.softpos.core.error.ErrorCode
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
    TransactionState.AwaitingCard -> "Present card"
    is TransactionState.CardDetected -> "Card detected"
    TransactionState.AwaitingPin -> "Enter PIN"
    TransactionState.OnlineAuth -> "Authorizing"
    TransactionState.Approved -> "Approved"
    is TransactionState.Declined -> "Declined"
    is TransactionState.TechnicalError -> "Technical error"
    TransactionState.Cancelled -> "Cancelled"
}

fun TransactionError.describe(): String =
    "code=${code.name} · severity=${severity.name} · recovery=${recovery.name}"

fun TransactionError.reasonTitle(): String = when (code) {
    ErrorCode.PinFailed -> "Incorrect PIN"
    ErrorCode.CardRejected -> "Card rejected"
    ErrorCode.InsufficientFunds -> "Insufficient funds"
    ErrorCode.CardBlocked -> "Card blocked"
    ErrorCode.Timeout -> "Card read timed out"
    ErrorCode.CommunicationError -> "NFC communication error"
}

fun TransactionError.reasonDetail(): String = when (code) {
    ErrorCode.PinFailed ->
        "The card holder entered the wrong PIN. In this demo the correct PIN is 1234."
    ErrorCode.CardRejected ->
        "The authorization port declined this card. In the demo this is the Decline scenario."
    ErrorCode.InsufficientFunds ->
        "The issuer reported that the card does not have enough funds for this transaction."
    ErrorCode.CardBlocked ->
        "The card is blocked and cannot be used for this transaction."
    ErrorCode.Timeout ->
        "No NFC card or tag was presented before the card-read timeout expired."
    ErrorCode.CommunicationError ->
        "The NFC read ended before a card UID could be read. Try presenting the card again."
}
