package io.github.dzeremi2.softpos.demo.payment

enum class TransactionOperation(
    val label: String,
    val buttonLabel: String,
    val description: String,
    val needsAmount: Boolean,
    val needsReference: Boolean,
    val preferredReferenceOperation: TransactionOperation?,
) {
    Sale(
        label = "Sale",
        buttonLabel = "Pay",
        description = "Charge a card",
        needsAmount = true,
        needsReference = false,
        preferredReferenceOperation = null,
    ),
    PreAuth(
        label = "Pre-auth",
        buttonLabel = "Pre-authorize",
        description = "Hold funds",
        needsAmount = true,
        needsReference = false,
        preferredReferenceOperation = null,
    ),
    Capture(
        label = "Capture",
        buttonLabel = "Capture",
        description = "Complete pre-auth",
        needsAmount = true,
        needsReference = true,
        preferredReferenceOperation = PreAuth,
    ),
    Refund(
        label = "Refund",
        buttonLabel = "Refund",
        description = "Return a sale",
        needsAmount = true,
        needsReference = true,
        preferredReferenceOperation = Sale,
    ),
    Reverse(
        label = "Reverse",
        buttonLabel = "Reverse",
        description = "Void a transaction",
        needsAmount = false,
        needsReference = true,
        preferredReferenceOperation = null,
    ),
}
