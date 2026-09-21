package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.time.Instant

// Liquidation records and stats.

fun LiquidationRecordDto.toDomain() = Liquidation(
    loanId = loanId.withHash(),
    borrower = Address.parseOrNull(borrower) ?: Address.ZERO,
    recovered = Usdc.ofRaw(recoveredAmount),
    writtenOff = Usdc.ofRaw(writtenOffAmount),
    txHash = txHash,
    occurredAt = liquidatedAt.parseIso() ?: Instant.DISTANT_PAST,
)

fun LiquidationStatsDto.toDomain() = LiquidationStats(
    total = total,
    recovered = Usdc.ofRaw(totalRecovered),
    writtenOff = Usdc.ofRaw(totalWrittenOff),
    last24h = last24hCount,
    // A protocol constant; the stats endpoint doesn't report it.
    recoverySplit = listOf(
        RecoveryShare(RecoveryDestination.POOL, 82),
        RecoveryShare(RecoveryDestination.RESERVE, 12),
        RecoveryShare(RecoveryDestination.KEEPER, 6),
    ),
)
