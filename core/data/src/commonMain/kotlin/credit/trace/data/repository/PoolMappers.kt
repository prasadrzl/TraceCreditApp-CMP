package credit.trace.data.repository

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import credit.trace.data.*
import credit.trace.domain.model.*
import kotlin.time.Instant

// Protocol-wide reads: stats, at-risk, volume, depth, tier terms.

fun ProtocolStatsDto.toDomain(config: PoolConfigDto?, distribution: ScoreDistributionDto?, lastBlock: String?) =
    PoolStats(
        tvl = Usdc.ofRaw(tvl),
        borrowed = Usdc.ofRaw(totalBorrowVolume),
        available = Usdc.ofRaw(tvl) - Usdc.ofRaw(totalBorrowVolume),
        utilisationBps = utilisationBps,
        kinkBps = config?.kinkBps ?: 7_000,
        capBps = config?.capBps ?: 9_000,
        activeBorrowers = activeBorrowers,
        totalBorrowers = totalBorrowers,
        averageScore = averageScore,
        borrowersByTier = distribution.toTierCounts(),
        lastBlock = lastBlock,
    )

/** /analytics/score-distribution already groups by tier name. */

/** /analytics/score-distribution already groups by tier name. */
fun ScoreDistributionDto?.toTierCounts(): Map<Tier, Int> {
    val byName = this?.tiers.orEmpty()
    return Tier.entries.associateWith { byName[it.protocolName] ?: byName[it.name] ?: 0 }
}

fun AtRiskDto.toDomain() = AtRiskPosition(
    address = Address.parseOrNull(borrower) ?: Address.ZERO,
    tier = tier.toDomain(),
    debt = Usdc.ofRaw(debt),
    ltvBps = ltv * 100,
    thresholdBps = threshold * 100,
    // The API sends health as a percent; the UI works in health factors.
    healthFactor = health / 100.0,
)

fun BorrowEventDto.toActivity() = ActivityItem(
    kind = ActivityKind.BORROWED,
    occurredAt = Instant.fromEpochSeconds(timestamp),
    amount = Usdc.ofRaw(amount),
    counterparty = Address.parseOrNull(borrower),
    reference = loanId.withHash(),
    tier = tier.toDomain(),
)

fun List<DailyVolumeDto>.toBars(): List<VolumeBar> {
    val peak = flatMap { listOf(it.borrowVolume, it.repayVolume) }
        .mapNotNull { it.toDoubleOrNull() }
        .maxOrNull()?.takeIf { it > 0.0 }
    return map {
        VolumeBar(
            date = it.date.parseDay() ?: Instant.DISTANT_PAST,
            borrow = if (peak == null) 0f else ((it.borrowVolume.toDoubleOrNull() ?: 0.0) / peak).toFloat(),
            repay = if (peak == null) 0f else ((it.repayVolume.toDoubleOrNull() ?: 0.0) / peak).toFloat(),
        )
    }
}

fun PoolConfigDto.toTierTerms(): List<TierTerms> = Tier.entries.mapNotNull { tier ->
    tiers[tier.protocolName]?.let {
        TierTerms(tier, Usdc.ofUnits(it.creditLimitUsdc.toString()), it.interestRateBps)
    }
}

/** Supplied and borrowed as parallel series, in millions so the chart's scale reads. */
fun List<DepthPointDto>.toDepth(distribution: List<Float>): MarketDepth = MarketDepth(
    distribution = distribution,
    supplied = map { (it.supplied.toDoubleOrNull() ?: 0.0).toFloat() / 1_000_000f },
    borrowed = map { (it.borrowed.toDoubleOrNull() ?: 0.0).toFloat() / 1_000_000f },
    dates = map { it.at.parseIso() ?: it.at.parseDay() ?: Instant.DISTANT_PAST },
)
