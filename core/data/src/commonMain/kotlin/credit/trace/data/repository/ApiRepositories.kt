@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.AnalyticsService
import credit.trace.data.CreditService
import credit.trace.data.LiquidationService
import credit.trace.data.PoolConfigDto
import credit.trace.data.PoolService
import credit.trace.data.PositionsService
import credit.trace.data.RefetchIntervals
import credit.trace.data.ScoreService
import credit.trace.data.VaultService
import credit.trace.data.YieldService
import credit.trace.data.pendingEndpoint
import credit.trace.data.poll
import credit.trace.domain.model.*
import credit.trace.domain.repository.*
import credit.trace.domain.sample.SampleData
import kotlinx.coroutines.async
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

class ApiPoolRepository(
    private val analytics: AnalyticsService,
    private val pool: PoolService,
    private val config: PoolConfigCache,
) : PoolRepository {

    override fun stats(): Flow<PoolStats> = poll(RefetchIntervals.FAST) {
        coroutineScope {
            val protocol = async { analytics.protocol() }
            val distribution = async { runCatching { analytics.scoreDistribution() }.getOrDefault(emptyList()) }
            protocol.await().toDomain(config.get(), distribution.await(), lastBlock = null)
        }
    }

    override fun atRisk(): Flow<List<AtRiskPosition>> = poll(RefetchIntervals.FAST) {
        pendingEndpoint("/positions/at-risk", SampleData.atRisk)
    }

    override fun liveActivity(): Flow<List<ActivityItem>> = poll(RefetchIntervals.FAST) {
        pool.borrows(limit = 20).map { it.toActivity() }
    }

    override fun volume(days: Int): Flow<List<Pair<Float, Float>>> = poll(RefetchIntervals.SLOW) {
        analytics.volume(days).normalised()
    }

    override fun depth(): Flow<MarketDepth> = poll(RefetchIntervals.SLOW) {
        val distribution = runCatching { analytics.scoreDistribution() }.getOrDefault(emptyList())
        val peak = distribution.maxOfOrNull { it.count }?.toFloat()?.takeIf { it > 0f } ?: 1f
        MarketDepth(
            distribution = distribution.map { it.count / peak },
            // /analytics has no supplied-vs-borrowed time series.
            supplied = pendingEndpoint("/analytics/depth", SampleData.marketDepth.supplied),
            borrowed = SampleData.marketDepth.borrowed,
        )
    }
}

class ApiLoanRepository(
    private val positions: PositionsService,
    private val credit: CreditService,
    private val config: PoolConfigCache,
) : LoanRepository {

    override fun activeLoans(wallet: Address): Flow<List<Loan>> = poll(RefetchIntervals.FAST) {
        positions.forWallet(wallet.value).activeLoans.map { it.toDomain() }
    }

    override fun loanHistory(wallet: Address): Flow<List<Loan>> = poll(RefetchIntervals.SLOW) {
        positions.forWallet(wallet.value).let { it.activeLoans + it.historicalLoans }.map { it.toDomain() }
    }

    override fun loan(id: String): Flow<Loan?> = poll(RefetchIntervals.FAST) {
        positions.loan(id.removePrefix("#")).toDomain()
    }

    override fun creditLine(wallet: Address): Flow<CreditLine> = poll(RefetchIntervals.FAST) {
        credit.line(wallet.value).toDomain(config.get())
    }

    override fun rateLimit(wallet: Address): Flow<RateLimit> = poll(RefetchIntervals.FAST) {
        credit.rateLimit(wallet.value).toDomain()
    }
}

class ApiReputationRepository(
    private val score: ScoreService,
    private val positions: PositionsService,
    private val config: PoolConfigCache,
) : ReputationRepository {

    override fun reputation(wallet: Address): Flow<Reputation> = poll(RefetchIntervals.SLOW) {
        coroutineScope {
            val current = async { score.score(wallet.value) }
            val history = async { runCatching { score.history(wallet.value, limit = 90) }.getOrDefault(emptyList()) }
            val events = async { runCatching { score.events(wallet.value, limit = 100) }.getOrDefault(emptyList()) }
            val loans = async { runCatching { positions.forWallet(wallet.value) }.getOrNull() }

            val dto = current.await()
            val past = history.await().sortedBy { it.recordedAt }
            val cfg = config.get()
            val positionsDto = loans.await()

            Reputation(
                wallet = wallet,
                score = dto.score,
                tier = dto.tier.toDomain(),
                change30d = dto.score - (past.firstOrNull()?.score ?: dto.score),
                peakScore = (past.maxOfOrNull { it.score } ?: dto.score).coerceAtLeast(dto.score),
                signalCount = events.await().size,
                baseScore = dto.score - events.await().sumOf { it.score - it.previousScore },
                signals = events.await().toSignals(),
                sbt = SbtToken(
                    // The score endpoint reports possession and freeze state, not token id or mint date.
                    tokenId = if (dto.hasSbt) "—" else "none",
                    mintedLabel = "—",
                    stake = Usdc.ofUnits((cfg?.sbtStakeUsdc ?: 0).toString()),
                    frozen = dto.isFrozen,
                    unlockDelayDays = cfg?.sbtUnlockDays ?: 30,
                ),
                history = CreditHistory(
                    loansTotal = (positionsDto?.activeLoans?.size ?: 0) + (positionsDto?.historicalLoans?.size ?: 0),
                    repaidOnTime = positionsDto?.historicalLoans?.count {
                        it.stateLabel == credit.trace.data.LoanStateDto.Repaid
                    } ?: 0,
                    defaults = positionsDto?.historicalLoans?.count {
                        it.stateLabel == credit.trace.data.LoanStateDto.Defaulted ||
                            it.stateLabel == credit.trace.data.LoanStateDto.WrittenOff
                    } ?: 0,
                    activeLoans = positionsDto?.activeLoans?.size ?: 0,
                    lastActivityLabel = past.lastOrNull()?.recordedAt?.parseIso()
                        ?.let { agoLabel(kotlin.time.Clock.System.now() - it) } ?: "—",
                ),
            )
        }
    }

    override fun scoreHistory(wallet: Address, days: Int): Flow<List<SeriesPoint>> =
        poll(RefetchIntervals.SLOW) { score.history(wallet.value, limit = days).toSeries() }

    override fun scoreEvents(wallet: Address): Flow<List<ScoreEvent>> =
        poll(RefetchIntervals.SLOW) { score.events(wallet.value).map { it.toScoreEvent() } }

    override fun attestations(wallet: Address): Flow<List<Attestation>> = poll(RefetchIntervals.SLOW) {
        pendingEndpoint("/attestation/$wallet", SampleData.attestations)
    }

    override fun decaySchedule(wallet: Address): Flow<List<DecayEntry>> = poll(RefetchIntervals.SLOW) {
        pendingEndpoint("/score/$wallet/decay", SampleData.decaySchedule)
    }
}

class ApiLendingRepository(
    private val vault: VaultService,
    private val yields: YieldService,
) : LendingRepository {

    override fun position(wallet: Address): Flow<LpPosition> = poll(RefetchIntervals.FAST) {
        coroutineScope {
            val shares = async { vault.shares(wallet.value) }
            val pending = async { yields.pending(wallet.value) }
            val stats = async { runCatching { vault.stats() }.getOrNull() }

            val s = shares.await()
            val p = pending.await()
            val totalShares = stats.await()?.totalShares?.toDoubleOrNull()
            val mine = s.shares.toDoubleOrNull() ?: 0.0

            LpPosition(
                value = Usdc.ofRaw(s.usdcValue),
                shares = s.shares,
                poolSharePercent = if (totalShares == null || totalShares == 0.0) 0.0
                else ((mine / totalShares) * 10_000).toInt() / 100.0,
                netApyBps = p.netApyBps,
                dailyYield = Usdc.ofRaw(p.estimatedDailyUsdc),
                annualYield = Usdc.ofRaw(p.estimatedAnnualUsdc),
                pendingYield = Usdc.ofRaw(p.estimatedDailyUsdc),
                deposited = Usdc.ofRaw(s.usdcValue),
            )
        }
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
            val s = stats.await()
            val a = apy.await()
            VaultTerms(
                sharePrice = "$" + s.sharePrice,
                grossApyBps = a.grossApyBps,
                reserveFactorBps = a.reserveFactorBps,
                netApyBps = a.netLpApyBps,
                reserveFund = Usdc.ofRaw(s.reserveBalance),
            )
        }
    }
}

/** Net position is derived: LP value minus outstanding debt. There is no portfolio endpoint. */
class ApiPortfolioRepository(
    private val vault: VaultService,
    private val positions: PositionsService,
    private val pool: PoolService,
) : PortfolioRepository {

    override fun netPosition(wallet: Address): Flow<NetPosition> = poll(RefetchIntervals.FAST) {
        coroutineScope {
            val shares = async { runCatching { vault.shares(wallet.value) }.getOrNull() }
            val borrower = async { runCatching { positions.forWallet(wallet.value) }.getOrNull() }

            val lp = shares.await()?.usdcValue?.let { Usdc.ofRaw(it) } ?: Usdc.ZERO
            val debt = borrower.await()?.activeLoans
                ?.fold(Usdc.ZERO) { acc, l -> acc + Usdc.ofRaw(l.principal) + Usdc.ofRaw(l.accruedInterest) }
                ?: Usdc.ZERO

            NetPosition(net = lp - debt, lpValue = lp, debt = debt, yieldEarned = Usdc.ZERO)
        }
    }

    override fun netPositionSeries(days: Int): Flow<Triple<List<Float>, List<Float>, List<Float>>> =
        poll(RefetchIntervals.SLOW) {
            pendingEndpoint(
                "/positions/$days-day-series",
                Triple(SampleData.netSeries, SampleData.lpSeries, SampleData.debtSeries),
            )
        }

    override fun recentActivity(wallet: Address): Flow<List<ActivityItem>> = poll(RefetchIntervals.FAST) {
        pool.borrows(limit = 50)
            .filter { it.borrower.equals(wallet.value, ignoreCase = true) }
            .map { it.toActivity() }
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
 * Wallet address, set by the wallet connector once it lands. Null means disconnected.
 * [initial] seeds an address so live-API screens can be exercised before the wallet SDK is wired.
 */
class WalletSessionRepository(initial: Address? = null) : SessionRepository {
    private val wallet = MutableStateFlow(initial)
    override fun currentWallet(): Flow<Address?> = wallet.asStateFlow()

    fun connect(address: Address) { wallet.value = address }
    fun disconnect() { wallet.value = null }
}

/** Borrow and repay volumes scaled against the largest day, which is what the bars are relative to. */
private fun List<credit.trace.data.DailyVolumeDto>.normalised(): List<Pair<Float, Float>> {
    val peak = flatMap { listOf(it.borrowVolume, it.repayVolume) }
        .mapNotNull { it.toDoubleOrNull() }
        .maxOrNull()?.takeIf { it > 0.0 } ?: return map { 0f to 0f }
    return map {
        ((it.borrowVolume.toDoubleOrNull() ?: 0.0) / peak).toFloat() to
            ((it.repayVolume.toDoubleOrNull() ?: 0.0) / peak).toFloat()
    }
}
