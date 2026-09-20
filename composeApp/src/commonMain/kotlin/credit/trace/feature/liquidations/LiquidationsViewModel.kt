package credit.trace.feature.liquidations

import credit.trace.domain.model.AtRiskPosition
import credit.trace.domain.model.Liquidation
import credit.trace.domain.model.LiquidationStats
import credit.trace.domain.model.VaultTerms
import credit.trace.domain.repository.LendingRepository
import credit.trace.domain.repository.LiquidationRepository
import credit.trace.domain.repository.PoolRepository
import credit.trace.feature.TcViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Instant

data class LiquidationsUiState(
    val stats: LiquidationStats,
    val recent: List<Liquidation>,
    val atRisk: List<AtRiskPosition>,
    val terms: VaultTerms,
) {
    /**
     * Reserve cover against realised losses.
     *
     * Null when nothing has been written off — a ratio against zero is infinity, not a headline.
     */
    val coverageRatio: Double?
        get() {
            val lost = stats.writtenOff.raw.doubleValue(false)
            if (lost <= 0.0) return null
            return terms.reserveFund.raw.doubleValue(false) / lost
        }

    /** When the keeper last did something we can see. */
    val lastKeeperRun: Instant? get() = recent.maxOfOrNull { it.occurredAt }
}

class LiquidationsViewModel(
    private val liquidations: LiquidationRepository,
    private val pool: PoolRepository,
    private val lending: LendingRepository,
) : TcViewModel<LiquidationsUiState>() {

    override fun source(): Flow<LiquidationsUiState> = combine(
        liquidations.stats(),
        liquidations.recent(),
        pool.atRisk(),
        // The reserve is the vault's, not the keeper's — it has to be fetched, not assumed.
        lending.vaultTerms(),
        ::LiquidationsUiState,
    )
}
