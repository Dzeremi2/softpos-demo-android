package io.github.dzeremi2.softpos.demo.payment

import io.github.dzeremi2.softpos.core.error.CardBlocked
import io.github.dzeremi2.softpos.core.error.CardRejected
import io.github.dzeremi2.softpos.core.error.CommunicationError
import io.github.dzeremi2.softpos.core.error.InsufficientFunds
import io.github.dzeremi2.softpos.core.error.PinFailed
import io.github.dzeremi2.softpos.core.error.Timeout
import io.github.dzeremi2.softpos.core.error.TransactionError
import io.github.dzeremi2.softpos.core.state.TransactionState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StateFormattingTest {
    @Test
    fun everyErrorHasPlainLanguageExplanation() {
        val errors: List<TransactionError> = listOf(
            PinFailed,
            CardRejected,
            InsufficientFunds,
            CardBlocked,
            Timeout,
            CommunicationError,
        )
        errors.forEach { error ->
            assertTrue(error.reasonTitle().isNotBlank())
            assertTrue(error.reasonDetail().isNotBlank())
            assertTrue(error.describe().contains(error.code.name))
        }
    }

    @Test
    fun shortTitlesUseTerminalLanguage() {
        assertTrue(TransactionState.AwaitingCard.shortTitle().contains("Present", ignoreCase = true))
        assertFalse(TransactionState.Approved.shortTitle().isBlank())
    }
}
