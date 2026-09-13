package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Wire types, matched against the running Nest API rather than inferred from the web client.
 *
 * Two unit systems are in play and must not be confused: chain-backed endpoints send raw 6-decimal
 * strings ("34035000000"), while the DB-backed /portfolio and /score/:wallet/profile send decimal
 * units ("100000.00"). Each field below is commented where it is not obvious.
 */

@Serializable
enum class TierDto { None, Bronze, Silver, Gold, Platinum, Diamond }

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
data class TierConfigDto(
    val creditLimitUsdc: Long = 0,
    val interestRateBps: Int = 0,
    val minScore: Int = 0,
)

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

// ── /vault and /yield ─────────────────────────────────────────────────────────

@Serializable
data class VaultStatsDto(
    val totalAssets: String = "0",
    val totalShares: String = "0",
    val outstandingLoans: String = "0",
    val utilisationBps: Int = 0,
    /** Raw 6-decimal: "1000000" is 1.00. */
    val sharePrice: String = "0",
    val reserveBalance: String = "0",
    val maxUtilisationBps: Int = 0,
)

@Serializable
data class YieldPointDto(
    val date: String = "",
    val lpApyBps: Int = 0,
    val borrowed: String = "0",
    val utilisationBps: Int = 0,
)

/** Decimal units, from lp_positions. */
@Serializable
data class VaultTransactionDto(
    val kind: String = "deposit",
    val amount: String = "0",
    val shares: String = "0",
    val sharePrice: String = "0",
    val txHash: String? = null,
    val occurredAt: String = "",
)

@Serializable
data class SharesValueDto(val wallet: String = "", val shares: String = "0", val usdcValue: String = "0")

@Serializable
data class ApyStatsDto(
    val grossApyBps: String = "0",
    val grossApyPercent: String = "0",
    val netLpApyPercent: String = "0",
    val utilisationBps: String = "0",
    val lpShareBps: Int = 0,
    val reserveShareBps: Int = 0,
    val daoShareBps: Int = 0,
)

// ── /credit ───────────────────────────────────────────────────────────────────

/** Chain-backed: no tier or rate, unlike the DB profile. */
@Serializable
data class CreditLineDto(
    val wallet: String = "",
    val limit: String = "0",
    val used: String = "0",
    val available: String = "0",
    val frozen: Boolean = false,
    val lastIncreaseAt: Long = 0,
)

@Serializable
data class RateLimitStatusDto(
    val wallet: String = "",
    val tier: Int = 0,
    val dailyLimit: String = "0",
    val remaining: String = "0",
    val windowUsed: String = "0",
    val windowResetsAt: Long = 0,
)

// ── /positions ────────────────────────────────────────────────────────────────

/** `/positions/:wallet` returns a bare array of these. Amounts are raw 6-decimal. */
@Serializable
data class LoanDto(
    val loanId: String,
    val borrower: String = "",
    val principal: String = "0",
    val accruedInterest: String = "0",
    val totalOwed: String = "0",
    val rateBps: Int = 0,
    val startTime: Long = 0,
    val dueTime: Long = 0,
    /** "active" | "grace_period" | "repaid" | "defaulted" | "written_off" */
    val status: String = "",
    val isOverdue: Boolean = false,
)

/** `/positions/snapshots/:wallet` — a loan with when it was opened. Raw amounts. */
@Serializable
data class LoanSnapshotDto(
    val loanId: String,
    val principal: String = "0",
    val accruedInterest: String = "0",
    val dueAt: String = "0",
    val status: String = "",
    val createdAt: String = "",
)

// ── /portfolio ────────────────────────────────────────────────────────────────

/** Loan as the portfolio aggregate sends it: raw amounts, `dueAt` a unix-seconds string. */
@Serializable
data class PortfolioLoanDto(
    val loanId: String,
    val status: String = "",
    val principal: String = "0",
    val accruedInterest: String = "0",
    val dueAt: String = "0",
    val rateBps: Int = 0,
    val createdAt: String = "",
)

@Serializable
data class PortfolioEventDto(
    val id: String = "",
    val signalType: String = "",
    val signalSub: String = "",
    val source: String = "",
    val sourceType: String = "",
    val delta: Int = 0,
    val scoreAfter: Int = 0,
    val txHash: String = "",
    val occurredAt: String = "",
)

@Serializable
data class PortfolioScorePointDto(val date: String = "", val score: Int = 0)

/**
 * The one call that carries most of a wallet's state, DB-backed.
 *
 * Credit and LP figures are decimal units ("100000.00"); the loan amounts nested inside are raw.
 */
@Serializable
data class PortfolioDto(
    val wallet: String = "",
    val score: Int = 0,
    val tier: TierDto = TierDto.None,
    val creditLimit: String = "0",
    val creditUsed: String = "0",
    val creditAvailable: String = "0",
    val interestRateBps: Int = 0,
    val nextTier: String = "",
    val nextTierScore: Int = 0,
    val sbtMinted: Boolean = false,
    val lpDeposited: String = "0",
    val lpCurrentValue: String = "0",
    val lpShares: String = "0",
    val lpSharePrice: String = "0",
    val lpApyBps: Int = 0,
    val lpPoolShareBps: Int = 0,
    val lpInterestEarned: String = "0",
    val activeLoans: List<PortfolioLoanDto> = emptyList(),
    val historicalLoans: List<PortfolioLoanDto> = emptyList(),
    val totalBorrowed: String = "0",
    val totalRepaid: String = "0",
    val recentEvents: List<PortfolioEventDto> = emptyList(),
    val scoreTrend: List<PortfolioScorePointDto> = emptyList(),
)

// ── /score ────────────────────────────────────────────────────────────────────

@Serializable
data class WalletScoreDto(
    val wallet: String = "",
    val score: Int = 0,
    val tier: TierDto = TierDto.None,
    val hasSbt: Boolean = false,
    val isFrozen: Boolean = false,
    val isBlacklisted: Boolean = false,
    val creditLimit: String = "0",
    val interestRateBps: String = "0",
    val lockupEnds: Long = 0,
    val lastActivity: Long = 0,
)

/** Decimal units for credit, unlike the chain-backed /credit endpoint. */
@Serializable
data class BorrowerProfileDto(
    val wallet: String = "",
    val score: Int = 0,
    val tier: TierDto = TierDto.None,
    val creditLimit: String = "0",
    val creditUsed: String = "0",
    val interestRateBps: Int = 0,
    val rateLimit24h: String = "0",
    val rateLimitUsed: String = "0",
    val sbtMinted: Boolean = false,
    val sbtTokenId: String? = null,
    val nextTier: String = "",
    val nextTierScore: Int = 0,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class ScoreHistoryItemDto(
    val wallet: String = "",
    val score: Int = 0,
    val previousScore: Int = 0,
    val tier: TierDto = TierDto.None,
    val source: String = "",
    val txHash: String? = null,
    val blockNumber: String? = null,
    val recordedAt: String = "",
)

@Serializable
data class ScoreEventDto(
    val id: String = "",
    val wallet: String = "",
    val signalType: String = "",
    val signalSub: String = "",
    val source: String = "",
    val sourceType: String = "",
    val delta: Int = 0,
    val scoreAfter: Int = 0,
    val txHash: String? = null,
    val blockNumber: String? = null,
    val occurredAt: String = "",
)

@Serializable
data class DecayEntryDto(
    val id: String = "",
    val signalType: String = "",
    val signalSub: String = "",
    val source: String = "",
    val delta: Int = 0,
    val startsAt: String = "",
    val endsAt: String = "",
    val decayDays: Int = 0,
    val elapsed: Double = 0.0,
    val daysLeft: Int = 0,
    val expiringSoon: Boolean = false,
)

// ── /attestation ──────────────────────────────────────────────────────────────

@Serializable
data class AttestationConfigDto(val requiredQuorum: Int = 3, val quorumWindow: String = "0")

@Serializable
data class AttestationUpdateDto(
    val newScore: String = "0",
    val previousScore: String = "0",
    val txHash: String = "",
    val blockNumber: String = "",
    val timestamp: String = "0",
)

@Serializable
data class AttestationHistoryDto(
    val wallet: String = "",
    val scoreUpdates: List<AttestationUpdateDto> = emptyList(),
)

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

// ── /price ────────────────────────────────────────────────────────────────────

@Serializable
data class PriceDataDto(
    val asset: String = "",
    val priceUsd: String = "0",
    val rawAnswer: String = "0",
    val roundId: String = "",
    val updatedAt: Long = 0,
    val decimals: Int = 6,
)
