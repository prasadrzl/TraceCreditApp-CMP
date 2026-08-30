import SwiftUI
import UIKit
import TraceCreditKit

/// Hosts the shared Compose UI.
///
/// `MainViewControllerKt` is the Objective-C name Kotlin generates for the top-level
/// `MainViewController(walletBridge:)` function in `composeApp/src/iosMain/.../MainViewController.kt`
/// — Kotlin appends `Kt` to the file name for top-level declarations.
struct ContentView: UIViewControllerRepresentable {

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(walletBridge: ReownWalletBridge.shared)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        // Compose manages its own state; nothing to push down from SwiftUI.
    }
}
