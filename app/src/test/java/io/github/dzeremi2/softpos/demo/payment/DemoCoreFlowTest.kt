package io.github.dzeremi2.softpos.demo.payment

import io.github.dzeremi2.softpos.auth.mock.MockAuthorizationAdapter
import io.github.dzeremi2.softpos.core.Amount
import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.SoftPosCore
import io.github.dzeremi2.softpos.core.StateListener
import io.github.dzeremi2.softpos.core.TransactionId
import io.github.dzeremi2.softpos.core.error.CardRejected
import io.github.dzeremi2.softpos.core.error.PinFailed
import io.github.dzeremi2.softpos.core.error.Timeout
import io.github.dzeremi2.softpos.core.port.AuthorizationDecision
import io.github.dzeremi2.softpos.core.port.AuthorizationPort
import io.github.dzeremi2.softpos.core.port.CardData
import io.github.dzeremi2.softpos.core.port.NfcPort
import io.github.dzeremi2.softpos.core.state.TransactionState
import io.github.dzeremi2.softpos.nfc.mock.MockNfcAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoCoreFlowTest {
    private fun core(
        nfc: NfcPort = MockNfcAdapter(),
        authorization: AuthorizationPort = MockAuthorizationAdapter(),
    ) = SoftPosCore(nfc = nfc, authorization = authorization)

    private fun approvedId(outcome: Outcome<TransactionId>): TransactionId {
        assertTrue(outcome is Outcome.Success)
        return (outcome as Outcome.Success).value
    }

    @Test
    fun saleWithoutPinWalksTheWholeStateMachine() {
        val core = core()
        val states = mutableListOf<TransactionState>()
        core.listener = StateListener { states += it }

        approvedId(core.startSale(Amount(25_000)))

        assertTrue(states[0] is TransactionState.AwaitingCard)
        assertTrue(states[1] is TransactionState.CardDetected)
        assertEquals(TransactionState.OnlineAuth, states[2])
        assertEquals(TransactionState.Approved, states[3])
        assertEquals(TransactionState.Approved, core.state)
    }

    @Test
    fun wrongPinKeepsAwaitingPinAndEmitsNoState() {
        val nfc = MockNfcAdapter(Outcome.Success(CardData(token = "ABC123", pinRequired = true)))
        val core = core(nfc = nfc, authorization = WrongPinAuthorizationAdapter())
        val states = mutableListOf<TransactionState>()
        core.listener = StateListener { states += it }

        approvedId(core.startSale(Amount(10_000)))
        assertEquals(TransactionState.AwaitingPin, core.state)
        val eventsBeforeWrongPin = states.size

        assertEquals(Outcome.Failure(PinFailed), core.submitPin("0000"))
        assertEquals(TransactionState.AwaitingPin, core.state)
        assertEquals(eventsBeforeWrongPin, states.size)

        assertTrue(core.submitPin("1234") is Outcome.Success)
        assertEquals(TransactionState.Approved, core.state)
        assertTrue(states.contains(TransactionState.OnlineAuth))
    }

    @Test
    fun declineScenarioEndsInDeclinedCardRejected() {
        val core = core(
            authorization = MockAuthorizationAdapter(
                Outcome.Success(AuthorizationDecision.Declined(CardRejected)),
            ),
        )

        assertEquals(Outcome.Failure(CardRejected), core.startSale(Amount(1_000)))
        assertEquals(TransactionState.Declined(CardRejected), core.state)
    }

    @Test
    fun cancelIsSafeWhileAwaitingPin() {
        val nfc = MockNfcAdapter(Outcome.Success(CardData(token = "TAG", pinRequired = true)))
        val core = core(nfc = nfc)

        approvedId(core.startSale(Amount(1_000)))
        assertEquals(TransactionState.AwaitingPin, core.state)

        assertEquals(Outcome.Success(Unit), core.cancel())
        assertEquals(TransactionState.Cancelled, core.state)
    }

    @Test
    fun nfcTimeoutEndsInTechnicalError() {
        val core = core(nfc = MockNfcAdapter(Outcome.Failure(Timeout)))

        assertEquals(Outcome.Failure(Timeout), core.startSale(Amount(1_000)))
        assertEquals(TransactionState.TechnicalError(Timeout), core.state)
    }

    @Test
    fun followUpOperationsEnterOnlineAuthAndApprove() {
        val core = core()
        val states = mutableListOf<TransactionState>()
        core.listener = StateListener { states += it }

        val preAuthId = approvedId(core.startPreAuth(Amount(10_000)))
        states.clear()
        approvedId(core.capture(preAuthId, Amount(8_000)))
        assertEquals(
            listOf<TransactionState>(TransactionState.OnlineAuth, TransactionState.Approved),
            states,
        )

        val saleId = approvedId(core.startSale(Amount(10_000)))
        states.clear()
        approvedId(core.refund(saleId, Amount(2_000)))
        assertEquals(
            listOf<TransactionState>(TransactionState.OnlineAuth, TransactionState.Approved),
            states,
        )

        states.clear()
        approvedId(core.reverse(saleId))
        assertEquals(
            listOf<TransactionState>(TransactionState.OnlineAuth, TransactionState.Approved),
            states,
        )
    }
}
