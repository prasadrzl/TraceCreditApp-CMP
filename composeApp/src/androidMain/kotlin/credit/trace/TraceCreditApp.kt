package credit.trace

import android.app.Application
import credit.trace.chain.ChainEnv
import credit.trace.data.ApiConfig
import credit.trace.BuildConfig
import credit.trace.chain.Address
import credit.trace.di.DataSource
import credit.trace.di.OptimismSepoliaContracts
import credit.trace.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TraceCreditApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TraceCreditApp)
            // 10.0.2.2 is the emulator's route to the host machine running the Nest API.
            modules(
                appModules(
                    config = ApiConfig.localDev("10.0.2.2"),
                    env = ChainEnv.OPTIMISM_SEPOLIA,
                    contracts = OptimismSepoliaContracts,
                    dataSource = DataSource.API,
                    // Seeded until the wallet connector lands; wallet-scoped screens need an address.
                    walletProjectId = BuildConfig.WALLETCONNECT_PROJECT_ID,
                    devWallet = Address("0x0de0b61e8815791ce462b8182a10e83d569fc13c"),
                ),
            )
        }.koin.get<AppLifecycle>().start()
    }
}
