# SoftPos Demo (Android)

Android demo application that consumes the
[softpos-sdk](https://github.com/Dzeremi2/softpos-sdk). It is a third-party
consumer: the SDK is a published Maven artifact and the app uses only its
public API.

## What it is

A single polished screen (Jetpack Compose) that runs transactions through
`io.github.dzeremi2.softpos:core:0.1.0`:

- All SDK transaction types: **Sale**, **Pre-authorisation**, **Capture**,
  **Refund** and **Reversal**.
- **NFC is real** — the app implements `NfcPort` with Android reader mode and
  returns the UID of any 13.56 MHz tag as `CardData.token`. A debug
  **Simulate tag** action lets you exercise the flow on an emulator.
- **Authorization is simulated** — the app injects `MockAuthorizationAdapter`
  from `auth-mock` (Approve / Decline `CardRejected`) or a small app-owned
  adapter that returns `PinFailed` for any PIN other than `1234`.
- A 4-digit PIN dialog appears when the SDK state is `AwaitingPin`; a wrong PIN
  shows the error and keeps the dialog open. Cancel is available only there.
- Every state received by the SDK listener is shown in a timestamped monospace
  timeline, with a result card showing error code, severity and recovery.
- Approved transaction IDs are kept so follow-up Capture / Refund / Reversal
  operations can reuse a reference.

Behaviour and acceptance criteria: [`docs/demo-spec.md`](docs/demo-spec.md).

## What it is not

- No EMV transaction processing: the NFC read only returns the tag UID.
- No cryptography, no card data beyond the tag UID, no acquirer is called.
- No real authorization — the PIN is a demo dialog (`1234` for the wrong-PIN
  scenario).
- Not a payment product.

## SDK dependencies

```kotlin
implementation("io.github.dzeremi2.softpos:core:0.1.0")
implementation("io.github.dzeremi2.softpos:auth-mock:0.1.0")
testImplementation("io.github.dzeremi2.softpos:nfc-mock:0.1.0")
```

The core is synchronous and single-threaded. The app calls its entry points on
a single background executor and marshals states back to the main thread for
Compose.

## Build and checks

```bash
./gradlew build
./gradlew test
./gradlew installDebug
```

A physical phone with NFC is needed for the real tag read — emulators have no
NFC (the app therefore offers the debug **Simulate tag** action).

## Licence

Apache License 2.0 — see [LICENSE](LICENSE).
