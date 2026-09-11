@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.*
import credit.trace.domain.usecase.BuildReputation
import credit.trace.domain.usecase.FoldSignals
import credit.trace.domain.sample.SampleData
import co.touchlab.kermit.Logger
import credit.trace.wallet.WalletConnector
import credit.trace.wallet.WalletState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Caches /pool/config, which changes only on a governance action. */
class PoolConfigCache(private val pool: PoolService) {
    private var cached: PoolConfigDto? = null

    suspend fun get(): PoolConfigDto? {
        cached?.let { return it }
        return runCatching { pool.config() }.getOrNull()?.also { cached = it }
    }
}

/**
 * Caches /portfolio/:wallet for a few seconds.
 *
 * It is the only DB-backed source for credit, LP and loan data, so five screens want it at once;
 * without this each would issue its own request on every poll.
 */
class PortfolioCache(private val portfolio: PortfolioService) {
    private var wallet: String? = null
    private var value: PortfolioDto? = null
    private var fetchedAtMs: Long = 0

    suspend fun get(address: Address): PortfolioDto {
        val key = address.value.lowercase()
        val nowMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
        val cached = value
        if (cached != null && wallet == key && nowMs - fetchedAtMs < 5_000) return cached

        return portfolio.forWallet(key).also {
            wallet = key
            value = it
            fetchedAtMs = nowMs
        }
    }
}

class ApiPoolRepository(
    private val analytics: AnalyticsService,
    private val pool: PoolService,
    private val config: PoolConfigCache,
    private val socket: ProtocolSocket,
) : PoolRepository {

    override fun stats(): Flow<PoolStats> = pollOn(socket.poolChanged, RefetchIntervals.FAST) {
        coroutineScope {
            val protocol = async { analytics.protocol() }
            val distribution = async { runCatching { analytics.scoreDistribution() }.getOrNull() }
            protocol.await().toDomain(config.get(), distribution.await(), lastBlock = null)
        }
    }

    override fun atRisk(): Flow<List<AtRiskPosition>> = pollOn(socket.poolChanged, RefetchIntervals.FAST) {
        pool.atRisk().map { it.toDomain() }
    }

    override fun liveActivity(): Flow<List<ActivityItem>> = pollOn(socket.poolChanged, RefetchIntervals.FAST) {
        pool.borrows(limit = 20).map { it.toActivity() }
    }

    override fun volume(days: Int): Flow<List<VolumeBar>> = poll(RefetchIntervals.SLOW) {
        analytics.volume(days).toBars()
    }

    override fun tierTerms(): Flow<List<TierTerms>> = poll(RefetchIntervals.STATIC) {
        config.get()?.toTierTerms().orEmpty()
    }

    override fun depth(): Flow<MarketDepth> = poll(RefetchIntervals.SLOW) {
        val buckets = runCatching { analytics.scoreDistribution().buckets }.getOrDefault(emptyList())
        val peak = buckets.maxOfOrNull { it.count }?.toFloat()?.takeIf { it > 0f } ?: 1f
        MarketDepth(
            distribution = buckets.map { it.count / peak },
            supplied = pendingEndpoint("/analytics/depth", SampleData.marketDepth.supplied),
            borrowed = SampleData.marketDepth.borrowed,
        )
    }
}

class ApiLoanRepository(
    private val positions: PositionsService,
    private val portfolio: PortfolioCache,
    private val score: ScoreService,
    private val config: PoolConfigCache,
    private val socket: ProtocolSocket,
) : LoanRepository {

    override fun activeLoans(wallet: Address): Flow<List<Loan>> = pollOn(socket.walletChanged, RefetchIntervals.FAST) {
        portfolio.get(wallet).activeLoans.map { it.toDomain() }
    }

    override fun loanHistory(wallet: Address): Flow<List<Loan>> = poll(RefetchIntervals.SLOW) {
        portfolio.get(wallet).let { it.activeLoans + it.historicalLoans }.map { it.toDomain() }
    }

    override fun loan(id: String): Flow<Loan?> = poll(RefetchIntervals.FAST) {
        positions.loan(id.removePrefix("#")).toDomain()
    }

    /** From /portfolio, not /credit: the chain-backed endpoint carries no tier or rate. */
    override fun creditLine(wallet: Address): Flow<CreditLine> = pollOn(socket.walletChanged, RefetchIntervals.FAST) {
        portfolio.get(wallet).toCreditLine(config.get())
    }

    override fun rateLimit(wallet: Address): Flow<RateLimit> = poll(RefetchIntervals.FAST) {
        score.profile(wallet.value).toRateLimit()
    }
}

class ApiReputationRepository(
    private val score: ScoreService,
    private val portfolio: PortfolioCache,
    private val attestation: AttestationService,
    private val config: PoolConfigCache,
    private val foldSignals: FoldSignals,
    private val buildReputation: BuildReputation,
) : ReputationRepository {

    override fun reputation(wallet: Address): Flow<Reputation> = poll(RefetchIntervals.SLOW) {
        coroutineScope {
            val summaryJob = async { portfolio.get(wallet) }
            val profileJob = async { runCatching { score.profile(wallet.value) }.getOrNull() }
            val eventsJob = async { runCatching { score.events(wallet.value, limit = 100) }.getOrDefault(emptyList()) }

            val summary = summaryJob.await()
            val profile = profileJob.await()
            val events = eventsJob.await()
            val cfg = config.get()
            val trend = summary.scoreTrend.sortedBy { it.date }

            buildReputation(
                wallet = wallet,
                score = summary.score,
                tier = summary.tier.toDomain(),
                trend = trend.map { it.score },
                signals = foldSignals(events.toSignalInputs()),
                deltas = events.map { it.delta },
                sbt = SbtToken(
                    tokenId = profile?.sbtTokenId?.let { "#$it" } ?: "—",
                    mintedLabel = if (summary.sbtMinted) "Minted" else "Not minted",
                    stake = Usdc.ofUnits((cfg?.sbtStakeUsdc ?: 0).toString()),
                    unlockDelayDays = cfg?.sbtUnlockDays ?: 30,
                ),
                history = CreditHistory(
                    loansTotal = summary.activeLoans.size + summary.historicalLoans.size,
                    repaidOnTime = summary.historicalLoans.count { it.status.toLoanState() == LoanState.REPAID },
                    defaults = summary.historicalLoans.count {
                        it.status.toLoanState().let { s -> s == LoanState.DEFAULTED || s == LoanState.LIQUIDATED }
                    },
                    activeLoans = summary.activeLoans.size,
                    lastActivityLabel = "—",
                ),
                lastActivityLabel = summary.recentEvents.firstOrNull()?.occurredAt?.parseIso()
                    ?.let { agoLabel(kotlin.time.Clock.System.now() - it) } ?: "—",
            )
        }
    }

    /** The portfolio trend is the DB-backed series; /score/:wallet/history is chain-backed and sparse. */
    override fun scoreHistory(wallet: Address, days: Int): Flow<List<SeriesPoint>> =
        poll(RefetchIntervals.SLOW) {
            val trend = portfolio.get(wallet).scoreTrend.trendToSeries()
            trend.ifEmpty { score.history(wallet.value, limit = days).toSeries() }.takeLast(days)
        }

    override fun scoreEvents(wallet: Address): Flow<List<ScoreEvent>> =
        poll(RefetchIntervals.SLOW) { score.events(wallet.value).map { it.toScoreEvent() } }

    override fun attestations(wallet: Address): Flow<List<Attestation>> = poll(RefetchIntervals.SLOW) {
        coroutineScope {
            val cfg = async { runCatching { attestation.config() }.getOrNull() }
            attestation.history(wallet.value).toDomain(cfg.await())
        }
    }

    override fun decaySchedule(wallet: Address): Flow<List<DecayEntry>> = poll(RefetchIntervals.SLOW) {
        pendingEndpoint("/score/$wallet/decay", SampleData.decaySchedule)
    }
}

class ApiLendingRepository(
    private val vault: VaultService,
    private val yields: YieldService,
    private val portfolio: PortfolioCache,
) : LendingRepository {

    /** From /portfolio: /vault/shares reads the chain and 404s while the contracts are empty. */
    override fun position(wallet: Address): Flow<LpPosition> = poll(RefetchIntervals.FAST) {
        portfolio.get(wallet).toLpPosition()
    }

    override fun yieldSeries(days: Int): Flow<List<Pair<Float, Float>>> = poll(RefetchIntervals.SLOW) {
        pendingEndpoint("/yield/history", SampleData.yieldSeries.takeLast(days))
    }

    override fun transactions(wallet: Address): Flow<List<LpTransaction>> = poll(RefetchIntervals.SLOW) {
        pendingEndpoint("/vault/transactions/$wallet", SampleData.lpTransactions)
    }

    override fun vaultTerms(): Flow<VaultTerms> = poll(RefetchIntervals.SLOW) {
        coroutineScope {
            val stats = async { vault.stats() }
            val apy = async { yields.apy() }
            stats.await().toVaultTerms(apy.await())
        }
    }
}

class ApiPortfolioRepository(
    private val portfolio: PortfolioCache,
) : PortfolioRepository {

    override fun netPosition(wallet: Address): Flow<NetPosition> = poll(RefetchIntervals.FAST) {
        val summary = portfolio.get(wallet)
        val lp = Usdc.ofUnits(summary.lpCurrentValue)
        val debt = summary.activeLoans.fold(Usdc.ZERO) { acc, l ->
            acc + Usdc.ofRaw(l.principal) + Usdc.ofRaw(l.accruedInterest)
        }
        NetPosition(
            net = lp - debt,
            lpValue = lp,
            debt = debt,
            yieldEarned = Usdc.ofUnits(summary.lpInterestEarned),
        )
    }

    override fun netPositionSeries(days: Int): Flow<Triple<List<Float>, List<Float>, List<Float>>> =
        poll(RefetchIntervals.SLOW) {
            pendingEndpoint(
                "/positions/$days-day-series",
                Triple(SampleData.netSeries, SampleData.lpSeries, SampleData.debtSeries),
            )
        }

    override fun recentActivity(wallet: Address): Flow<List<ActivityItem>> = poll(RefetchIntervals.FAST) {
        portfolio.get(wallet).recentEvents.map { it.toActivity() }
    }
}

class ApiLiquidationRepository(
    private val liquidations: LiquidationService,
) : LiquidationRepository {

    override fun stats(): Flow<LiquidationStats> =
        poll(RefetchIntervals.SLOW) { liquidations.stats().toDomain() }

    override fun recent(): Flow<List<Liquidation>> =
        poll(RefetchIntervals.SLOW) { liquidations.recent().map { it.toDomain() } }
}

/**
 * The connected wallet, driven by [WalletConnector].
 *
 * [devWallet] seeds an address when the wallet SDK is not configured, so the live-API screens can
 * be exercised without a wallet handshake. Connecting for real overwrites it.
 */
class WalletSessionRepository(
    private val connector: WalletConnector,
    scope: CoroutineScope,
    devWallet: Address? = null,
) : SessionRepository, WalletController {

    private val wallet = MutableStateFlow(devWallet)
    private val _connecting = MutableStateFlow(false)

    init {
        scope.launch {
            connector.state.collect { state ->
                when (state) {
                    is WalletState.Connected -> wallet.value = state.session.address
                    is WalletState.Disconnected -> if (devWallet == null) wallet.value = null
                    else -> Unit
                }
                _connecting.value = state is WalletState.Connecting
            }
        }
    }

    override fun currentWallet(): Flow<Address?> = wallet.asStateFlow()
    override val connecting: Flow<Boolean> = _connecting.asStateFlow()

    override suspend fun connect(): Result<Address> {
        _connecting.value = true
        return connector.connect()
            .map { it.address }
            .onFailure { Logger.w(it) { "Wallet connect failed" } }
            .also { _connecting.value = false }
    }

    override suspend fun disconnect() {
        connector.disconnect()
        wallet.value = null
    }
}
