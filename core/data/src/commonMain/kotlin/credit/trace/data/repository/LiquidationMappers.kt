@file:OptIn(kotlin.time.ExperimentalTime::class)

package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.time.Clock
import kotlin.time.Instant

// Liquidation records and stats.

fun LiquidationRecordDto.toDomain(now: Instant = Clock.System.now()) = Liquidation(
    loanId = loanId.withHash(),
    borrower = Address.parseOrNull(borrower) ?: Address.ZERO,
    recovered = Usdc.ofRaw(recoveredAmount),
    writtenOff = Usdc.ofRaw(writtenOffAmount),
    txHash = txHash.take(10),
    agoLabel = liquidatedAt.parseIso()?.let { agoLabel(now - it) } ?: liquidatedAt,
)

fun LiquidationStatsDto.toDomain() = LiquidationStats(
    total = total,
    recovered = Usdc.ofRaw(totalRecovered),
    writtenOff = Usdc.ofRaw(totalWrittenOff),
    last24h = last24hCount,
    // A protocol constant; the stats endpoint doesn't report it.
    recoverySplit = listOf(
        "Pool reimbursement" to 82,
        "Reserve top-up" to 12,
        "Keeper incentive" to 6,
    ),
)
