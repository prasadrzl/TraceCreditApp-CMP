package credit.trace.di

import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.Settings
import credit.trace.wallet.WalletBridge
import credit.trace.wallet.WalletConnectorFactory
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

/**
 * Holds the Swift-supplied bridge so the Koin graph can be built before `iosApp` hands it over.
 * `MainViewController` sets this at construction time.
 */
object IosBridges {
    var wallet: WalletBridge? = null
}

actual fun platformModule(): Module = module {
    single {
        val bridge = IosBridges.wallet
            ?: error("WalletBridge was not supplied — call MainViewController(walletBridge:) from Swift.")
        WalletConnectorFactory(bridge)
    }
    single<Settings> { NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults) }
}
