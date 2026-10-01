package credit.trace.feature.lend

import credit.trace.domain.model.LpPosition
import credit.trace.domain.model.LpTransaction
import credit.trace.domain.model.PoolStats
import credit.trace.domain.model.TierTerms
import credit.trace.domain.model.VaultTerms
import credit.trace.domain.model.YieldBar
import credit.trace.domain.repository.LendingRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.domain.repository.SessionRepository
import credit.trace.feature.ScreenState
import credit.trace.feature.TcViewModel
import credit.trace.feature.toDollars
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class LendUiState(
    val position: LpPosition,
    val terms: VaultTerms,
    val stats: PoolStats,
    val transactions: List<LpTransaction>,
    val yieldSeries: List<YieldBar>,
    val tierTerms: List<TierTerms>,
) {
    /** Mean LP APY over the series, as basis points. */
    val averageApyBps: Int get() = if (yieldSeries.isEmpty()) 0 else yieldSeries.sumOf { it.apyBps } / yieldSeries.size

    /** What the position earns per day at the average APY. */
    val dailyYieldAtAverage: Double get() = position.value.toDollars() * averageApyBps / 10_000.0 / 365

    /** Borrow rates in bps, from the top tier's to the bottom tier's; null with no config. */
    val borrowAprRange: Pair<Int, Int>?
        get() = tierTerms.map { it.interestRateBps }.takeIf { it.isNotEmpty() }?.let { it.min() to it.max() }
}

sealed interface LendEvent {
    data object Refresh : LendEvent
    data class AmountChanged(val text: String) : LendEvent
    data class PresetSelected(val index: Int) : LendEvent
    data class SelectMode(val index: Int) : LendEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class LendViewModel(
    private val lending: LendingRepository,
    private val pool: PoolRepository,
    private val session: SessionRepository,
) : TcViewModel<LendUiState>() {

    val amount = ScreenState<String>("")

    /** 0 = Deposit, 1 = Withdraw. The two share a form but not a validation rule. */
    val mode = ScreenState<Int>(0)

    override fun source(): Flow<LendUiState> = session.scoped { address ->
        // combine() tops out at five flows.
        combine(
            combine(lending.position(address), lending.vaultTerms(), pool.stats(), ::Triple),
            lending.transactions(address),
            lending.yieldSeries(),
            pool.tierTerms(),
        ) { (position, terms, stats), transactions, series, tiers ->
            LendUiState(position, terms, stats, transactions, series, tiers)
        }
    }

    fun onEvent(event: LendEvent) = when (event) {
        LendEvent.Refresh -> refresh()
        is LendEvent.AmountChanged -> amount.set(event.text.filter { it.isDigit() || it == '.' })
        is LendEvent.PresetSelected -> amount.set(listOf("500", "1000", "5000", "10000")[event.index])
        is LendEvent.SelectMode -> mode.set(event.index)
    }
}
