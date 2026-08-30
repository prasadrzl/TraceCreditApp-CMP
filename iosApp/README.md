# iosApp

The iOS host for the shared Compose UI. Compose owns every pixel — there are no SwiftUI screens
beyond `ContentView`, which is a one-line `UIViewControllerRepresentable` wrapper.

## ⚠️ Unverified

This project was written on a machine with **no Xcode installed** (Command Line Tools only), so
`iosApp.xcodeproj` has never been opened, and no Swift file here has ever been compiled. Every
other part of the repo was built and tested; this part was not.

If Xcode reports the project is damaged or a setting looks off, **regenerate rather than
hand-patching** — `project.yml` is the source of truth for the project's shape:

```bash
brew install xcodegen
cd iosApp && xcodegen generate
```

## Check this first when Xcode is installed

The riskiest guess in this folder is `ReownWalletBridge.swift`. Kotlin's `WalletBridge` interface
is exported to Objective-C and then surfaced to Swift, and the exact selector names are generated
by the compiler — they could not be confirmed here because generating them requires linking the
framework, which requires the iOS SDK, which ships only with Xcode.

Once the framework links, read the generated header and compare it against the Swift:

```bash
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
open composeApp/build/bin/iosSimulatorArm64/debugFramework/TraceCreditKit.framework/Headers/
```

Look for the `WalletBridge` protocol. The Swift these should map to is:

```swift
func connect(onResult: @escaping (BridgeSession?, String?) -> Void)
func sendTransaction(from: String, to: String, data: String, value: String,
                     chainId: Int64, onResult: @escaping (String?, String?) -> Void)
func switchChain(chainId: Int64, onResult: @escaping (Bool, String?) -> Void)
func disconnect()
```

If the compiler produced different labels, fix the Swift to match the header — do not rename the
Kotlin, since `IosWalletConnector` depends on those names. Xcode's autocomplete on a stub
conforming to `WalletBridge` will tell you the truth fastest.

## First run

1. Install Xcode, then point the toolchain at it:
   ```bash
   sudo xcode-select -s /Applications/Xcode.app
   ```
2. Open `iosApp/iosApp.xcodeproj`.
3. Pick an iPhone simulator and hit Run. Device builds additionally need `DEVELOPMENT_TEAM` set in
   `Configuration/Config.xcconfig`.

The first build is slow: the "Compile Kotlin Framework" phase runs
`./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`, which compiles and links the whole
Kotlin/Native framework. Later builds are incremental.

## How the Kotlin gets in

| Piece | Where |
|---|---|
| Framework name | `TraceCreditKit`, from `composeApp/build.gradle.kts` |
| Build phase | "Compile Kotlin Framework" → `:composeApp:embedAndSignAppleFrameworkForXcode` |
| Search path | `$(SRCROOT)/../composeApp/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)` |
| Link flag | `-framework TraceCreditKit` |
| Entry point | `MainViewControllerKt.MainViewController(walletBridge:)` |

`MainViewControllerKt` is the Objective-C name Kotlin generates for top-level declarations — it
appends `Kt` to the file name (`MainViewController.kt`).

## Files

| File | Purpose |
|---|---|
| `iOSApp.swift` | `@main` entry. Also routes `onOpenURL` to the wallet bridge. |
| `ContentView.swift` | Hosts `ComposeUIViewController`. |
| `ReownWalletBridge.swift` | Implements Kotlin's `WalletBridge` protocol. The only real Swift logic. |
| `Info.plist` | URL scheme for wallet return, plus `LSApplicationQueriesSchemes`. |
| `Configuration/Config.xcconfig` | Team id and Reown project id, kept out of `project.pbxproj`. |

## Two details that bite

**`.ignoresSafeArea(.all)` in `iOSApp.swift` is deliberate.** Compose applies its own insets via
`WindowInsets`, so letting SwiftUI apply them too gives every screen a doubled top inset — the tab
bar and status bar spacing look subtly wrong everywhere and it's hard to trace.

**`LSApplicationQueriesSchemes` is not optional.** iOS 9+ blocks `canOpenURL` for undeclared
schemes, so without that list Reown cannot detect installed wallets and the picker shows every
wallet as unavailable. The list is in `Info.plist`; add any wallet you want detected.

## Phase 5 — wiring Reown

`ReownWalletBridge` currently fails loudly on every write path, mirroring Android's
`PendingWalletConnector`. Read-only screens work without it.

1. *File → Add Package Dependencies* → `https://github.com/reown-com/reown-swift` → add
   `ReownAppKit`.
2. Put your project id from [dashboard.reown.com](https://dashboard.reown.com) into
   `Configuration/Config.xcconfig`.
3. Replace each `notWired` call with the AppKit equivalent, keeping the callback shapes — Kotlin's
   `IosWalletConnector` converts them back into suspending functions.

The app never holds a private key. Only the WalletConnect session topic is persisted, and it
belongs in the Keychain, never `UserDefaults`.

The `sendTransaction` path needs care: the user leaves the app to approve, so the pending callback
must survive backgrounding — and iOS may terminate the process while they're away. Persist enough
to resume, the same way the Onboarding pager persists its step index.
