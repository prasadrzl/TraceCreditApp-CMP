package credit.trace.di

import credit.trace.chain.Address
import credit.trace.chain.ChainEnv
import credit.trace.chain.ContractAddresses
import credit.trace.chain.JsonRpcClient
import credit.trace.chain.TxBuilder
import credit.trace.data.AnalyticsService
import credit.trace.data.ApiClient
import credit.trace.data.ApiConfig
import credit.trace.data.CreditService
import credit.trace.data.LiquidationService
import credit.trace.data.PoolService
import credit.trace.data.PositionsService
import credit.trace.data.PriceService
import credit.trace.data.ProtocolSocket
import credit.trace.data.ScoreService
import credit.trace.data.VaultService
import credit.trace.data.YieldService
import credit.trace.data.createHttpClient
import credit.trace.data.repository.FakeLendingRepository
import credit.trace.data.repository.FakeLiquidationRepository
import credit.trace.data.repository.FakeLoanRepository
import credit.trace.data.repository.FakePoolRepository
import credit.trace.data.repository.FakePortfolioRepository
import credit.trace.data.repository.FakeReputationRepository
import credit.trace.data.repository.ApiLendingRepository
import credit.trace.data.repository.ApiLiquidationRepository
import credit.trace.data.repository.ApiLoanRepository
import credit.trace.data.repository.ApiPoolRepository
import credit.trace.data.repository.ApiPortfolioRepository
import credit.trace.data.repository.ApiReputationRepository
import credit.trace.data.repository.FakeSessionRepository
import credit.trace.data.repository.PoolConfigCache
import credit.trace.data.repository.WalletSessionRepository
import credit.trace.domain.repository.LendingRepository
import credit.trace.domain.repository.LiquidationRepository
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.domain.repository.PortfolioRepository
import credit.trace.domain.repository.ReputationRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.borrow.BorrowViewModel
import credit.trace.feature.history.HistoryViewModel
import credit.trace.feature.home.HomeViewModel
import credit.trace.feature.lend.LendViewModel
import credit.trace.feature.liquidations.LiquidationsViewModel
import credit.trace.feature.loandetail.LoanDetailViewModel
import credit.trace.feature.markets.MarketsViewModel
import credit.trace.feature.portfolio.PortfolioViewModel
import credit.trace.feature.reputation.ReputationViewModel
import credit.trace.feature.scorelog.ScoreHistoryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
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
    contracts: ContractAddresses,
    dataSource: DataSource = DataSource.SAMPLE,
    /** Seeds a wallet in API mode so wallet-scoped screens work before the wallet SDK lands. */
    devWallet: Address? = null,
) = listOf(
    module {
        single { config }
        single { env }
        single { contracts }

        single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
        single { createHttpClient(get()) }
        single { ApiClient(get(), get()) }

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

        // Real-time
        single { ProtocolSocket(get(), get(), get()) }

        // Chain — RPC is used only for the pre-approve allowance check
        single { JsonRpcClient(get(), config.rpcUrl) }
        single { TxBuilder(get(), get()) }
    },
    repositoryModule(dataSource, devWallet),
    viewModelModule,
    platformModule(),
)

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
        }

        DataSource.API -> {
            single { PoolConfigCache(get()) }
            single { ApiPoolRepository(get(), get(), get()) } bind PoolRepository::class
            single { ApiLoanRepository(get(), get(), get()) } bind LoanRepository::class
            single { ApiReputationRepository(get(), get(), get()) } bind ReputationRepository::class
            single { ApiLendingRepository(get(), get()) } bind LendingRepository::class
            single { ApiPortfolioRepository(get(), get(), get()) } bind PortfolioRepository::class
            single { ApiLiquidationRepository(get()) } bind LiquidationRepository::class
            single { WalletSessionRepository(devWallet) } bind SessionRepository::class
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
    viewModelOf(::HomeViewModel)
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

/**
 * Base Sepolia placeholders.
 *
 * Real addresses land here once the contracts deploy — the same gap that currently keeps
 * `KEEPER_ENABLED=false` on the API side. The zero address makes an accidental early write fail
 * immediately and visibly rather than sending funds somewhere unintended.
 */
val PlaceholderContracts = ContractAddresses(
    lendingPool = Address.ZERO,
    usdc = Address("0x036cbd53842c5426634e7929541ec2318f3dcf7e"), // USDC on Base Sepolia
    reputationSbt = Address.ZERO,
    scoreEngine = Address.ZERO,
    creditLineManager = Address.ZERO,
    rateLimiter = Address.ZERO,
    liquidationManager = Address.ZERO,
    feeCollector = Address.ZERO,
    reserveModule = Address.ZERO,
)
