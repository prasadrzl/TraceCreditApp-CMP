package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.data.*
import credit.trace.domain.usecase.BuildReputation
import credit.trace.domain.usecase.FoldSignals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Contract check: runs every repository against a Nest API on localhost:3001.
 *
 * Opt in with `TRACECREDIT_LIVE_API=1 ./gradlew :core:data:testDebugUnitTest`. Without it these
 * return before opening a socket, so a machine with no API neither fails nor hangs.
 */
class LiveApiTest {

    private val config = ApiConfig(
        baseUrl = "http://127.0.0.1:3001/api/v1",
        wsUrl = "ws://127.0.0.1:3001/ws",
    )
    private val api = ApiClient(createHttpClient(config), config)
    private val socket = ProtocolSocket(createHttpClient(config), config, CoroutineScope(Job()))
    private val monitor = ConnectionMonitor()
    private val wallet = Address("0x0de0b61e8815791ce462b8182a10e83d569fc13c")

    private suspend fun apiReachable(): Boolean = withTimeoutOrNull(8_000) {
        runCatching { PoolService(api).config() }.isSuccess
    } ?: false

    // Dispatchers.Default, not runTest's scheduler: virtual time would trip every network timeout.
    private fun live(name: String, body: suspend () -> Unit) = runTest {
        withContext(Dispatchers.Default) {
            if (!liveApiEnabled()) {
                println("skipping $name — set TRACECREDIT_LIVE_API=1 to run the live contract checks")
                return@withContext
            }
            if (!apiReachable()) {
                println("skipping $name — no API on 127.0.0.1:3001")
                return@withContext
            }
            body()
        }
    }

    @Test
    fun pool_stats_decode_and_carry_tier_counts() = live("pool stats") {
        val repo =
            ApiPoolRepository(
                AnalyticsService(api),
                PoolService(api),
                PoolConfigCache(PoolService(api)),
                socket,
                monitor,
            )
        val stats = repo.stats().first()
        assertTrue(stats.averageScore > 0, "seeded profiles give a non-zero average score")
        assertTrue(stats.borrowersByTier.size == 5, "every tier present")
        assertTrue(stats.kinkBps > 0, "kink comes from /pool/config")
    }

    @Test
    fun at_risk_positions_decode() = live("at-risk") {
        val repo =
            ApiPoolRepository(
                AnalyticsService(api),
                PoolService(api),
                PoolConfigCache(PoolService(api)),
                socket,
                monitor,
            )
        val atRisk = repo.atRisk().first()
        assertTrue(atRisk.isNotEmpty(), "the seed has loans in grace")
        assertTrue(atRisk.all { it.healthFactor > 0.0 })
    }

    @Test
    fun live_activity_and_volume_decode() = live("activity and volume") {
        val repo =
            ApiPoolRepository(
                AnalyticsService(api),
                PoolService(api),
                PoolConfigCache(PoolService(api)),
                socket,
                monitor,
            )
        assertTrue(repo.liveActivity().first().isNotEmpty())
        assertTrue(repo.volume(30).first().isNotEmpty())
    }

    @Test
    fun portfolio_backed_loans_and_credit_decode() = live("loans and credit") {
        val cache = PortfolioCache(PortfolioService(api))
        val repo =
            ApiLoanRepository(
                PositionsService(api),
                cache,
                ScoreService(api),
                PoolConfigCache(PoolService(api)),
                socket,
                monitor,
            )

        val credit = repo.creditLine(wallet).first()
        assertTrue(credit.limit.raw.signum() > 0, "the seeded profile has a credit limit")
        assertTrue(credit.interestRateBps > 0)
        assertTrue(repo.loanHistory(wallet).first().isNotEmpty())
    }

    @Test
    fun reputation_decodes_with_signals_and_history() = live("reputation") {
        val cache = PortfolioCache(PortfolioService(api))
        val repo = ApiReputationRepository(
            ScoreService(api),
            cache,
            AttestationService(api),
            PoolConfigCache(PoolService(api)),
            FoldSignals(),
            BuildReputation(),
            monitor,
        )
        val reputation = repo.reputation(wallet).first()
        assertTrue(reputation.score > 0)
        assertTrue(reputation.signals.isNotEmpty(), "signals are folded from the event log")
        assertTrue(repo.scoreHistory(wallet, 30).first().isNotEmpty())
        assertTrue(repo.attestations(wallet).first().isNotEmpty())
    }

    @Test
    fun lending_and_portfolio_decode() = live("lending and portfolio") {
        val cache = PortfolioCache(PortfolioService(api))
        val lending = ApiLendingRepository(VaultService(api), YieldService(api), cache, monitor)
        assertTrue(lending.position(wallet).first().value.raw.signum() >= 0)
        lending.vaultTerms().first()

        val portfolio = ApiPortfolioRepository(cache, PositionsService(api), monitor)
        portfolio.netPosition(wallet).first()
        assertTrue(portfolio.recentActivity(wallet).first().isNotEmpty())
    }

    @Test
    fun the_four_new_endpoints_decode() = live("new endpoints") {
        val cache = PortfolioCache(PortfolioService(api))
        val pool =
            ApiPoolRepository(
                AnalyticsService(api),
                PoolService(api),
                PoolConfigCache(PoolService(api)),
                socket,
                monitor,
            )
        val depth = pool.depth().first()
        assertTrue(depth.supplied.isNotEmpty() && depth.supplied.size == depth.borrowed.size)

        val lending = ApiLendingRepository(VaultService(api), YieldService(api), cache, monitor)
        assertTrue(lending.yieldSeries(7).first().isNotEmpty())
        assertTrue(lending.transactions(wallet).first().isNotEmpty())

        val reputation = ApiReputationRepository(
            ScoreService(api),
            cache,
            AttestationService(api),
            PoolConfigCache(PoolService(api)),
            FoldSignals(),
            BuildReputation(),
            monitor,
        )
        assertTrue(reputation.decaySchedule(wallet).first().isNotEmpty())
    }

    @Test
    fun liquidations_decode() = live("liquidations") {
        val repo = ApiLiquidationRepository(LiquidationService(api), monitor)
        assertTrue(repo.stats().first().total > 0)
        assertTrue(repo.recent().first().isNotEmpty())
    }
}
