package credit.trace.feature.markets

import credit.trace.domain.model.ActivityItem
import credit.trace.domain.model.Liquidation
import credit.trace.domain.model.MarketDepth
import credit.trace.domain.model.PoolStats
import credit.trace.domain.model.TierTerms
import credit.trace.domain.model.VaultTerms
import credit.trace.domain.model.VolumeBar
import credit.trace.domain.repository.LendingRepository
import credit.trace.domain.repository.LiquidationRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine

data class MarketsUiState(
    val stats: PoolStats,
    val depth: MarketDepth,
    val terms: VaultTerms,
    val volume: List<VolumeBar>,
    val recentBorrows: List<ActivityItem>,
    val recentLiquidations: List<Liquidation>,
    val tierTerms: List<TierTerms>,
) {
    /**
     * Borrow rates in bps, cheapest to dearest.
     *
     * The curve's rate at a given utilisation is not something the client can derive — the kink
     * model lives on-chain — so the readout states the range tiers actually pay instead of
     * quoting a single rate it would have to invent.
     */
    val borrowRateRange: Pair<Int, Int>?
        get() = tierTerms.map { it.interestRateBps }.takeIf { it.isNotEmpty() }?.let { it.min() to it.max() }
}

class MarketsViewModel(
    private val pool: PoolRepository,
    private val lending: LendingRepository,
    private val liquidations: LiquidationRepository,
) : TcViewModel<MarketsUiState>() {

    private val _tab = MutableStateFlow(0)
    val tab: StateFlow<Int> = _tab.asStateFlow()

    override fun source(): Flow<MarketsUiState> = combine(
        combine(pool.stats(), pool.depth(), lending.vaultTerms(), ::Triple),
        pool.volume(),
        pool.liveActivity(),
        liquidations.recent(),
        pool.tierTerms(),
    ) { (stats, depth, terms), volume, borrows, liqs, tiers ->
        MarketsUiState(stats, depth, terms, volume, borrows, liqs, tiers)
    }

    fun selectTab(index: Int) {
        _tab.value = index
    }
}
