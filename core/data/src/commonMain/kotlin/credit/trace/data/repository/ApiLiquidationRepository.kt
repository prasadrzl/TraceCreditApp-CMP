package credit.trace.data.repository

import credit.trace.data.*
import credit.trace.domain.model.*
import credit.trace.domain.repository.LiquidationRepository
import kotlinx.coroutines.flow.Flow

class ApiLiquidationRepository(
    private val liquidations: LiquidationService,
    private val connection: ConnectionMonitor,
) : LiquidationRepository {

    override fun stats(): Flow<LiquidationStats> = poll(connection, "liquidation.stats", RefetchIntervals.SLOW) {
        liquidations.stats().toDomain()
    }

    override fun recent(): Flow<List<Liquidation>> =
        poll(connection, "liquidation.recent", RefetchIntervals.SLOW) { liquidations.recent().map { it.toDomain() } }
}
