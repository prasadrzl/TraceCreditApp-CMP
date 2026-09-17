package credit.trace.di

import android.content.Context
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import credit.trace.wallet.WalletConnectorFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { WalletConnectorFactory(androidContext()) }
    single<Settings> {
        SharedPreferencesSettings(androidContext().getSharedPreferences("tracecredit", Context.MODE_PRIVATE))
    }
}
