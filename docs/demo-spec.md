# Demo application — specification

## Purpose

Show a third-party application consuming the SoftPOS SDK: real Android NFC (tag
UID read) together with the SDK's simulated authorization. The app is the visual
demo for the thesis defence. It is **not** a payment product.

Authoritative API: https://github.com/Dzeremi2/softpos-sdk (`spec/06-api.md`
and the sources of `io.github.dzeremi2.softpos:core:0.1.0`). Do not invent
names — the ones used below are the real ones.

## Screen (single Activity, Jetpack Compose)

- **Amount** field, pre-filled `250,00`, editable (decimal comma, CZK).
  Parsed to `Amount(minorUnits)` (`250,00` → `25000`).
- **Pay** button.
- **Cancel** action, enabled only while the state is `AwaitingPin`
  (see "Why cancel only there" below).
- **PIN dialog**: 4-digit input, shown when the state is `AwaitingPin`;
  buttons "Confirm" and "Cancel transaction".
- **State list**: every state received by the listener, appended in order with
  a timestamp (monospace, scrollable).
- **Result line**: terminal state and, for `Declined(error)` /
  `TechnicalError(error)`, the error code, severity and recovery.
- **Scenario switches**:
  - Authorization: *Approve* / *Decline*.
  - "Card asks for PIN": on / off — this is the `pinRequired` flag that the NFC
    adapter puts into `CardData`.

## Wiring

```kotlin
val core = SoftPosCore(
    nfc = AndroidNfcAdapter(activity, pinRequired = pinSwitch),
    authorization = authorizationFor(scenario),   // AuthorizationPort
)
core.listener = StateListener { state -> /* post to main thread, append to list */ }
```

`AuthorizationPort` implementation by scenario:

- *Approve*: `MockAuthorizationAdapter()` from `auth-mock` (default approves).
- *Decline*: `MockAuthorizationAdapter(Outcome.Success(AuthorizationDecision.Declined(CardRejected)))`.
- *Wrong-PIN check* (needed for the retry flow): an app-owned adapter that
  returns `Outcome.Success(AuthorizationDecision.Declined(PinFailed))` when
  `request.pin != "1234"`, otherwise `Outcome.Success(AuthorizationDecision.Approved)`.

The UI/ViewModel code is the same for all scenarios — only the injected
`AuthorizationPort` implementation changes (that is the point of NFR11/FR10).

**Threading.** The core is synchronous and single-threaded: `readCard()` blocks
the calling thread, and the listener fires synchronously on that thread before
the call returns. Run `startSale`, `submitPin`, `cancel` on a background thread
(single-thread executor is fine) and switch to the main thread for UI state.
Never call two core methods at the same time.

**Why cancel only there.** While `readCard()` blocks (state `AwaitingCard`) the
core is busy; calling `cancel()` from the UI thread concurrently is not allowed.
In `AwaitingPin` no call is in flight (`startSale` has already returned), so
`core.cancel()` is safe — that is where the Cancel action lives.

## Flows (acceptance criteria)

1. **Approve, no PIN.** Pay → `AwaitingCard` → tap any NFC tag → `CardDetected`
   → `OnlineAuth` → `Approved`. The state list shows these states in order; the
   result line shows `Approved` and the transaction id.
2. **PIN required, correct PIN.** "Card asks for PIN" on, Approve. Pay → tap tag
   → `CardDetected` → `AwaitingPin`; dialog appears, enter `1234` → `OnlineAuth`
   → `Approved`.
3. **PIN required, wrong PIN.** Enter `0000` → `submitPin` returns
   `Outcome.Failure(PinFailed)`, the state **stays** `AwaitingPin` (no new state
   is emitted), the dialog shows the error and stays open; entering `1234`
   afterwards completes the flow.
4. **Decline.** Scenario Decline. Pay → tap tag → `OnlineAuth` → `Declined(CardRejected)`;
   the result line shows the code, severity and recovery.
5. **Cancel.** "Card asks for PIN" on. In the PIN dialog press "Cancel
   transaction" → `Cancelled`; the dialog closes.
6. **Timeout.** Pay and do not tap any tag for the adapter timeout (e.g. 30 s):
   the adapter returns `Outcome.Failure(Timeout)` → the core moves to
   `TechnicalError(Timeout)`; the UI shows it.
7. **Re-run.** After any terminal state the next Pay starts a fresh transaction
   with a new id; the state list is cleared or visibly separated per transaction.

## README must state

- What the app is: a demo consumer of `io.github.dzeremi2.softpos:core:0.1.0`.
- What it is **not**: no EMV transaction processing, no real authorization; the
  NFC read returns only the tag UID; the PIN is a demo dialog.
- How to build and run (`./gradlew installDebug`), and that a physical phone
  with NFC is needed for the real read (emulators have no NFC).
