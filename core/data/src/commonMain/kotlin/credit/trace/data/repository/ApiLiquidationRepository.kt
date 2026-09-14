@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.LiquidationRepository
import kotlinx.coroutines.flow.Flow

class ApiLiquidationRepository(
    private val liquidations: LiquidationService,
) : LiquidationRepository {

    override fun stats(): Flow<LiquidationStats> =
        poll(RefetchIntervals.SLOW) { liquidations.stats().toDomain() }

    override fun recent(): Flow<List<Liquidation>> =
        poll(RefetchIntervals.SLOW) { liquidations.recent().map { it.toDomain() } }
}
