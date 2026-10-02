package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Pool configuration and protocol-wide analytics.
 *
 * Split out of one 405-line `Dto.kt` so the wire types sit beside the mappers that read them
 * — `PoolDto.kt` to `PoolMappers.kt`.
 */
// ── /pool ─────────────────────────────────────────────────────────────────────

@Serializable
data class PoolOverviewDto(
    val totalAssets: String = "0",
    val totalOutstanding: String = "0",
    val utilisationBps: String = "0",
    val totalDeposited: String = "0",
    val paused: Boolean = false,
)

@Serializable
data class AtRiskDto(
    val borrower: String,
    val tier: TierDto = TierDto.None,
    val score: Int = 0,
    /** Raw 6-decimal. */
    val debt: String = "0",
    val ltv: Int = 0,
    val threshold: Int = 0,
    /** Percent, not a ratio: 50 means a health factor of 0.50. */
    val health: Int = 0,
)

@Serializable
data class ComponentHealthDto(val name: String, val status: String)

@Serializable
data class BorrowEventDto(
    val loanId: String,
    val borrower: String,
    /** Raw 6-decimal. */
    val amount: String = "0",
    val rateBps: Int = 0,
    val tier: TierDto = TierDto.None,
    val score: Int = 0,
    val timestamp: Long = 0,
    val txHash: String = "",
)

@Serializable
data class TierConfigDto(val creditLimitUsdc: Long = 0, val interestRateBps: Int = 0, val minScore: Int = 0)

@Serializable
data class PoolConfigDto(
    val kinkBps: Int = 7_000,
    val capBps: Int = 9_000,
    val reserveFactorBps: Int = 0,
    val maxUtilisationBps: Int = 0,
    val tiers: Map<String, TierConfigDto> = emptyMap(),
    val gracePeriodDays: Int = 7,
    val sbtStakeUsdc: Int = 0,
    val sbtUnlockDays: Int = 30,
    val signalDecayDays: Int = 0,
    val limitIncreaseDays: Int = 0,
)

// ── /analytics ────────────────────────────────────────────────────────────────

@Serializable
data class ProtocolStatsDto(
    /** Raw 6-decimal. */
    val tvl: String = "0",
    val totalBorrowVolume: String = "0",
    val totalRepayVolume: String = "0",
    val activeBorrowers: Int = 0,
    val totalBorrowers: Int = 0,
    val utilisationBps: Int = 0,
    val averageScore: Int = 0,
)

@Serializable
data class ScoreBucketDto(val range: String = "", val count: Int = 0)

@Serializable
data class ScoreDistributionMetaDto(val median: Int = 0, val p90: Int = 0, val totalProfiles: Int = 0)

/** `tiers` is already keyed by tier name, so no bucket arithmetic is needed. */
@Serializable
data class ScoreDistributionDto(
    val buckets: List<ScoreBucketDto> = emptyList(),
    val tiers: Map<String, Int> = emptyMap(),
    val meta: ScoreDistributionMetaDto = ScoreDistributionMetaDto(),
)

/** Decimal units, unlike the raw amounts elsewhere under /analytics. */
@Serializable
data class DepthPointDto(
    val at: String = "",
    val supplied: String = "0",
    val borrowed: String = "0",
    val utilisationBps: Int = 0,
)

@Serializable
data class DailyVolumeDto(
    val date: String = "",
    val borrowVolume: String = "0",
    val repayVolume: String = "0",
    val liquidationVolume: String = "0",
)
