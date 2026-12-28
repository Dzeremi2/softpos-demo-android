package io.github.dzeremi2.softpos.demo.payment

import io.github.dzeremi2.softpos.auth.mock.MockAuthorizationAdapter
import io.github.dzeremi2.softpos.core.Outcome
import io.github.dzeremi2.softpos.core.error.CardRejected
import io.github.dzeremi2.softpos.core.error.PinFailed
import io.github.dzeremi2.softpos.core.port.AuthorizationDecision
import io.github.dzeremi2.softpos.core.port.AuthorizationPort
import io.github.dzeremi2.softpos.core.port.AuthorizationRequest

enum class AuthScenario(val label: String, val description: String) {
    Approve(
        label = "Approve",
        description = "MockAuthorizationAdapter approves every request.",
    ),
    Decline(
        label = "Decline",
        description = "Returns Declined(CardRejected) without calling an acquirer.",
    ),
    WrongPin(
        label = "Wrong PIN",
        description = "PIN 1234 approves; any other PIN returns PinFailed and keeps AwaitingPin.",
    ),
}

class WrongPinAuthorizationAdapter : AuthorizationPort {
    override fun authorize(request: AuthorizationRequest): Outcome<AuthorizationDecision> {
        val decision = if (request.pin == DEMO_PIN) {
            AuthorizationDecision.Approved
        } else {
            AuthorizationDecision.Declined(PinFailed)
        }
        return Outcome.Success(decision)
    }

    companion object {
        const val DEMO_PIN = "1234"
    }
}

class ScenarioAuthorizationPort(
    private val scenario: () -> AuthScenario,
) : AuthorizationPort {
    private val approveAdapter = MockAuthorizationAdapter()
    private val declineAdapter = MockAuthorizationAdapter(
        Outcome.Success(AuthorizationDecision.Declined(CardRejected)),
    )
    private val wrongPinAdapter = WrongPinAuthorizationAdapter()

    override fun authorize(request: AuthorizationRequest): Outcome<AuthorizationDecision> =
        when (scenario()) {
            AuthScenario.Approve -> approveAdapter.authorize(request)
            AuthScenario.Decline -> declineAdapter.authorize(request)
            AuthScenario.WrongPin -> wrongPinAdapter.authorize(request)
        }
}
