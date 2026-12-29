# Demo application — specification

## Purpose

Show a third-party terminal-style Android application consuming the SoftPOS
SDK: real Android NFC (tag UID read) together with the SDK's simulated
authorization. The app is the visual demo for the thesis defence. It is **not**
a payment product.

Authoritative API: https://github.com/Dzeremi2/softpos-sdk (`spec/06-api.md`
and the sources of `io.github.dzeremi2.softpos:core:0.1.0`). Do not invent
names — the ones used below are the real ones.

## Screens (multiple Activities, Jetpack Compose)

The app has a terminal-like flow with three activities sharing one session in
`SoftPosApplication`:

1. **MainActivity — terminal home**
   - **Amount** panel, pre-filled `250,00`, editable (decimal comma, CZK).
     Parsed to `Amount(minorUnits)` (`250,00` → `25000`).
   - **Operation tiles**: Sale, Pre-auth, Capture, Refund, Reverse. Tapping a
     tile opens `TransactionActivity` for that operation.
   - **Demo controls**:
     - Authorization result: *Approve* / *Decline* / *Wrong PIN*.
     - "Card asks for PIN": on / off — this is the `pinRequired` flag that the
       NFC adapter puts into `CardData`.
     - NFC availability indicator.
   - Recent approved transactions and a History entry point.
2. **TransactionActivity — one operation flow**
   - For Capture / Refund / Reverse: a details step with the reference
     transaction ID field and chips for approved transactions.
   - Animated **Present card** stage while the SDK waits for a card, with the
     debug **Simulate NFC tag** action.
   - Full-screen **PIN keypad** while the state is `AwaitingPin`, with Confirm,
     Cancel transaction and the error message for a wrong PIN.
   - Processing stage for `CardDetected` / `OnlineAuth`.
   - **Result stage**: animated green checkmark for `Approved`, animated red
     cross for `Declined` with a plain-language reason and the error code,
     severity and recovery. `TechnicalError` and `Cancelled` get their own
     result screens.
   - **State timeline**: every state received by the SDK listener, appended in
     order with a timestamp (monospace, scrollable).
3. **HistoryActivity — session history**
   - All approved transactions from this session with operation, amount and
     transaction ID; used as references for follow-up operations.

## Wiring

```kotlin
val core = SoftPosCore(
    nfc = AndroidNfcAdapter(pinRequired = pinSwitch),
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

The UI code is the same for all scenarios — only the injected
`AuthorizationPort` implementation changes (that is the point of NFR11/FR10).

**Threading.** The core is synchronous and single-threaded: `readCard()` blocks
the calling thread, and the listener fires synchronously on that thread before
the call returns. Run `startSale`, `submitPin`, `cancel` and the other entry
points on a background thread (single-thread executor is fine) and switch to the
main thread for UI state. Never call two core methods at the same time.

**Why cancel only there.** While `readCard()` blocks (state `AwaitingCard`) the
core is busy; calling `cancel()` from the UI thread concurrently is not allowed.
In `AwaitingPin` no call is in flight (`startSale` has already returned), so
`core.cancel()` is safe — that is where the Cancel action lives.

## Flows (acceptance criteria)

1. **Approve, no PIN.** Choose Sale → `TransactionActivity` shows *Present
   card* → tap any NFC tag (or Simulate tag) → `CardDetected` → `OnlineAuth` →
   `Approved`. The result shows the animated checkmark and transaction ID; the
   timeline shows the states in order.
2. **PIN required, correct PIN.** "Card asks for PIN" on, Approve. Choose Sale →
   present tag → `CardDetected` → `AwaitingPin`; PIN keypad appears, enter
   `1234` → Confirm → `OnlineAuth` → `Approved`.
3. **PIN required, wrong PIN.** Enter `0000` → `submitPin` returns
   `Outcome.Failure(PinFailed)`, the state **stays** `AwaitingPin` (no new state
   is emitted), the keypad shows the error and stays open; entering `1234`
   afterwards completes the flow.
4. **Decline.** Scenario Decline. Choose Sale → present tag → `OnlineAuth` →
   `Declined(CardRejected)`; the result shows the animated cross and the plain-
   language reason plus code, severity and recovery.
5. **Cancel.** "Card asks for PIN" on. In the PIN keypad press "Cancel
   transaction" → `Cancelled`; the result shows the cancellation.
6. **Timeout.** Choose Sale and do not tap any tag for the adapter timeout
   (e.g. 30 s): the adapter returns `Outcome.Failure(Timeout)` → the core moves
   to `TechnicalError(Timeout)`; the UI shows it with the timeout explanation.
7. **Follow-up operations.** After an approved Sale / Pre-auth, choose Refund /
   Capture / Reverse → TransactionActivity shows the details step with the
   approved reference pre-selected and editable → Continue → present tag /
   authorize → result. History lists the approved transaction IDs.
8. **Re-run.** After any terminal state, Done returns to the home screen and
   the next operation starts a fresh transaction with a new id; the state list
   is cleared per transaction.

## README must state

- What the app is: a demo consumer of `io.github.dzeremi2.softpos:core:0.1.0`.
- What it is **not**: no EMV transaction processing, no real authorization; the
  NFC read returns only the tag UID; the PIN is a demo keypad.
- How to build and run (`./gradlew installDebug`), and that a physical phone
  with NFC is needed for the real read (emulators have no NFC).
