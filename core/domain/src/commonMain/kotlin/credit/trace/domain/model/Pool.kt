package credit.trace.domain.model

import credit.trace.chain.Address
import credit.trace.chain.Usdc
import kotlin.time.Instant

// Protocol-wide figures and the series the market charts draw.

data class PoolStats(
    val tvl: Usdc,
    val borrowed: Usdc,
    val available: Usdc,
    val utilisationBps: Int,
    val kinkBps: Int,
    val capBps: Int,
    val activeBorrowers: Int,
    val totalBorrowers: Int = 0,
    val averageScore: Int,
    val borrowersByTier: Map<Tier, Int>,
    /**
     * Latest indexed block, when it is known.
     *
     * Null against the live API: no REST endpoint reports it, and the socket only carries block
     * numbers on individual events. The dashboard omits the segment rather than printing "#null".
     */
    val lastBlock: String? = null,
) {
    val utilisation: Float get() = utilisationBps / 10_000f
    val belowKink: Boolean get() = utilisationBps < kinkBps

    /**
     * Borrowers ever, never fewer than are borrowing right now.
     *
     * Some deployments omit `totalBorrowers`, and the raw field then defaults to zero — which the
     * dashboard rendered as "1,247 of 0 total". A total below the active count is not a smaller
     * number, it is a missing one.
     */
    val knownTotalBorrowers: Int get() = maxOf(totalBorrowers, activeBorrowers)
}

data class AtRiskPosition(
    val address: Address,
    val tier: Tier,
    val debt: Usdc,
    val ltvBps: Int,
    val thresholdBps: Int,
    val healthFactor: Double,
) {
    val critical: Boolean get() = healthFactor < 1.0
}

/** A point on a chart, with the emphasis it should carry. */
data class SeriesPoint(val value: Float, val emphasis: PointEmphasis = PointEmphasis.NONE)

enum class PointEmphasis { NONE, EVENT, PENALTY, CURRENT }

/**
 * Pool depth and score distribution.
 *
 * Kept as one aggregate rather than three repository calls: the three series are rendered on the
 * same screen from the same snapshot, and splitting them invites showing depth from one block
 * beside a distribution from another.
 */
data class MarketDepth(
    /** Score distribution in 50-point buckets, normalised against the tallest. */
    val distribution: List<Float>,
    /** Millions of USDC per snapshot, oldest first. */
    val supplied: List<Float>,
    val borrowed: List<Float>,
    val dates: List<Instant> = emptyList(),
) {
    val latestSupplied: Float? get() = supplied.lastOrNull()
    val latestBorrowed: Float? get() = borrowed.lastOrNull()
}

/** A day of borrow/repay volume. Values are 0f..1f against the busiest day. */
data class VolumeBar(val date: Instant, val borrow: Float, val repay: Float)

/** A day of LP yield against borrow volume. Values are 0f..1f against each series' own peak. */
data class YieldBar(val date: Instant, val yieldShare: Float, val borrowShare: Float, val apyBps: Int)

/** What a tier unlocks, from /pool/config. */
data class TierTerms(val tier: Tier, val creditLimit: Usdc, val interestRateBps: Int)
