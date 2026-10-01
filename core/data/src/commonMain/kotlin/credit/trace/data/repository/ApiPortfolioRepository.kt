package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.PortfolioRepository
import kotlinx.coroutines.flow.Flow

class ApiPortfolioRepository(
    private val portfolio: PortfolioCache,
    private val positions: PositionsService,
    private val connection: ConnectionMonitor,
) : PortfolioRepository {

    override fun netPosition(wallet: Address): Flow<NetPosition> =
        poll(connection, "portfolio.netPosition", RefetchIntervals.FAST) {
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

    /**
     * Debt over time comes from loan snapshots. LP value has no history in the API — only the
     * current position — so it is held flat, and net is the difference.
     */
    override fun netPositionSeries(days: Int): Flow<Triple<List<Float>, List<Float>, List<Float>>> =
        poll(connection, "portfolio.netPositionSeries", RefetchIntervals.SLOW) {
            val wallet = portfolio.current() ?: return@poll Triple(emptyList(), emptyList(), emptyList())
            val lp = Usdc.ofUnits(wallet.lpCurrentValue).toUnitsFloat()
            val debt = positions.snapshots(wallet.wallet).toDebtSeries(days)
            Triple(debt.map { lp - it }, debt.map { lp }, debt)
        }

    override fun recentActivity(wallet: Address): Flow<List<ActivityItem>> =
        poll(connection, "portfolio.recentActivity", RefetchIntervals.FAST) {
            portfolio.get(wallet).recentEvents.map { it.toActivity() }
        }
}
