# TraceCredit Mobile

[![CI](https://github.com/prasadrzl/TraceCreditApp-CMP/actions/workflows/ci.yml/badge.svg)](https://github.com/prasadrzl/TraceCreditApp-CMP/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/prasadrzl/TraceCreditApp-CMP/branch/master/graph/badge.svg)](https://codecov.io/gh/prasadrzl/TraceCreditApp-CMP)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.20-blue.svg)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.9.0-orange.svg)](https://www.jetbrains.com/compose-multiplatform/)
[![Platforms](https://img.shields.io/badge/Android%2026%2B%20%7C%20iOS%2015%2B-green.svg)](#)

Android + iOS client for the TraceCredit lending protocol, built as one Compose Multiplatform
codebase.

Standalone project. It talks to the TraceCredit Nest API, which lives separately in
`~/Documents/TraceCredit/api` — nothing here depends on that repo at build time.

## Opening in Android Studio

Open this directory — **not** a subfolder — via *File → Open*. Android Studio reads
`settings.gradle.kts` and picks up all five modules.

Two things worth setting before the first sync:

- **Install the Kotlin Multiplatform plugin** (*Settings → Plugins → Marketplace*). Without it the
  project still builds, but iOS source sets show as unresolved in the editor.
- **Use the bundled JBR** (*Settings → Build, Execution, Deployment → Build Tools → Gradle →
  Gradle JDK → jbr-21*). This machine has only JDK 25 system-wide, which is ahead of what AGP
  officially supports; the bundled JBR sidesteps that. Command-line builds work either way because
  `jvmToolchain(17)` pins compilation.

`local.properties` is git-ignored and points at the Android SDK. Cloning elsewhere, Android Studio
regenerates it on first sync.

To run: pick the `composeApp` configuration and an emulator or device. The app currently shows a
Home slice assembled from the component kit — enough to confirm the token system renders.

## Status

Phase 1 scaffold. Every module compiles for Android and all three iOS targets, the Android APK
builds, and the chain layer is covered by tests. Feature screens land in Phase 4 — see
[COMPONENT-INVENTORY.md](COMPONENT-INVENTORY.md).

```bash
./gradlew :composeApp:assembleDebug       # Android APK
./gradlew :core:chain:testDebugUnitTest   # 24 tests, incl. ABI selector drift check
./gradlew :composeApp:compileKotlinIosArm64
```

## Running on iOS

`iosApp/` holds the Xcode project. Open `iosApp/iosApp.xcodeproj`, pick a simulator, Run — the
"Compile Kotlin Framework" build phase invokes
`./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` and links `TraceCreditKit` in.

**Requires full Xcode**, not just Command Line Tools: the iOS SDK ships only with Xcode, and
without it the framework cannot link. See [iosApp/README.md](iosApp/README.md) for setup, the
Reown wiring steps, and the signatures to verify first.

## Modules

Module by build boundary and platform boundary; feature by package. Eleven feature modules would
mean ~120 KMP source sets to configure and an `export()` line per module in the iOS framework, for
parallelism a single developer cannot use.

| Module | Contains |
|---|---|
| `:composeApp` | App entry, Koin graph, nav, `feature/` packages |
| `:core:design` | `TcColors`, `TcTypography`, component kit, charts, `PreviewData` |
| `:core:data` | DTOs, Ktor services, WebSocket, polling repositories |
| `:core:chain` | ABI encoder, selectors, JSON-RPC, `BigInteger` money types |
| `:core:wallet` | `expect`/`actual` `WalletConnector` — the only Swift interop |

Promote a feature package to a module when a second developer causes merge conflicts in
`:composeApp`, or when incremental builds there exceed ~90s. Not before.

## Blockchain layer — why there is no ethers.js here

There is no viem/ethers equivalent in Kotlin Multiplatform. web3j is JVM-only so it cannot reach
iOS; KEthereum's crypto modules are JVM-bound. None of that matters, because the architecture
removed most of what ethers does:

| viem does | Here |
|---|---|
| RPC reads | `JsonRpc.kt` — Ktor + kotlinx.serialization |
| ABI encode/decode | `AbiEncoder.kt` — 6 functions, all static types |
| **Signing, key management, HD wallets** | **Absent.** Reown hands the tx to the user's wallet. |
| Contract abstraction | Not worth it for 6 functions |
| Units | `Usdc` over ionspin `BigInteger` |

The app needs **no keccak at runtime** — selectors are compile-time constants, and no screen has an
address-input field, so there is no EIP-55 checksumming. Keccak appears once, in
`SelectorsTest`, which re-derives the table so it cannot drift from the contracts.

Reads come from the Nest API, which already does chain reading server-side. Direct RPC is used for
`allowance()` before an approve, and receipt polling as a fallback.

## Known gaps

- **Reown AppKit is not wired, so nothing can be signed.** Every read-only screen runs against the
  live API on both platforms; borrow, lend, repay and withdraw reach the wallet layer and stop
  with `WalletError.NotConfigured`, which the transaction sheet phrases for the user rather than
  leaking a developer message. Enabling it takes three steps, none of which can be done from this
  repo alone:

  1. Create a project at [Reown Cloud](https://cloud.reown.com) and copy the project id.
  2. Android — add `WALLETCONNECT_PROJECT_ID=<id>` to `local.properties`. `ReownWalletConnector`
     is already written; with an id present `WalletConnectorFactory` returns it instead of the
     pending stub.
  3. iOS — set `REOWN_PROJECT_ID` in `iosApp/Configuration/Config.xcconfig` (it is already
     surfaced through `Info.plist`), then add the `reown-swift` package in Xcode and replace the
     `notWired` calls in `ReownWalletBridge.swift`. That file's header carries the call-by-call
     mapping.
- **Geist fonts are not bundled.** `TcTypography` falls back to system sans/monospace. Drop
  `Geist-*.ttf` and `GeistMono-*.ttf` (SIL OFL) into
  `core/design/src/commonMain/composeResources/font/` and point `uiFamily`/`monoFamily` at them.
- **Contract addresses are placeholders.** `PlaceholderContracts` uses the zero address so an
  accidental early write fails visibly rather than sending funds somewhere unintended. Real USDC on
  Base Sepolia is already set.
- **The raw-WS gateway does not exist yet on the API side.** `ProtocolSocket` expects
  `{"event":..., "data":...}` frames; the ~40-line Nest gateway is still to be added.
- **No dark artboards.** `TcDarkColors` is derived from the web app's `.dark` block and wants a
  design review before launch.

## Toolchain notes

Only JDK 25 is installed system-wide. Gradle runs on it and `jvmToolchain(17)` pins compilation via
the foojay resolver, so command-line builds are fine. In Android Studio, prefer the bundled jbr-21
as above.

### Running without the API

`DATA_SOURCE=SAMPLE` in `local.properties` (or `Configuration/Config.xcconfig` on iOS) runs the
whole app off the bundled fixtures — no Nest, no Docker, no seeded database. Useful for demos,
screenshots and reviewing a UI change. `API` is the default.

### Emulator sizing

Give the AVD **at least 4 cores and 4 GB of RAM**. Android Studio's default phone image ships with
one core and 2 GB, and Compose on a single core drops frames badly enough that the system throws
"System UI isn't responding" mid-scroll — which reads exactly like an app hang and is not one. The
values live in `~/.android/avd/<name>.avd/config.ini`:

```
hw.cpu.ncore=4
hw.ramSize=4096
vm.heapSize=576
```

Cold start on the under-sized default took ~49s and intermittently ANR'd; at the sizes above it is
a few seconds.
