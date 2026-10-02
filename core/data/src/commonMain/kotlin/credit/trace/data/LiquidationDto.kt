package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Liquidation records and their totals.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `LiquidationDto.kt` to `LiquidationMappers.kt`.
 */
// ── /liquidation ──────────────────────────────────────────────────────────────

@Serializable
data class LiquidationRecordDto(
    val id: String = "",
    val loanId: String = "",
    val borrower: String = "",
    val recoveredAmount: String = "0",
    val writtenOffAmount: String = "0",
    val txHash: String = "",
    val blockNumber: String = "",
    val liquidatedAt: String = "",
)

@Serializable
data class LiquidationStatsDto(
    val total: Int = 0,
    val totalRecovered: String = "0",
    val totalWrittenOff: String = "0",
    val last24hCount: Int = 0,
)
