package credit.trace.di

import credit.trace.chain.Address
import credit.trace.chain.ChainEnv
import credit.trace.chain.ContractAddresses
import credit.trace.chain.JsonRpcClient
import credit.trace.chain.TxBuilder
import credit.trace.data.AnalyticsService
import credit.trace.data.ApiClient
import credit.trace.data.ApiConfig
import credit.trace.data.AttestationService
import credit.trace.data.ConnectionMonitor
import credit.trace.data.CreditService
import credit.trace.data.LiquidationService
import credit.trace.data.PoolService
import credit.trace.data.PortfolioService
import credit.trace.data.PositionsService
import credit.trace.data.PriceService
import credit.trace.data.ProtocolSocket
import credit.trace.data.ScoreService
import credit.trace.data.VaultService
import credit.trace.data.YieldService
import credit.trace.data.createHttpClient
import credit.trace.data.repository.ApiLendingRepository
import credit.trace.data.repository.ApiLiquidationRepository
import credit.trace.data.repository.ApiLoanRepository
import credit.trace.data.repository.ApiPoolRepository
import credit.trace.data.repository.ApiPortfolioRepository
import credit.trace.data.repository.ApiReputationRepository
import credit.trace.data.repository.FakeLendingRepository
import credit.trace.data.repository.FakeLiquidationRepository
import credit.trace.data.repository.FakeLoanRepository
import credit.trace.data.repository.FakePoolRepository
import credit.trace.data.repository.FakePortfolioRepository
import credit.trace.data.repository.FakeReputationRepository
import credit.trace.data.repository.FakeSessionRepository
import credit.trace.data.repository.FakeWalletController
import credit.trace.data.repository.PoolConfigCache
import credit.trace.data.repository.PortfolioCache
import credit.trace.data.repository.SettingsStore
import credit.trace.data.repository.WalletSessionRepository
import credit.trace.domain.repository.LendingRepository
import credit.trace.domain.repository.LiquidationRepository
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.domain.repository.PortfolioRepository
import credit.trace.domain.repository.ReputationRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.domain.repository.SettingsRepository
import credit.trace.domain.repository.WalletController
import credit.trace.domain.usecase.BuildReputation
import credit.trace.domain.usecase.FoldSignals
import credit.trace.domain.usecase.ValidateBorrowAmount
import credit.trace.feature.borrow.BorrowViewModel
import credit.trace.feature.history.HistoryViewModel
import credit.trace.feature.home.HomeViewModel
import credit.trace.feature.lend.LendViewModel
import credit.trace.feature.liquidations.LiquidationsViewModel
import credit.trace.feature.loandetail.LoanDetailViewModel
import credit.trace.feature.markets.MarketsViewModel
import credit.trace.feature.onboarding.OnboardingViewModel
import credit.trace.feature.portfolio.PortfolioViewModel
import credit.trace.feature.reputation.ReputationViewModel
import credit.trace.feature.scorelog.ScoreHistoryViewModel
import credit.trace.feature.settings.ThemeViewModel
import credit.trace.feature.tx.TxViewModel
import credit.trace.nav.NavigationViewModel
import credit.trace.wallet.WalletConfig
import credit.trace.wallet.WalletConnectorFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.binds
import org.koin.dsl.module

/**
 * Koin graph. `platformModule()` supplies the pieces that need a Context on Android or the Swift
 * bridge on iOS — currently just the wallet factory.
 */
expect fun platformModule(): Module

/** Where the screens get their data. */
enum class DataSource { SAMPLE, API }

fun appModules(
    config: ApiConfig,
    env: ChainEnv,
    dataSource: DataSource = DataSource.SAMPLE,
    /** Reown Cloud project id. Without it the wallet cannot connect. */
    walletProjectId: String = "",
    /** Seeds a wallet in API mode so wallet-scoped screens work before the wallet SDK lands. */
    devWallet: Address? = null,
) = listOf(
    module {
        single { config }
        single { env }
        single { ContractAddresses.of(env) }

        single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        single { WalletConfig(projectId = walletProjectId, chainId = env.chainId) }
        single { get<WalletConnectorFactory>().create(get()) }
        single { createHttpClient(get()) }
        single { ApiClient(get(), get()) }
        single { ConnectionMonitor() }

        // REST — one per Nest controller
        single { ScoreService(get()) }
        single { CreditService(get()) }
        single { PositionsService(get()) }
        single { VaultService(get()) }
        single { YieldService(get()) }
        single { PoolService(get()) }
        single { AnalyticsService(get()) }
        single { LiquidationService(get()) }
        single { PriceService(get()) }
        single { PortfolioService(get()) }
        single { AttestationService(get()) }

        // Real-time
        single { ProtocolSocket(get(), get(), get()) }
        single { credit.trace.AppLifecycle(get(), get(), get()) }

        // Chain — RPC is used only for the pre-approve allowance check
        single { JsonRpcClient(get(), env.rpcUrl) }
        single { TxBuilder(get(), get()) }

        // Preferences persist regardless of where screen data comes from.
        single { SettingsStore(get()) } bind SettingsRepository::class
    },
    useCaseModule,
    repositoryModule(dataSource, devWallet),
    viewModelModule,
    platformModule(),
)

/** Business rules that are not tied to a screen or a transport. */
val useCaseModule = module {
    single { ValidateBorrowAmount() }
    single { FoldSignals() }
    single { BuildReputation() }
}

/**
 * Repository bindings — the one place that decides where data comes from.
 *
 * Always `bind<Interface>()`, never the concrete class, so no ViewModel can depend on an
 * implementation. Switching [DataSource] is the only change needed to go live.
 */
fun repositoryModule(source: DataSource, devWallet: Address? = null) = module {
    when (source) {
        DataSource.SAMPLE -> {
            single { FakePoolRepository() } bind PoolRepository::class
            single { FakeLoanRepository() } bind LoanRepository::class
            single { FakeReputationRepository() } bind ReputationRepository::class
            single { FakeLendingRepository() } bind LendingRepository::class
            single { FakePortfolioRepository() } bind PortfolioRepository::class
            single { FakeLiquidationRepository() } bind LiquidationRepository::class
            single { FakeSessionRepository() } bind SessionRepository::class
            single { FakeWalletController() } bind WalletController::class
        }

        DataSource.API -> {
            single { PoolConfigCache(get()) }
            single { PortfolioCache(get()) }
            single { ApiPoolRepository(get(), get(), get(), get(), get()) } bind PoolRepository::class
            single { ApiLoanRepository(get(), get(), get(), get(), get(), get()) } bind LoanRepository::class
            single { ApiReputationRepository(get(), get(), get(), get(), get(), get(), get()) } bind
                ReputationRepository::class
            single { ApiLendingRepository(get(), get(), get(), get()) } bind LendingRepository::class
            single { ApiPortfolioRepository(get(), get(), get()) } bind PortfolioRepository::class
            single { ApiLiquidationRepository(get(), get()) } bind LiquidationRepository::class
            // One instance behind two interfaces: reading the address and changing it.
            // `binds`, not two `single { get<...>() }` definitions — those resolve into
            // themselves and blow the stack.
            single { WalletSessionRepository(get(), get(), devWallet) } binds
                arrayOf(SessionRepository::class, WalletController::class)
        }
    }
}

/**
 * ViewModels.
 *
 * `viewModelOf` resolves constructor parameters by type, so adding a repository to a ViewModel
 * needs no change here. [LoanDetailViewModel] is the exception: its loan id comes from navigation
 * rather than the graph, so it is passed as a parameter at the call site.
 */
val viewModelModule = module {
    viewModelOf(::NavigationViewModel)
    viewModelOf(::ThemeViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModel { TxViewModel(get(), get(), get()) }
    viewModelOf(::BorrowViewModel)
    viewModelOf(::LendViewModel)
    viewModelOf(::ReputationViewModel)
    viewModelOf(::PortfolioViewModel)
    viewModelOf(::MarketsViewModel)
    viewModelOf(::HistoryViewModel)
    viewModelOf(::LiquidationsViewModel)
    viewModelOf(::ScoreHistoryViewModel)
    viewModel { (loanId: String) -> LoanDetailViewModel(loanId, get(), get(), get()) }
}
