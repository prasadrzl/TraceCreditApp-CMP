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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Koin graph. `platformModule()` supplies the pieces that need a Context on Android or the Swift
 * bridge on iOS — currently just the wallet factory.
 */
expect fun platformModule(): Module

fun appModules(config: ApiConfig, env: ChainEnv, contracts: ContractAddresses) = listOf(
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
    platformModule(),
)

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
