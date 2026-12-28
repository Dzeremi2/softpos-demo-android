# AGENTS.md

Guidance for coding agents working in this repository.

## What this repository is

An **Android demo application** that consumes the `softpos-sdk`. It is a
third-party consumer: the SDK comes as a published Maven artifact and the app
uses only its public API. The point of the repo is to show that an application
can be built on the SDK without touching its source.

The SDK lives in a separate repository and is **not** modified from here:
https://github.com/Dzeremi2/softpos-sdk — its `spec/` directory is the
authoritative description of the API.

## What the app does

One screen with an amount, a Pay button, the list of transaction states received
from the SDK, a PIN dialog when the SDK asks for a PIN, and a Cancel action while
the transaction waits for a PIN.

- NFC is **real**: the app implements `NfcPort` with Android reader mode and
  returns the UID of any 13.56 MHz tag as `CardData.token`.
- Authorization is **simulated**: the app uses the SDK's
  `MockAuthorizationAdapter` (or a small app-owned adapter for the declined and
  wrong-PIN scenarios). No acquirer is called.
- Full behaviour and acceptance criteria: `docs/demo-spec.md`.

## The SDK contract (do not invent API)

Dependencies from Maven Central:

```kotlin
implementation("io.github.dzeremi2.softpos:core:0.1.0")
implementation("io.github.dzeremi2.softpos:auth-mock:0.1.0")
testImplementation("io.github.dzeremi2.softpos:nfc-mock:0.1.0")
```

- `SoftPosCore(nfc: NfcPort, authorization: AuthorizationPort)` — ports are
  injected through the constructor; the core never creates adapters.
- `core.listener = StateListener { state -> ... }`; `core.state` holds the
  current state and is readable at any time.
- Entry points: `startSale(amount)`, `startPreAuth(amount)`,
  `capture(id, amount)`, `refund(id, amount)`, `reverse(id)` →
  `Outcome<TransactionId>`; `submitPin(pin)` → `Outcome<Unit>`;
  `cancel()` → `Outcome<Unit>`.
- `Outcome` is sealed: `Outcome.Success(value)` / `Outcome.Failure(error)`.
- Errors are a sealed `TransactionError` hierarchy (`PinFailed`, `CardRejected`,
  `InsufficientFunds`, `CardBlocked`, `Timeout`, `CommunicationError`), each
  with `code`, `severity`, `recovery`.
- States: `Idle`, `AwaitingCard`, `CardDetected(cardData)`, `AwaitingPin`,
  `OnlineAuth`, `Approved`, `Declined(error)`, `TechnicalError(error)`,
  `Cancelled`. `AwaitingCard`…`OnlineAuth` are the `ActiveTransaction` states;
  the rest are terminal or idle.
- **The core is synchronous and single-threaded.** `readCard()` blocks until a
  card is read (or returns `Timeout`); the listener is invoked synchronously on
  the same thread before the entry point returns. Call entry points on a
  background thread and marshal states to the main thread for the UI.
- Wrong-state calls (e.g. `submitPin` outside `AwaitingPin`) throw
  `IllegalStateException`; invalid arguments throw `IllegalArgumentException`.

## Android specifics for the NFC adapter

- `NfcAdapter.enableReaderMode(activity, callback, FLAG_READER_NFC_A or
  FLAG_READER_NFC_B or FLAG_READER_NFC_F or FLAG_READER_NFC_V, null)` while the
  activity is in the foreground; disable it in `onPause`.
- Request the `NFC` permission in the manifest.
- `NfcPort.readCard()` must block until a tag arrives or a timeout expires —
  e.g. a `CountDownLatch` completed from `onTagDiscovered`, awaited with a
  timeout, timeout mapped to `Outcome.Failure(Timeout)`.
- `CardData(token = tag.id in hex, pinRequired = <scenario flag>)`. The UID read
  is **not** an EMV payment read; the README must say so.
- Emulators have no NFC: manual testing needs a physical phone. A debug
  "simulate tag" action is welcome so the UI can be exercised without a tag.

## Rules

- Never copy SDK sources into this repository; depend on the published artifact.
- No cryptography, no card data beyond the tag UID, no acquirer calls.
- English only (code, comments, docs, commits).
- One screen, Jetpack Compose. Keep the app small: it is a demo, not a product.
- Branch from `main`, small commits, pull request; do not push to `main` directly.

## Build and checks

`./gradlew build` and `./gradlew test` must pass; run `./gradlew detekt` if the
project configures it.

## Definition of done

- [ ] `./gradlew build` passes
- [ ] the flows in `docs/demo-spec.md` are reachable and verified on a device
- [ ] `README.md` explains what the app is and is not, and how to build it
- [ ] no SDK sources copied, no secrets, no vendor code
