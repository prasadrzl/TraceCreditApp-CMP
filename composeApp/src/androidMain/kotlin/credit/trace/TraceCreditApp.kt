package credit.trace

import android.app.Application
import credit.trace.chain.ChainEnv
import credit.trace.data.ApiConfig
import credit.trace.di.PlaceholderContracts
import credit.trace.di.appModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TraceCreditApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TraceCreditApp)
            // 10.0.2.2 is the emulator's route to the host machine running the Nest API.
            modules(appModules(ApiConfig.localDev("10.0.2.2"), ChainEnv.BASE_SEPOLIA, PlaceholderContracts))
        }
    }
}
