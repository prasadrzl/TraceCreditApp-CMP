package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.domain.model.*
import credit.trace.domain.repository.*
import credit.trace.domain.sample.SampleData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * In-memory implementations backed by [SampleData].
 *
 * These are what the app binds today, and they are the reason the UI can be finished before the
 * contracts deploy or the wallet SDK lands. Swapping in the Ktor-backed versions is a one-line
 * change in the DI module because every screen depends on the interface, never on this class.
 *
 * Deliberately *not* named `Mock` — they are a real implementation of the contract with a fixed
 * data source, and they will keep earning their place in tests long after the network ones exist.
 */
class FakePoolRepository : PoolRepository {
    override fun stats(): Flow<PoolStats> = flow { emit(SampleData.poolStats) }
    override fun atRisk(): Flow<List<AtRiskPosition>> = flow { emit(SampleData.atRisk) }
    override fun liveActivity(): Flow<List<ActivityItem>> = flow { emit(SampleData.liveActivity) }
    override fun volume(days: Int): Flow<List<VolumeBar>> = flow { emit(SampleData.volume.takeLast(days)) }
    override fun tierTerms(): Flow<List<TierTerms>> = flow { emit(SampleData.tierTerms) }
    override fun depth(): Flow<MarketDepth> = flow { emit(SampleData.marketDepth) }
}

class FakeLoanRepository : LoanRepository {
    override fun activeLoans(wallet: Address): Flow<List<Loan>> = flow { emit(SampleData.activeLoans) }
    override fun loanHistory(wallet: Address): Flow<List<Loan>> = flow { emit(SampleData.allLoans) }
    override fun loan(id: String): Flow<Loan?> =
        flow { emit(SampleData.allLoans.firstOrNull { it.id == id }) }
    override fun creditLine(wallet: Address): Flow<CreditLine> = flow { emit(SampleData.creditLine) }
    override fun rateLimit(wallet: Address): Flow<RateLimit> = flow { emit(SampleData.rateLimit) }
}

class FakeReputationRepository : ReputationRepository {
    override fun reputation(wallet: Address): Flow<Reputation> = flow { emit(SampleData.reputation) }
    override fun scoreHistory(wallet: Address, days: Int): Flow<List<SeriesPoint>> = flow {
        // The 90-day series is the superset; a shorter window is its tail, so the two cannot
        // disagree about where the score currently sits.
        emit(if (days > 30) SampleData.scoreHistory90d.takeLast(days) else SampleData.scoreHistory.takeLast(days))
    }
    override fun scoreEvents(wallet: Address): Flow<List<ScoreEvent>> = flow { emit(SampleData.scoreEvents) }
    override fun attestations(wallet: Address): Flow<List<Attestation>> = flow { emit(SampleData.attestations) }
    override fun decaySchedule(wallet: Address): Flow<List<DecayEntry>> = flow { emit(SampleData.decaySchedule) }
}

class FakeLendingRepository : LendingRepository {
    override fun position(wallet: Address): Flow<LpPosition> = flow { emit(SampleData.lpPosition) }
    override fun yieldSeries(days: Int): Flow<List<Pair<Float, Float>>> =
        flow { emit(SampleData.yieldSeries.takeLast(days)) }
    override fun transactions(wallet: Address): Flow<List<LpTransaction>> =
        flow { emit(SampleData.lpTransactions) }
    override fun vaultTerms(): Flow<VaultTerms> = flow { emit(SampleData.vaultTerms) }
}

class FakeLiquidationRepository : LiquidationRepository {
    override fun stats(): Flow<LiquidationStats> = flow { emit(SampleData.liquidationStats) }
    override fun recent(): Flow<List<Liquidation>> = flow { emit(SampleData.liquidations) }
}

class FakePortfolioRepository : PortfolioRepository {
    override fun netPosition(wallet: Address): Flow<NetPosition> = flow { emit(SampleData.netPosition) }
    override fun netPositionSeries(days: Int): Flow<Triple<List<Float>, List<Float>, List<Float>>> =
        flow { emit(Triple(SampleData.netSeries, SampleData.lpSeries, SampleData.debtSeries)) }
    override fun recentActivity(wallet: Address): Flow<List<ActivityItem>> =
        flow { emit(SampleData.portfolioActivity) }
}

/**
 * Session, currently always connected as the sample wallet.
 *
 * Held as a `MutableStateFlow` rather than a constant so the wallet-disconnected states can be
 * exercised by setting it to null — the screens that branch on it are already written.
 */
class FakeSessionRepository : SessionRepository {
    private val wallet = MutableStateFlow<Address?>(SampleData.wallet)
    override fun currentWallet(): Flow<Address?> = wallet.asStateFlow()
    fun disconnect() { wallet.value = null }
    fun connect(address: Address) { wallet.value = address }
}

/** Connects instantly as the sample wallet, so the onboarding flow is walkable without a wallet. */
class FakeWalletController : WalletController {
    override val connecting: Flow<Boolean> = MutableStateFlow(false)
    override suspend fun connect(): Result<Address> = Result.success(SampleData.wallet)
    override suspend fun disconnect() = Unit
}
