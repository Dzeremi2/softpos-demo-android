package io.github.dzeremi2.softpos.demo.payment

import io.github.dzeremi2.softpos.core.Amount
import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.error.CardRejected
import io.github.dzeremi2.softpos.core.error.PinFailed
import io.github.dzeremi2.softpos.core.port.AuthorizationDecision
import io.github.dzeremi2.softpos.core.port.AuthorizationRequest
import io.github.dzeremi2.softpos.core.port.CardData
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthorizationScenariosTest {
    private fun request(pin: String?) = AuthorizationRequest(
        amount = Amount(10_000),
        cardData = CardData(token = "04A1B2C3D4E5F6", pinRequired = pin != null),
        pin = pin,
        reference = null,
    )

    @Test
    fun wrongPinAdapterApprovesDemoPin() {
        val result = WrongPinAuthorizationAdapter().authorize(request("1234"))

        assertEquals(Outcome.Success(AuthorizationDecision.Approved), result)
    }

    @Test
    fun wrongPinAdapterDeclinesOtherPinsWithPinFailed() {
        val result = WrongPinAuthorizationAdapter().authorize(request("0000"))

        assertEquals(Outcome.Success(AuthorizationDecision.Declined(PinFailed)), result)
    }

    @Test
    fun scenarioPortSwitchesBetweenInjectedAdapters() {
        var scenario = AuthScenario.Approve
        val port = ScenarioAuthorizationPort { scenario }

        assertEquals(Outcome.Success(AuthorizationDecision.Approved), port.authorize(request("1234")))

        scenario = AuthScenario.Decline
        assertEquals(
            Outcome.Success(AuthorizationDecision.Declined(CardRejected)),
            port.authorize(request("1234")),
        )

        scenario = AuthScenario.WrongPin
        assertEquals(
            Outcome.Success(AuthorizationDecision.Declined(PinFailed)),
            port.authorize(request("0000")),
        )
    }
}
