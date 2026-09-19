package credit.trace.feature.portfolio

import credit.trace.domain.model.ActivityItem
import credit.trace.domain.model.CreditLine
import credit.trace.domain.model.Loan
import credit.trace.domain.model.LpPosition
import credit.trace.domain.model.NetPosition
import credit.trace.domain.model.Reputation
import credit.trace.domain.model.ScoreSignal
import credit.trace.domain.repository.LendingRepository
import credit.trace.domain.repository.LoanRepository
import credit.trace.domain.repository.PortfolioRepository
import credit.trace.domain.repository.ReputationRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class PortfolioUiState(
    val net: NetPosition,
    val position: LpPosition,
    val reputation: Reputation,
    val credit: CreditLine,
    val loans: List<Loan>,
    val activity: List<ActivityItem>,
    val series: Triple<List<Float>, List<Float>, List<Float>>,
) {
    val activeLoans: List<Loan> get() = loans.filterNot { it.isSettled }
    val closedLoans: List<Loan> get() = loans.filter { it.isSettled }

    /** The loan the grace-period banner is about. Null means no banner, not an empty banner. */
    val urgentLoan: Loan? get() = loans.firstOrNull { it.needsAttention }

    /** The newest point on the net-position chart — what the pinned readout describes. */
    val latestPoint: SeriesReadout?
        get() {
            val net = series.first.lastOrNull() ?: return null
            val lp = series.second.lastOrNull() ?: return null
            val debt = series.third.lastOrNull() ?: return null
            return SeriesReadout(net, lp, debt)
        }

    /** The four largest score contributions — the full breakdown lives on Reputation. */
    val topSignals: List<ScoreSignal> get() = reputation.signals.sortedByDescending { it.magnitude }.take(4)
}

/** One day of the net-position chart, in whole USDC. */
data class SeriesReadout(val net: Float, val lp: Float, val debt: Float)

sealed interface PortfolioEvent {
    data object Refresh : PortfolioEvent
}

/**
 * Seven sources, one snapshot.
 *
 * Portfolio is the screen that most needed this: it shows debt, LP value, reputation and loan
 * history together, and the web version fetched each independently — so a repayment could shrink
 * the debt figure while the list beside it still called the loan open. Combining them means the
 * screen only ever renders a consistent set.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PortfolioViewModel(
    private val portfolio: PortfolioRepository,
    private val lending: LendingRepository,
    private val reputation: ReputationRepository,
    private val loans: LoanRepository,
    private val session: SessionRepository,
) : TcViewModel<PortfolioUiState>() {

    override fun source(): Flow<PortfolioUiState> = session.scoped { address ->
        // combine() tops out at five flows, so these group as "what you hold" and "what you did".
        val holdings = combine(
            portfolio.netPosition(address),
            lending.position(address),
            reputation.reputation(address),
            loans.creditLine(address),
            ::Holdings,
        )
        val history = combine(
            loans.loanHistory(address),
            portfolio.recentActivity(address),
            portfolio.netPositionSeries(),
            ::History,
        )
        combine(holdings, history) { h, r ->
            PortfolioUiState(h.net, h.position, h.reputation, h.credit, r.loans, r.activity, r.series)
        }
    }

    fun onEvent(event: PortfolioEvent) = when (event) {
        PortfolioEvent.Refresh -> refresh()
    }

    private data class Holdings(
        val net: NetPosition,
        val position: LpPosition,
        val reputation: Reputation,
        val credit: CreditLine,
    )

    private data class History(
        val loans: List<Loan>,
        val activity: List<ActivityItem>,
        val series: Triple<List<Float>, List<Float>, List<Float>>,
    )
}
