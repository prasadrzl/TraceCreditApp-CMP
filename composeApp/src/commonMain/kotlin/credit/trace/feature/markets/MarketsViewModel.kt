package credit.trace.feature.markets

import credit.trace.domain.model.ActivityItem
import credit.trace.domain.model.Liquidation
import credit.trace.domain.model.MarketDepth
import credit.trace.domain.model.PoolStats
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
)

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
    ) { (stats, depth, terms), volume, borrows, liqs ->
        MarketsUiState(stats, depth, terms, volume, borrows, liqs)
    }

    fun selectTab(index: Int) {
        _tab.value = index
    }
}
