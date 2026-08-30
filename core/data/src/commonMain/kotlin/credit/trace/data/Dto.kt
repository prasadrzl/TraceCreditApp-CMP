package credit.trace.data

import kotlinx.serialization.Serializable

/**
 * Ported 1:1 from `web/types/api.ts`.
 *
 * Raw USDC amounts stay `String` exactly as the API sends them, and are converted to
 * `credit.trace.chain.Usdc` at the repository edge — never parsed into Double. Basis points stay
 * Int. This mirrors the web app, which passes 6-decimal strings around and formats only at the
 * display boundary.
 *
 * These cover the endpoints the read-only screens need (Phase 4). The remaining controllers —
 * attestation, anchor, portfolio — follow the same shape.
 */

@Serializable
enum class TierDto { Bronze, Silver, Gold, Platinum, Diamond }

@Serializable
enum class LoanStateDto { Active, GracePeriod, Defaulted, WrittenOff, Repaid }

// ── /score ────────────────────────────────────────────────────────────────────

@Serializable
data class WalletScoreDto(
    val wallet: String,
    val score: Int,
    val tier: TierDto,
    val hasSbt: Boolean = false,
    val isFrozen: Boolean = false,
    val isBlacklisted: Boolean = false,
    val creditLimit: String = "0",
    val interestRateBps: String = "0",
    val lockupEnds: Long = 0,
    val lastActivity: Long = 0,
)

@Serializable
data class ScoreHistoryItemDto(
    val wallet: String,
    val score: Int,
    val previousScore: Int,
    val tier: TierDto,
    val source: String,
    val txHash: String? = null,
    val blockNumber: String? = null,
    val recordedAt: String,
)

// ── /credit ───────────────────────────────────────────────────────────────────

@Serializable
data class CreditLineDto(
    val wallet: String,
    val limit: String,
    val used: String,
    val available: String,
    val frozen: Boolean = false,
    val tier: TierDto,
    val interestRateBps: String,
)

@Serializable
data class RateLimitStatusDto(
    val wallet: String,
    val tier: Int,
    val dailyLimit: String,
    val windowUsed: String,
    val remaining: String,
    val windowResetsAt: Long,
)

// ── /positions ────────────────────────────────────────────────────────────────

@Serializable
data class LoanDto(
    val loanId: String,
    val borrower: String,
    val principal: String,
    val interestRateBps: String,
    val startBlock: String,
    val deadline: Long,
    val repaid: String,
    val accruedInterest: String,
    val state: Int,
    val stateLabel: LoanStateDto,
)

@Serializable
data class BorrowerPositionsDto(
    val wallet: String,
    val activeLoans: List<LoanDto> = emptyList(),
    val historicalLoans: List<LoanDto> = emptyList(),
    val totalBorrowed: String = "0",
    val totalRepaid: String = "0",
)

// ── /vault and /yield ─────────────────────────────────────────────────────────

@Serializable
data class VaultStatsDto(
    val totalAssets: String,
    val totalShares: String,
    val outstandingLoans: String,
    val utilisationBps: Int,
    val sharePrice: String,
    val reserveBalance: String,
    val maxUtilisationBps: Int,
)

@Serializable
data class SharesValueDto(val wallet: String, val shares: String, val usdcValue: String)

@Serializable
data class ApyStatsDto(
    val utilisationBps: Int,
    val grossApyBps: Int,
    val netLpApyBps: Int,
    val reserveFactorBps: Int,
)

@Serializable
data class PendingYieldDto(
    val wallet: String,
    val shares: String,
    val estimatedDailyUsdc: String,
    val estimatedAnnualUsdc: String,
    val netApyBps: Int,
)

// ── /pool ─────────────────────────────────────────────────────────────────────

@Serializable
data class PoolOverviewDto(
    val totalDeposited: String,
    val totalBorrowed: String,
    val utilisationBps: Int,
    val activeLoanCount: Int,
    val totalLoanCount: Int,
)

@Serializable
data class BorrowEventDto(
    val loanId: String,
    val borrower: String,
    val amount: String,
    val tier: TierDto,
    val state: LoanStateDto,
    val timestamp: Long,
    val txHash: String,
)

// ── /analytics ────────────────────────────────────────────────────────────────

@Serializable
data class ProtocolStatsDto(
    val tvl: String,
    val totalBorrowVolume: String,
    val totalRepayVolume: String,
    val activeBorrowers: Int,
    val totalBorrowers: Int,
    val utilisationBps: Int,
    val averageScore: Int,
)

@Serializable
data class DailyVolumeDto(
    val date: String,
    val borrowVolume: String,
    val repayVolume: String,
)

// ── /liquidation ──────────────────────────────────────────────────────────────

@Serializable
data class LiquidationRecordDto(
    val loanId: String,
    val borrower: String,
    val recoveredAmount: String,
    val writtenOffAmount: String,
    val txHash: String,
    val blockNumber: String,
    val liquidatedAt: String,
)

@Serializable
data class LiquidationStatsDto(
    val totalLiquidations: Int,
    val totalRecovered: String,
    val totalWrittenOff: String,
    val last24hCount: Int,
)

// ── /price ────────────────────────────────────────────────────────────────────

@Serializable
data class PriceDataDto(
    val price: String,
    val priceUsd: Double,
    val decimals: Int,
    val roundId: String,
    val updatedAt: Long,
)

// ── /pool/config ──────────────────────────────────────────────────────────────

@Serializable
data class TierConfigDto(
    val creditLimitUsdc: Long,
    val interestRateBps: Int,
    val minScore: Int,
)

@Serializable
data class PoolConfigDto(
    val kinkBps: Int,
    val capBps: Int,
    val reserveFactorBps: Int,
    val maxUtilisationBps: Int,
    val tiers: Map<String, TierConfigDto> = emptyMap(),
    val maxScore: Int,
    val diamondScore: Int,
    val gracePeriodDays: Int,
    val onTimeRepaymentScoreGain: Int,
    val gracePeriodScoreHit: Int,
    val sbtStakeUsdc: Int,
    val sbtUnlockDays: Int,
    val signalDecayDays: Int,
    val signalExpiryWarningDays: Int,
    val limitIncreaseDays: Int,
)
