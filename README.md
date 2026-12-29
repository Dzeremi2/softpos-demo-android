# SoftPOS Demo (Android)

Android terminal-style demo application that consumes the
[softpos-sdk](https://github.com/Dzeremi2/softpos-sdk). It is a third-party
consumer: the SDK is a published Maven Central artifact and the app uses only
its public API.

## What it is

A small Jetpack Compose terminal app with three activities that runs real
transactions through `io.github.dzeremi2.softpos:core:0.1.0`:

- **Terminal home** — editable amount (decimal comma, CZK), one tile for every
  SDK transaction type (**Sale**, **Pre-authorisation**, **Capture**, **Refund**
  and **Reversal**), recent approved transactions, and the demo controls:
  - Authorization result: **Approve** / **Decline** / **Wrong PIN**.
  - **Card asks for PIN** switch — the `pinRequired` flag put into `CardData`.
  - NFC availability indicator.
- **Transaction screen** — opened for each operation:
  - Reference-required operations (Capture / Refund / Reversal) first let you
    pick or type the approved transaction ID, then continue to the card prompt.
  - Animated **Present card** screen while the SDK waits for an NFC read, with
    a debug **Simulate NFC tag** action for emulators.
  - Full-screen PIN keypad when the SDK state is `AwaitingPin`; a wrong PIN
    shows the error and keeps the screen open, and Cancel is available there.
  - Animated result: green checkmark for **Approved**, red cross for
    **Declined** with a plain-language reason plus the SDK error code, severity
    and recovery. Technical errors and cancellation have their own result.
  - The timestamped SDK state timeline for the transaction.
- **Transaction history** — the approved transactions from this session, whose
  IDs are used as references for Capture / Refund / Reversal.

**NFC is real** — the app implements `NfcPort` with Android reader mode and
returns the UID of any 13.56 MHz tag as `CardData.token`. **Authorization is
simulated** — the app injects `MockAuthorizationAdapter` from `auth-mock`
(Approve / Decline `CardRejected`) or a small app-owned adapter that returns
`PinFailed` for any PIN other than `1234`. No acquirer is called.

Behaviour and acceptance criteria: [`docs/demo-spec.md`](docs/demo-spec.md).

## What it is not

- No EMV transaction processing: the NFC read only returns the tag UID.
- No cryptography, no card data beyond the tag UID, no acquirer is called.
- No real authorization — the PIN is a demo keypad (`1234` for the wrong-PIN
  scenario).
- Not a payment product. Transaction history lives in memory for the session.

## SDK dependencies

```kotlin
implementation("io.github.dzeremi2.softpos:core:0.1.0")
implementation("io.github.dzeremi2.softpos:auth-mock:0.1.0")
testImplementation("io.github.dzeremi2.softpos:nfc-mock:0.1.0")
```

The core is synchronous and single-threaded. The app keeps one shared session in
`SoftPosApplication`, calls its entry points on a single background executor and
marshals states back to the main thread for Compose.

## Build and checks

```bash
./gradlew build
./gradlew test
./gradlew installDebug
```

A physical phone with NFC is needed for the real tag read — emulators have no
NFC (the transaction screen therefore offers the debug **Simulate NFC tag**
action).

## Licence

Apache License 2.0 — see [LICENSE](LICENSE).
