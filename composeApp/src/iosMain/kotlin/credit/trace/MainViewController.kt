package credit.trace

import androidx.compose.ui.window.ComposeUIViewController
import credit.trace.chain.ChainEnv
import credit.trace.data.ApiConfig
import credit.trace.di.IosBridges
import credit.trace.chain.Address
import credit.trace.di.DataSource
import credit.trace.di.OptimismSepoliaContracts
import credit.trace.di.appModules
import credit.trace.wallet.WalletBridge
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

/**
 * iOS entry point. Compose owns every pixel — there are no SwiftUI screens.
 *
 * Swift calls this and hands over the Reown bridge, which is the only piece of the app that
 * cannot be written in Kotlin.
 */
fun MainViewController(walletBridge: WalletBridge): UIViewController {
    IosBridges.wallet = walletBridge
    startKoinOnce()
    return ComposeUIViewController { App() }
}

/**
 * SwiftUI rebuilds `ContentView` on rotation, scene restoration, or any parent state change, and
 * `makeUIViewController` runs again each time. `startKoin` throws if the graph already exists, so
 * without this guard the app would crash on first rotation.
 *
 * A plain flag is enough: `MainViewController` is only ever called from SwiftUI on the main thread.
 */
private var koinStarted = false

private fun startKoinOnce() {
    if (koinStarted) return
    koinStarted = true
    startKoin {
        modules(
                appModules(
                    config = ApiConfig.localDev("127.0.0.1"),
                    env = ChainEnv.OPTIMISM_SEPOLIA,
                    contracts = OptimismSepoliaContracts,
                    dataSource = DataSource.API,
                    // Seeded until the wallet connector lands; wallet-scoped screens need an address.
                    walletProjectId = reownProjectId(),
                    devWallet = Address("0x0000000000000000000000000000001d931426bc"),
                ),
            )
    }.koin.get<AppLifecycle>().start()
}


/** REOWN_PROJECT_ID from Config.xcconfig, surfaced through Info.plist. */
private fun reownProjectId(): String =
    (platform.Foundation.NSBundle.mainBundle.objectForInfoDictionaryKey("REOWN_PROJECT_ID") as? String).orEmpty()
