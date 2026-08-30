import SwiftUI

/// iOS entry point.
///
/// Compose owns every pixel — there are no SwiftUI screens beyond this host. The only reason
/// Swift exists in this project at all is `ReownWalletBridge`, because `reown-swift` has no
/// Kotlin binding.
@main
struct iOSApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
                // Compose applies its own safe-area insets via WindowInsets, so SwiftUI must
                // not apply them a second time or every screen gains a doubled top inset.
                .ignoresSafeArea(.all)
                .preferredColorScheme(nil) // follow the system; TcTheme reads it
                .onOpenURL { url in
                    // Return path from the wallet app after the user approves a signature.
                    // Matches CFBundleURLSchemes in Info.plist and WalletConfig.redirectScheme.
                    ReownWalletBridge.shared.handleDeepLink(url)
                }
        }
    }
}
