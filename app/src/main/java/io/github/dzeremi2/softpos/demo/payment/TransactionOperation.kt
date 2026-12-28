package io.github.dzeremi2.softpos.demo.payment

enum class TransactionOperation(
    val label: String,
    val buttonLabel: String,
    val needsAmount: Boolean,
    val needsReference: Boolean,
    val preferredReferenceOperation: TransactionOperation?,
) {
    Sale(
        label = "Sale",
        buttonLabel = "Pay",
        needsAmount = true,
        needsReference = false,
        preferredReferenceOperation = null,
    ),
    PreAuth(
        label = "Pre-auth",
        buttonLabel = "Pre-authorize",
        needsAmount = true,
        needsReference = false,
        preferredReferenceOperation = null,
    ),
    Capture(
        label = "Capture",
        buttonLabel = "Capture",
        needsAmount = true,
        needsReference = true,
        preferredReferenceOperation = PreAuth,
    ),
    Refund(
        label = "Refund",
        buttonLabel = "Refund",
        needsAmount = true,
        needsReference = true,
        preferredReferenceOperation = Sale,
    ),
    Reverse(
        label = "Reverse",
        buttonLabel = "Reverse",
        needsAmount = false,
        needsReference = true,
        preferredReferenceOperation = null,
    ),
}
