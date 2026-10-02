package credit.trace

import androidx.compose.ui.window.ComposeUIViewController
import credit.trace.chain.Address
import credit.trace.chain.ChainEnv
import credit.trace.data.ApiConfig
import credit.trace.di.DataSource
import credit.trace.di.IosBridges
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
                config = ApiConfig.localDev(setting("API_HOST", "127.0.0.1"), setting("API_PORT", "3001").toInt()),
                env = ChainEnv.valueOf(setting("CHAIN", ChainEnv.OPTIMISM_SEPOLIA.name)),
                dataSource = dataSourceFromPlist(),
                walletProjectId = setting("REOWN_PROJECT_ID", ""),
                // Seeded until the wallet connector lands; wallet-scoped screens need an address.
                devWallet = Address.parseOrNull(setting("DEV_WALLET", "")),
            ),
        )
    }.koin.get<AppLifecycle>().start()
}

/**
 * A value from Config.xcconfig, surfaced through Info.plist — iOS's equivalent of BuildConfig.
 *
 * Falls back when the key is absent or blank, so an unfilled xcconfig still runs rather than
 * failing at launch with an empty host.
 */
private fun setting(key: String, default: String): String =
    (platform.Foundation.NSBundle.mainBundle.objectForInfoDictionaryKey(key) as? String)
        ?.takeIf { it.isNotBlank() } ?: default

/** DATA_SOURCE from Config.xcconfig, surfaced through Info.plist. Defaults to the live API. */
private fun dataSourceFromPlist(): DataSource {
    val raw = platform.Foundation.NSBundle.mainBundle
        .objectForInfoDictionaryKey("DATA_SOURCE") as? String
    return DataSource.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DataSource.API
}
