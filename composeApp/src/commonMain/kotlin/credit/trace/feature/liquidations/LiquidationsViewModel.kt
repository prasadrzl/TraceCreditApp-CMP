package credit.trace.feature.liquidations

import credit.trace.domain.model.AtRiskPosition
import credit.trace.domain.model.Liquidation
import credit.trace.domain.model.LiquidationStats
import credit.trace.domain.repository.LiquidationRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class LiquidationsUiState(
    val stats: LiquidationStats,
    val recent: List<Liquidation>,
    val atRisk: List<AtRiskPosition>,
)

class LiquidationsViewModel(
    private val liquidations: LiquidationRepository,
    private val pool: PoolRepository,
) : TcViewModel<LiquidationsUiState>() {

    override fun source(): Flow<LiquidationsUiState> = combine(
        liquidations.stats(),
        liquidations.recent(),
        pool.atRisk(),
        ::LiquidationsUiState,
    )
}
