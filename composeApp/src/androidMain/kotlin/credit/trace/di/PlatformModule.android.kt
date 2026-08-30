package credit.trace.di

import credit.trace.wallet.WalletConnectorFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { WalletConnectorFactory(androidContext()) }
}
