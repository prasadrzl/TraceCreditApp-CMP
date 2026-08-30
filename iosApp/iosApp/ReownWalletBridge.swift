import Foundation
import TraceCreditKit

/// The one piece of real Swift logic in the app.
///
/// Kotlin's `WalletBridge` interface surfaces here as a Swift protocol. Every method is
/// callback-based on purpose — Swift cannot see Kotlin `suspend` functions, so
/// `IosWalletConnector` wraps these callbacks back into suspending Kotlin on the other side.
///
/// This is a stub, deliberately mirroring Android's `PendingWalletConnector`: it fails loudly
/// rather than pretending to succeed, so read-only screens work today and write paths surface a
/// clear message instead of silently doing nothing. Reown wiring lands in Phase 5.
///
/// ## Wiring Reown (Phase 5)
///
/// 1. Add the package in Xcode: *File → Add Package Dependencies* →
///    `https://github.com/reown-com/reown-swift` → add the `ReownAppKit` product.
/// 2. Put your Reown Cloud project id in `Configuration/Config.xcconfig`.
/// 3. Replace each `notWired` call below with the AppKit equivalent, keeping the callback shape.
///
/// The app never holds a private key. Only the WalletConnect session topic is persisted,
/// and it belongs in the Keychain — never `UserDefaults`.
final class ReownWalletBridge: NSObject, WalletBridge {

    static let shared = ReownWalletBridge()

    private override init() { super.init() }

    /// Set once a session exists, so `handleDeepLink` can resume the right pending request.
    private var pendingTransactionResult: ((String?, String?) -> Void)?
    private var pendingConnectResult: ((BridgeSession?, String?) -> Void)?

    // MARK: - WalletBridge

    func connect(onResult: @escaping (BridgeSession?, String?) -> Void) {
        // Phase 5:
        //   AppKit.instance.connect { session in
        //       onResult(BridgeSession(address: session.accounts.first?.address ?? "",
        //                              chainId: Int64(session.chainId),
        //                              walletName: session.peer.name,
        //                              topic: session.topic), nil)
        //   } onError: { onResult(nil, $0.localizedDescription) }
        pendingConnectResult = onResult
        onResult(nil, notWired("connect"))
        pendingConnectResult = nil
    }

    func sendTransaction(
        from: String,
        to: String,
        data: String,
        value: String,
        chainId: Int64,
        onResult: @escaping (String?, String?) -> Void
    ) {
        // Phase 5: build an eth_sendTransaction request and open the wallet.
        // The user leaves the app here, so `pendingTransactionResult` must survive until
        // `handleDeepLink` fires — and the app may be terminated in between.
        pendingTransactionResult = onResult
        onResult(nil, notWired("sendTransaction"))
        pendingTransactionResult = nil
    }

    func switchChain(chainId: Int64, onResult: @escaping (Bool, String?) -> Void) {
        onResult(false, notWired("switchChain"))
    }

    func disconnect() {
        pendingConnectResult = nil
        pendingTransactionResult = nil
    }

    // MARK: - Deep link return

    /// Called from `iOSApp.onOpenURL` when the wallet hands control back.
    func handleDeepLink(_ url: URL) {
        guard url.scheme == "tracecredit" else { return }
        // Phase 5: AppKit.instance.handleDeeplink(url) — it resolves the pending request and
        // invokes whichever callback is stored above.
    }

    private func notWired(_ operation: String) -> String {
        "WalletBridge.\(operation) is not wired yet — Reown AppKit lands in Phase 5. "
            + "Read-only screens work without it."
    }
}
