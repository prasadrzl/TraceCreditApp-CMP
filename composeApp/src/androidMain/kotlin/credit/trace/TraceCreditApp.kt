package credit.trace

import android.app.Application
import credit.trace.BuildConfig
import credit.trace.chain.Address
import credit.trace.chain.ChainEnv
import credit.trace.data.ApiConfig
import credit.trace.di.DataSource
import credit.trace.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TraceCreditApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TraceCreditApp)
            modules(
                appModules(
                    config = ApiConfig.localDev(BuildConfig.API_HOST, BuildConfig.API_PORT),
                    env = ChainEnv.valueOf(BuildConfig.CHAIN),
                    dataSource = DataSource.valueOf(BuildConfig.DATA_SOURCE),
                    walletProjectId = BuildConfig.WALLETCONNECT_PROJECT_ID,
                    // Seeded until the wallet connector lands; wallet-scoped screens need an address.
                    devWallet = Address.parseOrNull(BuildConfig.DEV_WALLET),
                ),
            )
        }.koin.get<AppLifecycle>().start()
    }
}
